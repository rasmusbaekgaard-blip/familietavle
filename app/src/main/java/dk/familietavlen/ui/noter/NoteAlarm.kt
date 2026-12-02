package dk.familietavlen.ui.noter

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.media.ToneGenerator
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dk.familietavlen.AppContainer
import dk.familietavlen.data.StickyNoteEntity
import dk.familietavlen.sikkerhed.markerAktivitet
import dk.familietavlen.ui.tema.somFarve
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/** En alarm ringer højst så længe, før den stopper af sig selv. */
const val ALARM_MAKS_MS = 2 * 60 * 1000L

/**
 * Holder øje med sticky notes med alarm og ringer i appen, når tiden er inde.
 * Alarmen stopper, når den afvises eller efter højst 2 minutter.
 * "Slet efter alarm" sletter kun noten, når nogen har afvist alarmen – ellers bliver den stående.
 */
@Composable
fun NoteAlarmVagt(container: AppContainer) {
    val dao = container.db.noteDao()
    val alarmer by dao.observeAlarmNotes().collectAsStateWithLifecycle(initialValue = emptyList())
    val aktuelle by rememberUpdatedState(alarmer)
    var nuMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        while (isActive) {
            val nu = System.currentTimeMillis()
            nuMs = nu
            // Alarmer der har ringet i 2 minutter (eller blev overset, fx fordi tavlen var slukket) stopper.
            aktuelle.filter { nu - (it.alarmAt ?: nu) >= ALARM_MAKS_MS }
                .forEach { dao.stopAlarm(it.id, it.alarmAt!!) }
            delay(1000)
        }
    }

    val ringer = alarmer.firstOrNull { a ->
        val t = a.alarmAt ?: return@firstOrNull false
        nuMs >= t && nuMs - t < ALARM_MAKS_MS
    } ?: return
    val tidspunkt = ringer.alarmAt ?: return

    AlarmDialog(
        container = container,
        note = ringer,
        paaAfvis = {
            scope.launch {
                if (ringer.sletEfterAlarm) dao.sletEfterAlarm(ringer.id, tidspunkt)
                else dao.stopAlarm(ringer.id, tidspunkt)
            }
        },
    )
}

@Composable
private fun AlarmDialog(container: AppContainer, note: StickyNoteEntity, paaAfvis: () -> Unit) {
    val context = LocalContext.current
    val noegle = note.id to note.alarmAt

    // Tænd skærmen fra natdæmpning og ring, så længe dialogen er fremme.
    LaunchedEffect(noegle) { container.aktivitet.roert() }
    DisposableEffect(noegle) {
        val stop = startAlarmLyd(context)
        onDispose { stop() }
    }

    Dialog(
        onDismissRequest = {},
        properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false, usePlatformDefaultWidth = false),
    ) {
        Surface(
            color = note.colorArgb.somFarve(),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.width(720.dp).markerAktivitet(),
        ) {
            Column(
                Modifier.padding(36.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Icon(Icons.Filled.Alarm, contentDescription = null, tint = Color(0xFF1C1C1C), modifier = Modifier.padding(4.dp).width(72.dp).height(72.dp))
                Text(
                    "Alarm " + alarmTekst(note.alarmAt ?: 0L),
                    style = MaterialTheme.typography.titleLarge,
                    color = Color(0xFF3A3A3A),
                )
                Text(
                    note.text,
                    style = MaterialTheme.typography.headlineMedium,
                    color = Color(0xFF1C1C1C),
                    textAlign = TextAlign.Center,
                )
                if (note.sletEfterAlarm) {
                    Text("Noten slettes, når alarmen afvises", style = MaterialTheme.typography.bodyMedium, color = Color(0xFF3A3A3A))
                }
                Spacer(Modifier.height(4.dp))
                Button(
                    onClick = paaAfvis,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1C1C1C), contentColor = Color.White),
                    modifier = Modifier.fillMaxWidth().height(72.dp).testTag("alarm_afvis"),
                ) {
                    Text("Afvis alarm", style = MaterialTheme.typography.headlineSmall)
                }
            }
        }
    }
}

/** Starter alarmlyden i løkke og returnerer en funktion, der stopper den. */
private fun startAlarmLyd(context: Context): () -> Unit {
    val attr = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_ALARM)
        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
        .build()
    val uri = listOf(RingtoneManager.TYPE_ALARM, RingtoneManager.TYPE_RINGTONE, RingtoneManager.TYPE_NOTIFICATION)
        .firstNotNullOfOrNull { runCatching { RingtoneManager.getDefaultUri(it) }.getOrNull() }
    val spiller = uri?.let {
        runCatching {
            MediaPlayer().apply {
                setAudioAttributes(attr)
                setDataSource(context, it)
                isLooping = true
                prepare()
                start()
            }
        }.getOrNull()
    }
    if (spiller != null) {
        return { runCatching { spiller.stop() }; runCatching { spiller.release() } }
    }
    // Reserve: bip-tone, hvis tavlen ikke har en alarmlyd.
    val tone = runCatching { ToneGenerator(AudioManager.STREAM_ALARM, 100) }.getOrNull() ?: return {}
    val traad = Thread {
        try {
            while (!Thread.currentThread().isInterrupted) {
                tone.startTone(ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD, 1200)
                Thread.sleep(2000)
            }
        } catch (_: InterruptedException) {
        }
    }.apply { isDaemon = true; start() }
    return { traad.interrupt(); runCatching { tone.stopTone() }; runCatching { tone.release() } }
}

private val ALARM_UR = DateTimeFormatter.ofPattern("HH:mm", Locale("da", "DK"))
private val ALARM_DATO = DateTimeFormatter.ofPattern("EEE d. MMM 'kl.' HH:mm", Locale("da", "DK"))

/** "i dag kl. 18:30", "i morgen kl. 07:00" eller "fre 5. dec kl. 09:15". */
fun alarmTekst(ms: Long): String {
    val t = Instant.ofEpochMilli(ms).atZone(ZoneId.systemDefault())
    val idag = LocalDate.now()
    return when (t.toLocalDate()) {
        idag -> "i dag kl. " + t.format(ALARM_UR)
        idag.plusDays(1) -> "i morgen kl. " + t.format(ALARM_UR)
        else -> t.format(ALARM_DATO)
    }
}
