package dk.familietavlen.ui.hjem

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dk.familietavlen.AppContainer
import dk.familietavlen.data.CalendarEventEntity
import dk.familietavlen.data.ChoreCompletionEntity
import dk.familietavlen.data.ChoreEntity
import dk.familietavlen.data.MealWithName
import dk.familietavlen.data.ProfileEntity
import dk.familietavlen.data.SchoolLessonEntity
import dk.familietavlen.data.StickyNoteEntity
import dk.familietavlen.data.TodoEntity
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

/** Udsender tidspunktet hvert minut, præcis når minuttet skifter. */
fun minutTaeller(): Flow<LocalDateTime> = flow {
    while (true) {
        val nu = LocalDateTime.now()
        emit(nu.withSecond(0).withNano(0))
        val msTilNaesteMinut = 60_000L - (nu.second * 1000L + nu.nano / 1_000_000L)
        delay(msTilNaesteMinut.coerceAtLeast(200L))
    }
}

data class SkoleBarnIDag(
    val barn: ProfileEntity,
    val timer: List<SchoolLessonEntity>,
    val husk: String?,
)

data class BoernehaveBarnIDag(
    val barn: ProfileEntity,
    val tekst: String?,
    val erEnkeltnote: Boolean,
)

data class PligtIDag(
    val pligt: ChoreEntity,
    val udfoert: Boolean,
)

data class BarnsPligter(
    val barn: ProfileEntity,
    val pligter: List<PligtIDag>,
    val stjernerIDag: Int,
)

@OptIn(ExperimentalCoroutinesApi::class)
class HjemViewModel(private val c: AppContainer) : ViewModel() {

    private val db = c.db
    private val zone: ZoneId = ZoneId.systemDefault()

    val nu: StateFlow<LocalDateTime> = minutTaeller()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), LocalDateTime.now().withSecond(0).withNano(0))

    /** Skifter automatisk ved midnat. */
    val dato: StateFlow<LocalDate> = nu.map { it.toLocalDate() }.distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), LocalDate.now())

    private val profiler = db.profileDao().observeAll()

    val alleProfiler: StateFlow<List<ProfileEntity>> = profiler
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val skole: StateFlow<List<SkoleBarnIDag>> = dato.flatMapLatest { d ->
        val ugedag = d.dayOfWeek.value
        combine(
            profiler,
            db.schoolDao().observeLessonsForWeekday(ugedag),
            db.schoolDao().observeDayNotes(ugedag),
            db.schoolDao().observeOverridesForDate(d.toString()),
        ) { p, timer, noter, aendringer ->
            p.filter { it.role == dk.familietavlen.data.Rolle.SKOLEBARN }.map { barn ->
                val aendring = aendringer.firstOrNull { it.childId == barn.id }
                SkoleBarnIDag(
                    barn = barn,
                    timer = dk.familietavlen.data.Skema.timerForDag(barn.id, ugedag, timer, aendring),
                    husk = dk.familietavlen.data.Skema.huskForDag(barn.id, ugedag, noter, aendring),
                )
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val boernehave: StateFlow<List<BoernehaveBarnIDag>> = dato.flatMapLatest { d ->
        combine(profiler, db.kindergartenDao().observeWeekly(d.dayOfWeek.value), db.kindergartenDao().observeDateNotes(d.toString())) { p, fast, enkelt ->
            p.filter { it.role == dk.familietavlen.data.Rolle.BOERNEHAVEBARN }.map { barn ->
                val note = enkelt.firstOrNull { it.childId == barn.id }?.text?.takeIf { it.isNotBlank() }
                BoernehaveBarnIDag(
                    barn = barn,
                    tekst = note ?: fast.firstOrNull { it.childId == barn.id }?.text?.takeIf { it.isNotBlank() },
                    erEnkeltnote = note != null,
                )
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val begivenheder: StateFlow<List<CalendarEventEntity>> = dato.flatMapLatest { d ->
        val fra = d.atStartOfDay(zone).toInstant().toEpochMilli()
        val til = d.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
        db.calendarDao().observeBetween(fra, til).map { liste -> liste.distinctBy { it.localUid } }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val maaltid: StateFlow<MealWithName?> = dato.flatMapLatest { d ->
        db.mealPlanDao().observeForDate(d.toString())
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** Åbne punkter + dem der er krydset af i dag. */
    val huskeliste: StateFlow<List<TodoEntity>> = dato.flatMapLatest { d ->
        db.noteDao().observeTodos(since = d.atStartOfDay(zone).toInstant().toEpochMilli())
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val pligter: StateFlow<List<BarnsPligter>> = dato.flatMapLatest { d ->
        combine(profiler, db.choreDao().observeActive(), db.choreDao().observeCompletions(d.toString())) { p, alle, udfoert ->
            byggPligter(d, p, alle, udfoert)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val noter: StateFlow<List<StickyNoteEntity>> = db.noteDao().observeHomeNotes()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private fun byggPligter(
        d: LocalDate,
        profiler: List<ProfileEntity>,
        alle: List<ChoreEntity>,
        udfoert: List<ChoreCompletionEntity>,
    ): List<BarnsPligter> {
        val udfoertIds = udfoert.map { it.choreId }.toSet()
        return profiler
            .filter { it.role != dk.familietavlen.data.Rolle.VOKSEN }
            .mapNotNull { barn ->
                val idag = alle.filter { it.childId == barn.id && it.gaelderPaa(d) }
                if (idag.isEmpty()) null
                else BarnsPligter(
                    barn = barn,
                    pligter = idag.map { PligtIDag(it, it.id in udfoertIds) },
                    stjernerIDag = udfoert.filter { it.childId == barn.id }.sumOf { it.stars },
                )
            }
    }

    // ---------- Handlinger ----------

    fun skiftHusk(todo: TodoEntity) = viewModelScope.launch {
        val faerdig = !todo.done
        db.noteDao().upsertTodo(todo.copy(done = faerdig, doneAt = if (faerdig) System.currentTimeMillis() else null))
    }

    fun tilfoejHusk(tekst: String, profilId: Long?) = viewModelScope.launch {
        if (tekst.isBlank()) return@launch
        db.noteDao().upsertTodo(TodoEntity(text = tekst.trim(), addedByProfileId = profilId, createdAt = System.currentTimeMillis()))
    }

    fun skiftPligt(p: PligtIDag) = viewModelScope.launch {
        val d = dato.value.toString()
        if (p.udfoert) {
            db.choreDao().deleteCompletion(p.pligt.id, d)
        } else {
            db.choreDao().insertCompletion(
                ChoreCompletionEntity(
                    choreId = p.pligt.id,
                    childId = p.pligt.childId,
                    date = d,
                    stars = p.pligt.stars,
                    completedAt = System.currentTimeMillis(),
                )
            )
        }
    }
}
