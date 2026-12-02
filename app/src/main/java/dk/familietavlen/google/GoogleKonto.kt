package dk.familietavlen.google

import android.accounts.Account
import android.content.Context
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.AuthorizationResult
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.Scope
import com.google.android.gms.tasks.Task
import dk.familietavlen.data.SettingsRepository
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/** Venter på en Google Play Services-Task uden ekstra biblioteker. */
suspend fun <T> Task<T>.vent(): T = suspendCancellableCoroutine { fortsaet ->
    addOnSuccessListener { fortsaet.resume(it) }
    addOnFailureListener { fortsaet.resumeWithException(it) }
    addOnCanceledListener { fortsaet.cancel() }
}

class IkkeLoggetIndException(besked: String) : Exception(besked)

/**
 * Adgang til Google via Androids AuthorizationClient.
 * Giver adgangsnøgler (access tokens) til Kalender, Gmail (kun afsendelse) og Drive (appens skjulte mappe).
 */
class GoogleKonto(private val context: Context, private val settings: SettingsRepository) {

    /** Den person, et igangværende login er til. Ligger her, så den overlever skærmskift under login. */
    @Volatile
    var ventendeProfil: Long? = null

    companion object {
        val SCOPES = listOf(
            "https://www.googleapis.com/auth/calendar",
            "https://www.googleapis.com/auth/gmail.send",
            "https://www.googleapis.com/auth/drive.appdata",
        )
    }

    fun anmodning(konto: String?): AuthorizationRequest {
        val b = AuthorizationRequest.builder().setRequestedScopes(SCOPES.map { Scope(it) })
        if (konto != null) b.setAccount(Account(konto, "com.google"))
        return b.build()
    }

    /** Starter autorisering. Har resultatet en "resolution", skal brugeren vælge konto/give samtykke. */
    suspend fun autoriser(konto: String?): AuthorizationResult =
        Identity.getAuthorizationClient(context).authorize(anmodning(konto)).vent()

    fun resultatFraIntent(data: android.content.Intent?): AuthorizationResult =
        Identity.getAuthorizationClient(context).getAuthorizationResultFromIntent(data)

    /**
     * Henter en adgangsnøgle uden at vise noget – for [konto], eller den primære konto.
     * Kaster IkkeLoggetIndException hvis det ikke kan lade sig gøre.
     */
    suspend fun token(konto: String? = null): String {
        val konto = konto ?: settings.nu().googleKonto ?: throw IkkeLoggetIndException("Ikke logget ind med Google")
        val res = try {
            autoriser(konto)
        } catch (e: Exception) {
            throw IkkeLoggetIndException("Google-login fejlede: ${e.message}")
        }
        if (res.hasResolution()) throw IkkeLoggetIndException("$konto skal logge ind igen under Indstillinger → Google")
        return res.accessToken ?: throw IkkeLoggetIndException("Ingen adgang fra Google")
    }

    suspend fun erForbundet(): Boolean = settings.nu().googleKonto != null
}
