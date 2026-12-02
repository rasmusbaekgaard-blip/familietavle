package dk.familietavlen.sikkerhed

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardHide
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp

/**
 * Et tryk, som ingen knap eller tekstfelt tager imod (fx på tom baggrund eller en overskrift),
 * lukker tastaturet. Tryk i tekstfelter og på knapper påvirkes ikke.
 */
fun Modifier.skjulTastaturVedTryk(): Modifier = composed {
    val fokus = LocalFocusManager.current
    val tastatur = LocalSoftwareKeyboardController.current
    pointerInput(Unit) {
        awaitEachGesture {
            awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            // Følg trykket i Final-pas, dvs. efter at knapper, tekstfelter og rulning har haft det.
            // Har nogen taget trykket (eller rullet), gør vi intet.
            var skjul = false
            while (true) {
                val haendelse = awaitPointerEvent(PointerEventPass.Final)
                if (haendelse.changes.any { it.isConsumed }) break
                if (haendelse.changes.all { !it.pressed }) {
                    skjul = true
                    break
                }
            }
            if (skjul) {
                fokus.clearFocus(force = true)
                tastatur?.hide()
            }
        }
    }
}

/** Fuld skærm skjuler Androids egen "luk tastatur"-pil, så tavlen viser sin egen knap lige over tastaturet. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SkjulTastaturKnap() {
    if (!WindowInsets.isImeVisible) return
    val fokus = LocalFocusManager.current
    val tastatur = LocalSoftwareKeyboardController.current
    Box(
        Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.ime).padding(16.dp),
        contentAlignment = Alignment.BottomEnd,
    ) {
        Button(
            onClick = { fokus.clearFocus(force = true); tastatur?.hide() },
            modifier = Modifier.testTag("skjul_tastatur"),
        ) {
            Icon(Icons.Filled.KeyboardHide, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Skjul tastatur")
        }
    }
}
