package dk.familietavlen.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

val Context.familieDataStore: DataStore<Preferences> by preferencesDataStore(name = "indstillinger")

/** En Google-konto der er logget ind på tavlen, og hvem i familien den tilhører. */
data class GoogleKontoValg(val email: String, val profilId: Long?)

/** En Google-kalender man har valgt at vise og/eller skrive til. */
data class KalenderValg(
    val id: String,
    val navn: String,
    val farve: Long,
    val vis: Boolean,
    val skriv: Boolean,
    val kanSkrive: Boolean,
    /** Den person i familien, kalenderen tilhører (bruges til farve og billede). */
    val profilId: Long? = null,
    /** Den Google-konto, kalenderen hentes og skrives med. */
    val konto: String = "",
)

data class Indstillinger(
    val opstartFaerdig: Boolean = false,
    val aktivProfilId: Long? = null,
    val kioskSlaaetTil: Boolean = true,
    val holdSkaermTaendt: Boolean = true,
    val natdaempning: Boolean = true,
    /** Minutter efter midnat. */
    val natStart: Int = 22 * 60,
    val natSlut: Int = 6 * 60,
    val mailModtagere: List<String> = emptyList(),
    /** Den første (primære) konto – bruges til backup og som standard-afsender. */
    val googleKonto: String? = null,
    val googleKonti: List<GoogleKontoValg> = emptyList(),
    val kalendere: List<KalenderValg> = emptyList(),
    val sidsteSync: Long = 0L,
    val syncFejl: String? = null,
    val sidsteBackup: Long = 0L,
    val backupFejl: String? = null,
)

class SettingsRepository(private val store: DataStore<Preferences>) {

    private object K {
        val opstartFaerdig = booleanPreferencesKey("opstart_faerdig")
        val aktivProfil = longPreferencesKey("aktiv_profil")
        val kiosk = booleanPreferencesKey("kiosk")
        val holdTaendt = booleanPreferencesKey("hold_taendt")
        val nat = booleanPreferencesKey("nat")
        val natStart = intPreferencesKey("nat_start")
        val natSlut = intPreferencesKey("nat_slut")
        val mail = stringSetPreferencesKey("mail_modtagere")
        val google = stringPreferencesKey("google_konto")
        val konti = stringPreferencesKey("google_konti")
        val kalendere = stringPreferencesKey("kalendere")
        val sidsteSync = longPreferencesKey("sidste_sync")
        val syncFejl = stringPreferencesKey("sync_fejl")
        val sidsteBackup = longPreferencesKey("sidste_backup")
        val backupFejl = stringPreferencesKey("backup_fejl")
    }

    val indstillinger: Flow<Indstillinger> = store.data.map { p ->
        // Tidligere versioner havde kun én konto (google_konto).
        val konti = laesKonti(p[K.konti]).ifEmpty { p[K.google]?.let { listOf(GoogleKontoValg(it, null)) } ?: emptyList() }
        val primaer = konti.firstOrNull()?.email
        Indstillinger(
            opstartFaerdig = p[K.opstartFaerdig] ?: false,
            aktivProfilId = p[K.aktivProfil],
            kioskSlaaetTil = p[K.kiosk] ?: true,
            holdSkaermTaendt = p[K.holdTaendt] ?: true,
            natdaempning = p[K.nat] ?: true,
            natStart = p[K.natStart] ?: (22 * 60),
            natSlut = p[K.natSlut] ?: (6 * 60),
            mailModtagere = (p[K.mail] ?: emptySet()).sorted(),
            googleKonto = primaer,
            googleKonti = konti,
            kalendere = laesKalendere(p[K.kalendere], primaer),
            sidsteSync = p[K.sidsteSync] ?: 0L,
            syncFejl = p[K.syncFejl],
            sidsteBackup = p[K.sidsteBackup] ?: 0L,
            backupFejl = p[K.backupFejl],
        )
    }

    suspend fun nu(): Indstillinger = indstillinger.first()

    suspend fun saetOpstartFaerdig() = store.edit { it[K.opstartFaerdig] = true }
    suspend fun saetAktivProfil(id: Long) = store.edit { it[K.aktivProfil] = id }
    suspend fun saetKiosk(on: Boolean) = store.edit { it[K.kiosk] = on }
    suspend fun saetHoldTaendt(on: Boolean) = store.edit { it[K.holdTaendt] = on }
    suspend fun saetNatdaempning(on: Boolean) = store.edit { it[K.nat] = on }
    suspend fun saetNatTider(start: Int, slut: Int) = store.edit {
        it[K.natStart] = start
        it[K.natSlut] = slut
    }

    suspend fun saetMailModtagere(liste: List<String>) = store.edit { it[K.mail] = liste.toSet() }

    /** Tilføjer (eller opdaterer) en Google-konto. Eksisterende konti beholder deres plads. */
    suspend fun tilfoejGoogleKonto(email: String, profilId: Long?) = store.edit { p ->
        val gamle = nuvaerendeKonti(p)
        val ny = if (gamle.any { it.email.equals(email, true) }) {
            gamle.map { if (it.email.equals(email, true)) GoogleKontoValg(it.email, profilId ?: it.profilId) else it }
        } else {
            gamle + GoogleKontoValg(email, profilId)
        }
        // Gem kalendernes konto eksplicit, før den gamle enkelt-konto fjernes.
        p[K.kalendere] = skrivKalendere(laesKalendere(p[K.kalendere], gamle.firstOrNull()?.email))
        p[K.konti] = skrivKonti(ny)
        p.remove(K.google)
        Unit
    }

    suspend fun saetKontoProfil(email: String, profilId: Long?) = store.edit { p ->
        p[K.konti] = skrivKonti(nuvaerendeKonti(p).map { if (it.email == email) it.copy(profilId = profilId) else it })
        p.remove(K.google)
        Unit
    }

    /** Fjerner en konto og dens kalendere. */
    suspend fun fjernGoogleKonto(email: String) = store.edit { p ->
        val foer = nuvaerendeKonti(p)
        val kal = laesKalendere(p[K.kalendere], foer.firstOrNull()?.email).filter { it.konto != email }
        p[K.kalendere] = skrivKalendere(kal)
        p[K.konti] = skrivKonti(foer.filter { it.email != email })
        p.remove(K.google)
        Unit
    }

    private fun nuvaerendeKonti(p: Preferences): List<GoogleKontoValg> =
        laesKonti(p[K.konti]).ifEmpty { p[K.google]?.let { listOf(GoogleKontoValg(it, null)) } ?: emptyList() }

    private fun laesKonti(tekst: String?): List<GoogleKontoValg> {
        if (tekst.isNullOrBlank()) return emptyList()
        return try {
            val a = JSONArray(tekst)
            (0 until a.length()).map { i ->
                val o = a.getJSONObject(i)
                GoogleKontoValg(o.getString("email"), o.optLong("profil", -1L).takeIf { it > 0 })
            }
        } catch (e: Exception) {
            emptyList()
        }
    }

    private fun skrivKonti(liste: List<GoogleKontoValg>): String {
        val a = JSONArray()
        liste.forEach { a.put(JSONObject().put("email", it.email).put("profil", it.profilId ?: -1L)) }
        return a.toString()
    }

    suspend fun saetKalendere(liste: List<KalenderValg>) = store.edit { it[K.kalendere] = skrivKalendere(liste) }

    suspend fun saetSyncStatus(tid: Long, fejl: String?) = store.edit {
        it[K.sidsteSync] = tid
        if (fejl == null) {
            it.remove(K.syncFejl)
        } else {
            it[K.syncFejl] = fejl
        }
        Unit
    }

    suspend fun saetBackupStatus(tid: Long?, fejl: String?) = store.edit {
        if (tid != null) {
            it[K.sidsteBackup] = tid
        }
        if (fejl == null) {
            it.remove(K.backupFejl)
        } else {
            it[K.backupFejl] = fejl
        }
        Unit
    }

    /** Indstillinger der tages med i backup (ikke PIN og login). */
    suspend fun eksporter(): JSONObject {
        val s = nu()
        return JSONObject()
            .put("holdTaendt", s.holdSkaermTaendt)
            .put("nat", s.natdaempning)
            .put("natStart", s.natStart)
            .put("natSlut", s.natSlut)
            .put("mail", JSONArray(s.mailModtagere))
            .put("kalendere", skrivKalendere(s.kalendere))
            .put("aktivProfil", s.aktivProfilId ?: -1L)
    }

    suspend fun importer(json: JSONObject) {
        store.edit { p ->
            p[K.holdTaendt] = json.optBoolean("holdTaendt", true)
            p[K.nat] = json.optBoolean("nat", true)
            p[K.natStart] = json.optInt("natStart", 22 * 60)
            p[K.natSlut] = json.optInt("natSlut", 6 * 60)
            val mail = json.optJSONArray("mail")
            if (mail != null) p[K.mail] = (0 until mail.length()).map { mail.getString(it) }.toSet()
            json.optString("kalendere", "").takeIf { it.isNotBlank() }?.let { p[K.kalendere] = it }
            val profil = json.optLong("aktivProfil", -1L)
            if (profil > 0) p[K.aktivProfil] = profil
            p[K.opstartFaerdig] = true
        }
    }

    private fun laesKalendere(tekst: String?, primaer: String?): List<KalenderValg> {
        if (tekst.isNullOrBlank()) return emptyList()
        return try {
            val a = JSONArray(tekst)
            (0 until a.length()).map { i ->
                val o = a.getJSONObject(i)
                KalenderValg(
                    id = o.getString("id"),
                    navn = o.optString("navn", o.getString("id")),
                    farve = o.optLong("farve", 0xFF8AB6F0),
                    vis = o.optBoolean("vis", true),
                    skriv = o.optBoolean("skriv", false),
                    kanSkrive = o.optBoolean("kanSkrive", true),
                    profilId = o.optLong("profil", -1L).takeIf { it > 0 },
                    konto = o.optString("konto", "").ifBlank { primaer.orEmpty() },
                )
            }
        } catch (e: Exception) {
            emptyList()
        }
    }

    private fun skrivKalendere(liste: List<KalenderValg>): String {
        val a = JSONArray()
        liste.forEach { k ->
            a.put(
                JSONObject()
                    .put("id", k.id).put("navn", k.navn).put("farve", k.farve)
                    .put("vis", k.vis).put("skriv", k.skriv).put("kanSkrive", k.kanSkrive)
                    .put("profil", k.profilId ?: -1L)
                    .put("konto", k.konto)
            )
        }
        return a.toString()
    }
}
