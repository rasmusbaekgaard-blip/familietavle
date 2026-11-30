package dk.familietavlen.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

val Context.familieDataStore: DataStore<Preferences> by preferencesDataStore(name = "indstillinger")

data class Indstillinger(
    val opstartFaerdig: Boolean = false,
    val aktivProfilId: Long? = null,
    val kioskSlaaetTil: Boolean = true,
    val holdSkaermTaendt: Boolean = true,
    val natdaempning: Boolean = true,
    /** Minutter efter midnat. */
    val natStart: Int = 22 * 60,
    val natSlut: Int = 6 * 60,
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
    }

    val indstillinger: Flow<Indstillinger> = store.data.map { p ->
        Indstillinger(
            opstartFaerdig = p[K.opstartFaerdig] ?: false,
            aktivProfilId = p[K.aktivProfil],
            kioskSlaaetTil = p[K.kiosk] ?: true,
            holdSkaermTaendt = p[K.holdTaendt] ?: true,
            natdaempning = p[K.nat] ?: true,
            natStart = p[K.natStart] ?: (22 * 60),
            natSlut = p[K.natSlut] ?: (6 * 60),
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
}
