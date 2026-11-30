package dk.familietavlen.google

import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import dk.familietavlen.AppContainer
import dk.familietavlen.data.KalenderValg
import kotlinx.coroutines.launch

object GoogleHjaelp {
    /** Henter kontoens kalendere og fletter dem med de valg, der allerede er gemt. */
    suspend fun opdaterKalendere(c: AppContainer, token: String) {
        val gamle = c.settings.nu().kalendere.associateBy { it.id }
        val nye = KalenderApi.kalendere(token).map { k ->
            val g = gamle[k.id]
            KalenderValg(
                id = k.id,
                navn = k.navn,
                farve = k.farve,
                vis = g?.vis ?: true,
                skriv = (g?.skriv ?: k.primaer) && k.kanSkrive,
                kanSkrive = k.kanSkrive,
                profilId = g?.profilId,
            )
        }
        c.settings.saetKalendere(nye)
    }

    suspend fun logUd(c: AppContainer) {
        c.settings.saetGoogleKonto(null)
        c.settings.saetKalendere(emptyList())
        c.sync.glemGoogle()
    }
}

/**
 * Giver en funktion, der starter Google-login (kontovalg og samtykke).
 * [paaResultat] kaldes med e-mailadressen ved succes eller en fejltekst.
 */
@Composable
fun rememberGoogleLogin(container: AppContainer, paaResultat: (email: String?, fejl: String?) -> Unit): () -> Unit {
    val scope = rememberCoroutineScope()
    val svar by rememberUpdatedState(paaResultat)

    suspend fun faerdig(token: String?) {
        if (token == null) {
            svar(null, "Google gav ikke adgang")
            return
        }
        try {
            val email = KalenderApi.kontoEmail(token)
            container.settings.saetGoogleKonto(email)
            GoogleHjaelp.opdaterKalendere(container, token)
            svar(email, null)
            container.sync.snart()
        } catch (e: Exception) {
            svar(null, "Kunne ikke hente kontoen: ${e.message?.take(120)}")
        }
    }

    val starter = rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { r ->
        if (r.resultCode == Activity.RESULT_OK) {
            scope.launch {
                try {
                    faerdig(container.google.resultatFraIntent(r.data).accessToken)
                } catch (e: Exception) {
                    svar(null, "Google-login fejlede: ${e.message?.take(120)}")
                }
            }
        } else {
            svar(null, "Login blev annulleret")
        }
    }

    return {
        scope.launch {
            try {
                val res = container.google.autoriser(null)
                val pi = res.pendingIntent
                if (res.hasResolution() && pi != null) {
                    starter.launch(IntentSenderRequest.Builder(pi.intentSender).build())
                } else {
                    faerdig(res.accessToken)
                }
            } catch (e: Exception) {
                svar(
                    null,
                    "Google-login fejlede: ${e.message?.take(160)}. Tjek at Android-klienten er oprettet i Google Cloud med den rigtige SHA-1.",
                )
            }
        }
    }
}
