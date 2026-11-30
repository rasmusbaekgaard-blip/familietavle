package dk.familietavlen.sikkerhed

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

sealed interface PinResultat {
    data object Korrekt : PinResultat
    data class Forkert(val forsoegTilbage: Int) : PinResultat
    data class Spaerret(val sekunderTilbage: Long) : PinResultat
    /** Bruges fx når en ny PIN skal tastes igen for at bekræfte. */
    data class Besked(val tekst: String) : PinResultat
}

/**
 * Voksen-PIN.
 * - Koden gemmes aldrig i klartekst: kun et PBKDF2-hash med tilfældigt salt.
 * - 5 forkerte forsøg spærrer i 1 minut.
 * - Når koden er tastet rigtigt, er appen låst op i 2 minutter.
 */
class PinManager(private val store: DataStore<Preferences>) {

    private object K {
        val hash = stringPreferencesKey("pin_hash")
        val salt = stringPreferencesKey("pin_salt")
        val fejl = intPreferencesKey("pin_fejl")
        val spaerretTil = longPreferencesKey("pin_spaerret_til")
    }

    private val _laastOpTil = MutableStateFlow(0L)
    /** Tidspunkt (ms) hvor oplåsningen udløber. */
    val laastOpTil: StateFlow<Long> = _laastOpTil.asStateFlow()

    val harPin: Flow<Boolean> = store.data.map { !it[K.hash].isNullOrEmpty() }

    fun erLaastOp(nu: Long = System.currentTimeMillis()) = nu < _laastOpTil.value

    fun laas() {
        _laastOpTil.value = 0L
    }

    /** Forlænger oplåsningen, fx når en voksen stadig arbejder i indstillingerne. */
    fun forlaengOplaasning() {
        if (erLaastOp()) _laastOpTil.value = System.currentTimeMillis() + OPLAAST_MS
    }

    suspend fun opretPin(pin: String) {
        require(pin.length in 4..6 && pin.all { it.isDigit() })
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val hash = hash(pin, salt)
        store.edit {
            it[K.salt] = Base64.getEncoder().encodeToString(salt)
            it[K.hash] = Base64.getEncoder().encodeToString(hash)
            it[K.fejl] = 0
            it[K.spaerretTil] = 0L
        }
        _laastOpTil.value = System.currentTimeMillis() + OPLAAST_MS
    }

    /** Bruges når PIN er glemt og der er logget ind igen med Google (fase 4). */
    suspend fun sletPin() {
        store.edit {
            it.remove(K.hash)
            it.remove(K.salt)
            it[K.fejl] = 0
            it[K.spaerretTil] = 0L
        }
    }

    suspend fun tjek(pin: String): PinResultat {
        val p = store.data.first()
        val nu = System.currentTimeMillis()
        val spaerretTil = p[K.spaerretTil] ?: 0L
        if (nu < spaerretTil) return PinResultat.Spaerret((spaerretTil - nu + 999) / 1000)

        val gemtHash = p[K.hash]?.let { Base64.getDecoder().decode(it) }
        val salt = p[K.salt]?.let { Base64.getDecoder().decode(it) }
        if (gemtHash == null || salt == null) return PinResultat.Korrekt // Ingen PIN oprettet endnu

        val ok = MessageDigest.isEqual(gemtHash, hash(pin, salt))
        return if (ok) {
            store.edit {
                it[K.fejl] = 0
                it[K.spaerretTil] = 0L
            }
            _laastOpTil.value = nu + OPLAAST_MS
            PinResultat.Korrekt
        } else {
            val fejl = (p[K.fejl] ?: 0) + 1
            if (fejl >= MAKS_FORSOEG) {
                store.edit {
                    it[K.fejl] = 0
                    it[K.spaerretTil] = nu + SPAERRING_MS
                }
                PinResultat.Spaerret(SPAERRING_MS / 1000)
            } else {
                store.edit { it[K.fejl] = fejl }
                PinResultat.Forkert(MAKS_FORSOEG - fejl)
            }
        }
    }

    private suspend fun hash(pin: String, salt: ByteArray): ByteArray = withContext(Dispatchers.Default) {
        val spec = PBEKeySpec(pin.toCharArray(), salt, ITERATIONER, 256)
        try {
            SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }

    companion object {
        const val OPLAAST_MS = 2 * 60 * 1000L
        const val SPAERRING_MS = 60 * 1000L
        const val MAKS_FORSOEG = 5
        private const val ITERATIONER = 20_000
    }
}
