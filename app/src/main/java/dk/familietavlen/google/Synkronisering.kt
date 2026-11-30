package dk.familietavlen.google

import android.util.Log
import androidx.room.withTransaction
import dk.familietavlen.data.CalendarEventEntity
import dk.familietavlen.data.FamilieDatabase
import dk.familietavlen.data.SettingsRepository
import dk.familietavlen.data.SyncStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.UUID

/**
 * Tovejs-synkronisering mellem tavlen og de valgte Google-kalendere.
 *
 * 1. Ændringer lavet på tavlen (OPRET/OPDATER/SLET) sendes til Google.
 * 2. Alle begivenheder i et vindue (14 dage tilbage, 180 dage frem) hentes på ny fra hver kalender.
 * Ændringer i kø overlever, hvis der ikke er net – de sendes ved næste synkronisering.
 */
class Synkronisering(
    private val db: FamilieDatabase,
    private val settings: SettingsRepository,
    private val google: GoogleKonto,
    private val scope: CoroutineScope,
) {
    private val laas = Mutex()
    private val dao get() = db.calendarDao()

    /** Starter en synkronisering i baggrunden (fx lige efter en ændring på tavlen). */
    fun snart() {
        scope.launch { runCatching { synkroniser() } }
    }

    /** Returnerer null hvis alt gik godt, ellers en fejltekst. */
    suspend fun synkroniser(): String? = laas.withLock {
        val s = settings.nu()
        if (s.googleKonti.isEmpty()) return@withLock null
        val primaer = s.googleKonto.orEmpty()
        val fejl = mutableListOf<String>()
        val tokens = HashMap<String, String?>()
        // Én adgangsnøgle pr. konto pr. synkronisering. En konto der mangler login springes over.
        val hent: suspend (String) -> String? = { konto ->
            val k = konto.ifBlank { primaer }
            if (tokens.containsKey(k)) {
                tokens[k]
            } else {
                val t = try {
                    google.token(k)
                } catch (e: IkkeLoggetIndException) {
                    fejl += e.message ?: "$k er ikke logget ind"
                    null
                }
                tokens[k] = t
                t
            }
        }
        try {
            sendAendringer(s.kalendere.associate { it.id to it.konto }, hent)
            hentAlt(s.kalendere.filter { it.vis }, hent)
        } catch (e: Exception) {
            Log.w("Sync", "Synkronisering fejlede", e)
            fejl += "Synkronisering fejlede: ${e.message?.take(120)}"
        }
        val tekst = fejl.distinct().joinToString("\n").ifBlank { null }
        settings.saetSyncStatus(System.currentTimeMillis(), tekst)
        tekst
    }

    private suspend fun sendAendringer(kontoFor: Map<String, String>, hent: suspend (String) -> String?) {
        for (e in dao.getPending()) {
            val kal = e.googleCalendarId
            if (kal == null) {
                // Kun lokal begivenhed (ingen kalender valgt)
                if (e.syncStatus == SyncStatus.SLET) dao.deleteById(e.id) else dao.upsert(e.copy(syncStatus = SyncStatus.OK))
                continue
            }
            val token = hent(kontoFor[kal].orEmpty()) ?: continue
            try {
                when (e.syncStatus) {
                    SyncStatus.OPRET -> {
                        val id = KalenderApi.opret(token, kal, e.title, e.startMillis, e.endMillis, e.allDay, e.localUid, e.profileIds)
                        dao.upsert(e.copy(googleEventId = id, syncStatus = SyncStatus.OK))
                    }
                    SyncStatus.OPDATER -> {
                        val gid = e.googleEventId
                        if (gid == null) {
                            val id = KalenderApi.opret(token, kal, e.title, e.startMillis, e.endMillis, e.allDay, e.localUid, e.profileIds)
                            dao.upsert(e.copy(googleEventId = id, syncStatus = SyncStatus.OK))
                        } else {
                            KalenderApi.opdater(token, kal, gid, e.title, e.startMillis, e.endMillis, e.allDay, e.localUid, e.profileIds)
                            dao.upsert(e.copy(syncStatus = SyncStatus.OK))
                        }
                    }
                    SyncStatus.SLET -> {
                        e.googleEventId?.let { KalenderApi.slet(token, kal, it) }
                        dao.deleteById(e.id)
                    }
                }
            } catch (fejl: HttpFejl) {
                // 403/404: kalenderen findes ikke længere eller må ikke skrives til – opgiv ændringen.
                if (fejl.kode == 403 || fejl.kode == 404 || fejl.kode == 410) {
                    if (e.syncStatus == SyncStatus.OPRET) dao.deleteById(e.id) else dao.upsert(e.copy(syncStatus = SyncStatus.OK))
                } else {
                    throw fejl
                }
            }
        }
    }

    private suspend fun hentAlt(kalendere: List<dk.familietavlen.data.KalenderValg>, hent: suspend (String) -> String?) {
        val nu = System.currentTimeMillis()
        val fra = nu - 14L * 24 * 3_600_000
        val til = nu + 180L * 24 * 3_600_000
        for (k in kalendere) {
            val token = hent(k.konto) ?: continue
            val id = k.id
            val farve = k.farve
            val liste = KalenderApi.begivenheder(token, id, fra, til)
            db.withTransaction {
                dao.deleteSyncedInRange(id, fra, til)
                for (g in liste) {
                    val lokal = dao.getByGoogleId(id, g.id)
                    if (lokal != null && lokal.syncStatus != SyncStatus.OK) continue // ændring i kø vinder
                    dao.upsert(
                        CalendarEventEntity(
                            id = lokal?.id ?: 0,
                            localUid = g.tavleUid ?: g.icalUid?.let { "ical:$it" } ?: "g:$id:${g.id}",
                            googleCalendarId = id,
                            googleEventId = g.id,
                            title = g.titel,
                            startMillis = g.startMs,
                            endMillis = g.slutMs,
                            allDay = g.heleDagen,
                            colorArgb = farve,
                            profileIds = g.profiler.ifBlank { k.profilId?.toString().orEmpty() },
                            createdOnBoard = g.tavleUid != null,
                            syncStatus = SyncStatus.OK,
                            updatedAt = nu,
                        )
                    )
                }
            }
        }
        dao.deleteNotInCalendars(kalendere.map { it.id })
    }

    // ---------- Ændringer fra tavlen ----------

    /**
     * Opretter en ny begivenhed i alle valgte kalendere (eller kun lokalt, hvis ingen er valgt).
     */
    suspend fun opretBegivenhed(
        titel: String, startMs: Long, slutMs: Long, heleDagen: Boolean,
        profilIds: List<Long>, farve: Long?, kalendere: List<String>,
    ) {
        val uid = "tavle-" + UUID.randomUUID().toString()
        val nu = System.currentTimeMillis()
        val profiler = profilIds.joinToString(",")
        if (kalendere.isEmpty()) {
            dao.upsert(
                CalendarEventEntity(
                    localUid = uid, title = titel, startMillis = startMs, endMillis = slutMs, allDay = heleDagen,
                    colorArgb = farve, profileIds = profiler, updatedAt = nu,
                )
            )
        } else {
            for (k in kalendere) {
                dao.upsert(
                    CalendarEventEntity(
                        localUid = uid, googleCalendarId = k, title = titel, startMillis = startMs, endMillis = slutMs,
                        allDay = heleDagen, colorArgb = farve, profileIds = profiler, syncStatus = SyncStatus.OPRET, updatedAt = nu,
                    )
                )
            }
        }
        snart()
    }

    suspend fun opdaterBegivenhed(uid: String, titel: String, startMs: Long, slutMs: Long, heleDagen: Boolean, profilIds: List<Long>, farve: Long?) {
        val nu = System.currentTimeMillis()
        for (e in dao.getByUid(uid)) {
            val status = when {
                e.googleCalendarId == null -> SyncStatus.OK
                e.syncStatus == SyncStatus.OPRET -> SyncStatus.OPRET
                else -> SyncStatus.OPDATER
            }
            dao.upsert(
                e.copy(
                    title = titel, startMillis = startMs, endMillis = slutMs, allDay = heleDagen,
                    profileIds = profilIds.joinToString(","),
                    colorArgb = if (e.googleCalendarId == null) farve else e.colorArgb,
                    syncStatus = status, updatedAt = nu,
                )
            )
        }
        snart()
    }

    suspend fun sletBegivenhed(uid: String) {
        for (e in dao.getByUid(uid)) {
            if (e.googleEventId == null) dao.deleteById(e.id) else dao.upsert(e.copy(syncStatus = SyncStatus.SLET))
        }
        snart()
    }

    /** Når man logger ud: fjern alt hentet fra Google. */
    suspend fun glemGoogle() {
        dao.deleteAllSynced()
    }

    /** Fjern begivenheder fra kalendere, der ikke længere er valgt (fx efter en konto er logget ud). */
    suspend fun ryddOp() {
        val tilbage = settings.nu().kalendere.filter { it.vis }.map { it.id }
        dao.deleteNotInCalendars(tilbage)
    }
}
