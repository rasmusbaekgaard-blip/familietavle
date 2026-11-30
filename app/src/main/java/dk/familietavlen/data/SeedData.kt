package dk.familietavlen.data

import androidx.room.withTransaction
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters
import java.util.UUID

object SeedData {

    /** Standardindhold der altid skal findes (faste varer-knapper). */
    suspend fun sikrStandardData(db: FamilieDatabase) {
        val opskrifter = db.recipeDao()
        val findes = opskrifter.allNames().map { it.lowercase() }.toSet()
        val mangler = Opskrifter.alle.filter { it.navn.lowercase() !in findes }
        if (mangler.isNotEmpty()) {
            db.withTransaction {
                mangler.forEach { o ->
                    val id = opskrifter.insert(
                        RecipeEntity(name = o.navn, baseServings = 4, minutes = o.minutter, steps = o.trin.joinToString("\n"), builtIn = true)
                    )
                    opskrifter.insertIngredients(o.ingredienser.map { it.copy(recipeId = id) })
                }
            }
        }
        val shop = db.shoppingDao()
        if (shop.quickItemCount() == 0) {
            val varer = listOf(
                "Mælk" to "Mejeri", "Smør" to "Mejeri", "Æg" to "Mejeri", "Ost" to "Mejeri",
                "Yoghurt" to "Mejeri", "Rugbrød" to "Brød", "Toastbrød" to "Brød",
                "Bananer" to "Frugt og grønt", "Æbler" to "Frugt og grønt", "Agurk" to "Frugt og grønt",
                "Gulerødder" to "Frugt og grønt", "Pålæg" to "Kød og pålæg",
                "Kaffe" to "Kolonial", "Pasta" to "Kolonial", "Havregryn" to "Kolonial",
                "Toiletpapir" to "Husholdning", "Opvasketabs" to "Husholdning", "Bleer" to "Baby og børn",
            )
            shop.insertQuickItems(varer.mapIndexed { i, (navn, kat) -> QuickItemEntity(name = navn, category = kat, sortOrder = i) })
        }
    }

    /**
     * Eksempeldata, så forsiden kan afprøves før de rigtige skemaer er lagt ind.
     * Mangler der skole- eller børnehavebørn, oprettes et eksempel-barn.
     */
    suspend fun indlaesEksempeldata(db: FamilieDatabase) {
        val profiler = db.profileDao().getAll().toMutableList()
        fun naesteFarve(i: Int) = listOf(0xFF7BC8A4, 0xFFC9A0F0, 0xFFF5A65B, 0xFF6FD3D9)[i % 4]

        if (profiler.none { it.role == Rolle.SKOLEBARN }) {
            val id = db.profileDao().upsert(
                ProfileEntity(name = "Emil", role = Rolle.SKOLEBARN, colorArgb = naesteFarve(0), emoji = "🦖", schoolClass = "2.B", sortOrder = profiler.size)
            )
            profiler += db.profileDao().getAll().first { it.id == id }
        }
        if (profiler.none { it.role == Rolle.BOERNEHAVEBARN }) {
            val id = db.profileDao().upsert(
                ProfileEntity(name = "Ida", role = Rolle.BOERNEHAVEBARN, colorArgb = naesteFarve(1), emoji = "🦄", sortOrder = profiler.size)
            )
            profiler += db.profileDao().getAll().first { it.id == id }
        }

        val skoleboern = profiler.filter { it.role == Rolle.SKOLEBARN }
        val boernehaveboern = profiler.filter { it.role == Rolle.BOERNEHAVEBARN }
        val boern = skoleboern + boernehaveboern
        val voksen = profiler.firstOrNull { it.role == Rolle.VOKSEN }
        val nu = System.currentTimeMillis()
        val idag = LocalDate.now()
        val mandag = idag.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))

        db.withTransaction {
            rydEksempeldata(db)

            // Skoleskema
            val fag = listOf(
                "Dansk" to 0xFF8AB6F0, "Matematik" to 0xFFF08A7E, "Engelsk" to 0xFFC9A0F0,
                "Natur/teknologi" to 0xFF7BC8A4, "Idræt" to 0xFFF5A65B, "Musik" to 0xFFF29AC8,
                "Billedkunst" to 0xFF6FD3D9, "Kristendom" to 0xFFF2C14E,
            )
            val tider = listOf(8 * 60 to 8 * 60 + 45, 8 * 60 + 50 to 9 * 60 + 35, 10 * 60 to 10 * 60 + 45, 10 * 60 + 50 to 11 * 60 + 35, 12 * 60 + 15 to 13 * 60, 13 * 60 + 5 to 13 * 60 + 50)
            skoleboern.forEach { barn ->
                for (dag in 1..5) {
                    val antal = if (dag == 5) 4 else 6
                    for (t in 0 until antal) {
                        val (navn, farve) = fag[(dag * 3 + t + barn.id.toInt()) % fag.size]
                        db.schoolDao().upsertLesson(
                            SchoolLessonEntity(childId = barn.id, weekday = dag, startMinutes = tider[t].first, endMinutes = tider[t].second, subject = navn, colorArgb = farve)
                        )
                    }
                }
                db.schoolDao().upsertDayNote(SchoolDayNoteEntity(barn.id, 2, "Idrætstøj og håndklæde"))
                db.schoolDao().upsertDayNote(SchoolDayNoteEntity(barn.id, 4, "Svømmetøj"))
                db.schoolDao().upsertDayNote(SchoolDayNoteEntity(barn.id, 5, "Biblioteksbog tilbage"))
            }

            // Børnehave
            boernehaveboern.forEach { barn ->
                db.kindergartenDao().upsertWeekly(KindergartenWeeklyEntity(barn.id, 1, "Legetøjsdag – må tage ét stykke legetøj med"))
                db.kindergartenDao().upsertWeekly(KindergartenWeeklyEntity(barn.id, 3, "Skovdag – gummistøvler"))
                db.kindergartenDao().upsertWeekly(KindergartenWeeklyEntity(barn.id, 5, "Tur – madpakke og regntøj"))
            }

            // Pligter
            boern.forEach { barn ->
                db.choreDao().upsertChore(ChoreEntity(childId = barn.id, title = "Red seng", icon = "🛏️", recurrence = Gentagelse.DAGLIG))
                db.choreDao().upsertChore(ChoreEntity(childId = barn.id, title = "Børst tænder", icon = "🪥", recurrence = Gentagelse.DAGLIG))
                db.choreDao().upsertChore(ChoreEntity(childId = barn.id, title = "Dæk bord", icon = "🍽️", recurrence = Gentagelse.UGEDAGE, weekdaysMask = 0b0010101))
            }

            // Madplan for hele ugen (fritekst – opskrifterne kommer i fase 3)
            listOf("Frikadeller med kartofler", "Spaghetti bolognese", "Kylling i karry", "Fiskefrikadeller med remoulade", "Hjemmelavet pizza", "Tacos", "Boller i karry")
                .forEachIndexed { i, ret -> db.mealPlanDao().upsert(MealPlanEntity(date = mandag.plusDays(i.toLong()).toString(), freeText = ret, servings = 4)) }

            // Huskeliste og sticky notes
            listOf("Betal SFO", "Køb gave til Noahs fødselsdag", "Skift sommerdæk").forEach {
                db.noteDao().upsertTodo(TodoEntity(text = it, addedByProfileId = voksen?.id, createdAt = nu))
            }
            listOf(
                "Husk forældremøde torsdag kl. 19" to 0xFFF2D675,
                "Bedstemor kommer på søndag 🎉" to 0xFFA8DDB5,
                "Vi mangler batterier til røgalarmen" to 0xFFF4A99B,
            ).forEachIndexed { i, (tekst, farve) ->
                db.noteDao().upsertNote(StickyNoteEntity(text = tekst, colorArgb = farve, authorProfileId = voksen?.id, createdAt = nu - i * 60_000L))
            }

            // Kalender (kun lokalt – Google-synkronisering kommer i fase 4)
            val zone = ZoneId.systemDefault()
            fun ms(dato: LocalDate, t: LocalTime) = dato.atTime(t).atZone(zone).toInstant().toEpochMilli()
            val aftaler = listOf(
                Triple(idag, LocalTime.of(7, 30) to LocalTime.of(8, 0), "Aflevering"),
                Triple(idag, LocalTime.of(16, 30) to LocalTime.of(17, 30), "Fodbold"),
                Triple(idag, LocalTime.of(19, 0) to LocalTime.of(20, 0), "Forældremøde"),
                Triple(idag.plusDays(1), LocalTime.of(15, 0) to LocalTime.of(16, 0), "Tandlæge"),
            )
            aftaler.forEach { (dato, tid, titel) ->
                db.calendarDao().upsert(
                    CalendarEventEntity(
                        localUid = EKSEMPEL_PREFIX + UUID.randomUUID(),
                        title = titel,
                        startMillis = ms(dato, tid.first),
                        endMillis = ms(dato, tid.second),
                        allDay = false,
                        colorArgb = voksen?.colorArgb,
                        profileIds = voksen?.id?.toString() ?: "",
                        updatedAt = nu,
                    )
                )
            }
            db.calendarDao().upsert(
                CalendarEventEntity(
                    localUid = EKSEMPEL_PREFIX + UUID.randomUUID(),
                    title = "Skolefoto",
                    startMillis = idag.atStartOfDay(zone).toInstant().toEpochMilli(),
                    endMillis = idag.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli(),
                    allDay = true,
                    colorArgb = skoleboern.firstOrNull()?.colorArgb,
                    updatedAt = nu,
                )
            )
        }
    }

    /** Rydder skemaer, pligter, madplan, noter og lokale aftaler (ikke profiler og opskrifter). */
    suspend fun rydEksempeldata(db: FamilieDatabase) {
        val m = db.maintenanceDao()
        m.clearLessons(); m.clearOverrides(); m.clearDayNotes(); m.clearKgWeekly(); m.clearKgNotes()
        m.clearChores(); m.clearCompletions(); m.clearMealPlan()
        m.clearNotes(); m.clearTodos(); m.clearLocalEvents()
    }

    private const val EKSEMPEL_PREFIX = "eksempel-"
}
