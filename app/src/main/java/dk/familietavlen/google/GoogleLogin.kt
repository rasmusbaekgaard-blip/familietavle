package dk.familietavlen.google

import android.accounts.AccountManager
import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import dk.familietavlen.AppContainer
import dk.familietavlen.data.KalenderValg
import kotlinx.coroutines.launch

object GoogleHjaelp {
    /**
     * Henter én kontos kalendere og fletter dem med de valg, der allerede er gemt.
     * Findes samme kalender allerede via en anden konto (fx delt), beholdes den konto, der kan skrive.
     */
    suspend fun opdaterKalendere(c: AppContainer, token: String, konto: String, profilId: Long?) {
        val alle = c.settings.nu().kalendere
        val gamle = alle.associateBy { it.id }
        val fraKonto = KalenderApi.kalendere(token)
        val nye = mutableListOf<KalenderValg>()
        for (k in fraKonto) {
            val g = gamle[k.id]
            // En kalender, der også ses via en anden konto (fx delt), bliver hos den konto der kan skrive –
            // men kontoens egen hovedkalender hører altid til kontoen selv.
            if (!k.primaer && g != null && g.konto != konto && (g.kanSkrive || !k.kanSkrive)) continue
            nye += KalenderValg(
                id = k.id,
                navn = k.navn,
                farve = k.farve,
                vis = g?.vis ?: true,
                skriv = (g?.skriv ?: (k.primaer && k.kanSkrive)) && k.kanSkrive,
                kanSkrive = k.kanSkrive,
                profilId = if (k.primaer) (profilId ?: g?.profilId) else g?.profilId,
                konto = konto,
            )
        }
        val nyeIds = nye.map { it.id }.toSet()
        // Behold andre kontis kalendere; erstat denne kontos.
        val resultat = alle.filter { it.id !in nyeIds && it.konto != konto } + nye
        c.settings.saetKalendere(resultat)
    }

    /** Hent kalenderlisten igen for alle konti. Returnerer fejltekster for konti, der fejlede. */
    suspend fun opdaterAlleKalendere(c: AppContainer): List<String> {
        val fejl = mutableListOf<String>()
        for (k in c.settings.nu().googleKonti) {
            try {
                opdaterKalendere(c, c.google.token(k.email), k.email, k.profilId)
            } catch (e: Exception) {
                fejl += "${k.email}: ${e.message?.take(100)}"
            }
        }
        return fejl
    }

    suspend fun logUd(c: AppContainer, konto: String) {
        c.settings.fjernGoogleKonto(konto)
        c.sync.ryddOp()
    }
}

/**
 * Giver en funktion, der starter Google-login for en person i familien:
 * 1) Android viser kontovælgeren (her kan man også tilføje en ny konto til tabletten),
 * 2) Google beder om samtykke for den valgte konto.
 * [paaResultat] kaldes med e-mailadressen ved succes eller en fejltekst.
 */
@Composable
fun rememberGoogleLogin(container: AppContainer, paaResultat: (email: String?, fejl: String?) -> Unit): (profilId: Long?) -> Unit {
    val scope = rememberCoroutineScope()
    val svar by rememberUpdatedState(paaResultat)
    val aktivitet = container.aktivitet

    suspend fun faerdig(token: String?) {
        val profil = container.google.ventendeProfil
        aktivitet.slipVaagen()
        if (token == null) {
            svar(null, "Google gav ikke adgang")
            return
        }
        try {
            val email = KalenderApi.kontoEmail(token)
            container.settings.tilfoejGoogleKonto(email, profil)
            GoogleHjaelp.opdaterKalendere(container, token, email, profil)
            svar(email, null)
            container.sync.snart()
        } catch (e: Exception) {
            svar(null, "Kunne ikke hente kontoen: ${e.message?.take(120)}")
        }
    }

    val samtykke = rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { r ->
        if (r.resultCode == Activity.RESULT_OK) {
            scope.launch {
                try {
                    faerdig(container.google.resultatFraIntent(r.data).accessToken)
                } catch (e: Exception) {
                    svar(null, "Google-login fejlede: ${e.message?.take(120)}")
                }
            }
        } else {
            aktivitet.slipVaagen()
            svar(null, "Login blev annulleret")
        }
    }

    suspend fun autoriser(email: String) {
        try {
            val res = container.google.autoriser(email)
            val pi = res.pendingIntent
            if (res.hasResolution() && pi != null) {
                aktivitet.holdVaagen(10 * 60_000L)
                samtykke.launch(IntentSenderRequest.Builder(pi.intentSender).build())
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

    val kontovaelger = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { r ->
        val navn = r.data?.getStringExtra(AccountManager.KEY_ACCOUNT_NAME)
        if (r.resultCode == Activity.RESULT_OK && navn != null) {
            scope.launch { autoriser(navn) }
        } else {
            aktivitet.slipVaagen()
            svar(null, "Ingen konto valgt")
        }
    }

    return { profilId ->
        container.google.ventendeProfil = profilId
        // Login foregår i andre vinduer (kontovælger, samtykke) – tavlen skal ikke springe til forsiden imens.
        aktivitet.holdVaagen(10 * 60_000L)
        try {
            kontovaelger.launch(
                AccountManager.newChooseAccountIntent(null, null, arrayOf("com.google"), null, null, null, null)
            )
        } catch (e: Exception) {
            svar(null, "Kunne ikke åbne kontovælgeren: ${e.message?.take(120)}")
        }
    }
}
