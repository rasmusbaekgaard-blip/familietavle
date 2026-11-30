package dk.familietavlen.ui.indkoeb

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat

/** Talegenkendelse på dansk via Androids SpeechRecognizer (virker også når appen er fastgjort). */
@Stable
class TaleStyring internal constructor(private val context: Context) {
    var lytter by mutableStateOf(false)
        internal set
    var delvis by mutableStateOf("")
        internal set
    var fejl by mutableStateOf<String?>(null)
        internal set

    internal var genkender: SpeechRecognizer? = null
    internal var start: () -> Unit = {}

    val tilgaengelig: Boolean get() = SpeechRecognizer.isRecognitionAvailable(context)

    fun lyt() = start()

    fun stop() {
        genkender?.stopListening()
    }
}

@Composable
fun rememberTale(paaResultat: (String) -> Unit): TaleStyring {
    val context = LocalContext.current
    val resultat by rememberUpdatedState(paaResultat)
    val styring = remember { TaleStyring(context) }

    fun startLytning() {
        val g = styring.genkender ?: SpeechRecognizer.createSpeechRecognizer(context).also { ny ->
            ny.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    styring.lytter = true
                    styring.fejl = null
                }
                override fun onBeginningOfSpeech() {}
                override fun onRmsChanged(rmsdB: Float) {}
                override fun onBufferReceived(buffer: ByteArray?) {}
                override fun onEndOfSpeech() {
                    styring.lytter = false
                }
                override fun onError(error: Int) {
                    styring.lytter = false
                    styring.delvis = ""
                    styring.fejl = when (error) {
                        SpeechRecognizer.ERROR_NO_MATCH, SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "Jeg hørte ikke noget – prøv igen"
                        SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Talegenkendelse kræver internet (eller dansk offline-sprogpakke)"
                        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Mikrofonen er ikke tilladt"
                        else -> "Talegenkendelsen fejlede ($error)"
                    }
                }
                override fun onResults(results: Bundle?) {
                    styring.lytter = false
                    styring.delvis = ""
                    val tekst = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                    if (!tekst.isNullOrBlank()) resultat(tekst)
                }
                override fun onPartialResults(partialResults: Bundle?) {
                    styring.delvis = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()
                }
                override fun onEvent(eventType: Int, params: Bundle?) {}
            })
            styring.genkender = ny
        }
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE, "da-DK")
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "da-DK")
            .putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            .putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        styring.fejl = null
        styring.lytter = true
        g.startListening(intent)
    }

    val tilladelse = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        if (ok) {
            startLytning()
        } else {
            styring.fejl = "Mikrofonen er ikke tilladt"
        }
    }

    styring.start = {
        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            styring.fejl = "Talegenkendelse findes ikke på denne tablet"
        } else if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
            startLytning()
        } else {
            tilladelse.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            styring.genkender?.destroy()
            styring.genkender = null
        }
    }
    return styring
}
