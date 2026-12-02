package dk.familietavlen

import android.graphics.Bitmap
import android.util.Log
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.printToLog
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.click
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/**
 * Gennemgår hele appen i emulatoren (2000×1200 som Lenovo Tab P11) og gemmer skærmbilleder.
 * Fejl i et trin stopper ikke testen – de skrives i rapport.txt, så alle skærme bliver fotograferet.
 */
@RunWith(AndroidJUnit4::class)
class SkaermTest {

    @get:Rule
    val compose = createEmptyComposeRule()

    private val instr = InstrumentationRegistry.getInstrumentation()
    private val app get() = instr.targetContext.applicationContext as FamilieApp
    private val mappe: File by lazy {
        File(instr.targetContext.filesDir, "skaermbilleder").apply { deleteRecursively(); mkdirs() }
    }
    private val rapport = StringBuilder()
    private var nr = 1

    private fun foto(navn: String) {
        try {
            compose.waitForIdle()
        } catch (_: Throwable) {
        }
        Thread.sleep(700)
        val bmp: Bitmap? = instr.uiAutomation.takeScreenshot()
        if (bmp != null) {
            File(mappe, String.format("%02d_%s.png", nr++, navn)).outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
    }

    private fun trin(navn: String, blok: () -> Unit) {
        try {
            blok()
            rapport.append("OK   ").append(navn).append('\n')
        } catch (t: Throwable) {
            Log.e("SkaermTest", "Trin fejlede: $navn", t)
            rapport.append("FEJL ").append(navn).append(": ").append(t.toString().take(400)).append('\n')
            foto("FEJL_$navn")
            runCatching { compose.onAllNodes(isRoot()).printToLog("TRAE", maxDepth = Int.MAX_VALUE) }
            // Luk eventuelle åbne dialoger
            repeat(2) { runCatching { compose.onAllNodesWithText("Annuller").onLast().performClick() } }
        }
        File(mappe, "rapport.txt").writeText(rapport.toString())
    }

    private fun vent(tekst: String, ms: Long = 10_000) {
        compose.waitUntil(ms) { compose.onAllNodesWithText(tekst).fetchSemanticsNodes().isNotEmpty() }
    }

    private fun ventTag(tag: String, ms: Long = 10_000) {
        compose.waitUntil(ms) { compose.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty() }
    }

    private fun tastaturVises(): Boolean {
        val fd = instr.uiAutomation.executeShellCommand("dumpsys input_method")
        val tekst = android.os.ParcelFileDescriptor.AutoCloseInputStream(fd).bufferedReader().use { it.readText() }
        return tekst.contains("mInputShown=true")
    }

    private fun ventTastatur(vises: Boolean, ms: Long = 6_000) {
        val slut = System.currentTimeMillis() + ms
        while (System.currentTimeMillis() < slut) {
            if (tastaturVises() == vises) return
            Thread.sleep(300)
        }
        error(if (vises) "Tastaturet kom ikke frem" else "Tastaturet forsvandt ikke")
    }

    private fun harTag(tag: String) = compose.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()

    private fun tastPin(kode: String = "1234") {
        ventTag("pin_OK")
        kode.forEach { c -> compose.onNodeWithTag("pin_$c").performClick() }
        compose.onNodeWithTag("pin_OK").performClick()
        compose.waitForIdle()
        Thread.sleep(800)
    }

    private fun fane(navn: String) {
        compose.onNodeWithTag("fane_$navn").performClick()
        compose.waitForIdle()
        Thread.sleep(600)
        if (harTag("pin_OK")) tastPin()
    }

    private fun tilfoejPerson(navn: String, rolle: String) {
        compose.onNodeWithText("Tilføj familiemedlem").performClick()
        ventTag("profil_navn")
        compose.onNodeWithTag("profil_navn").performTextInput(navn)
        compose.onNodeWithTag("rolle_$rolle").performClick()
        compose.onNodeWithText("Gem").performClick()
        vent(navn)
    }

    @Test
    fun gennemgang() {
        runBlocking { app.container.settings.saetKiosk(false) }
        ActivityScenario.launch(MainActivity::class.java)
        Thread.sleep(2500)
        foto("velkommen")

        trin("opstart") {
            vent("Kom i gang")
            compose.onNodeWithText("Kom i gang").performClick()
            foto("pin_opret")
            tastPin()
            foto("pin_gentag")
            tastPin()
            vent("Tilføj familiemedlem")
            compose.onNodeWithText("Tilføj familiemedlem").performClick()
            ventTag("profil_navn")
            foto("profil_dialog")
            compose.onAllNodesWithText("Annuller").onLast().performClick()
            tilfoejPerson("Far", "VOKSEN")
            tilfoejPerson("Mor", "VOKSEN")
            tilfoejPerson("Emil", "SKOLEBARN")
            tilfoejPerson("Ida", "BOERNEHAVEBARN")
            foto("familie")
            compose.onNodeWithText("Videre").performClick()
            vent("Start Familietavlen")
            foto("naesten_faerdig")
            compose.onNodeWithText("Start Familietavlen").performClick()
            ventTag("fane_HJEM", 15_000)
        }
        foto("forside_tom")

        trin("indstillinger") {
            app.container.pin.laas()
            compose.onNodeWithTag("fane_INDSTILLINGER").performClick()
            ventTag("pin_OK")
            foto("pin_dialog")
            tastPin()
            vent("Indlæs eksempeldata")
            foto("indstillinger")
            compose.onNodeWithText("Indlæs eksempeldata").performScrollTo()
            foto("indstillinger_nederst")
            compose.onNodeWithText("Indlæs eksempeldata").performClick()
            vent("Indlæs")
            compose.onNodeWithText("Indlæs").performClick()
            Thread.sleep(2500)
        }

        trin("forside") {
            fane("HJEM")
            Thread.sleep(1500)
            foto("forside")
            compose.onAllNodesWithText("Red seng").onFirst().performClick()
            Thread.sleep(800)
            foto("forside_pligt_krydset")
        }

        trin("kalender") {
            fane("KALENDER")
            foto("kalender_uge")
            compose.onNodeWithText("Måned").performClick()
            foto("kalender_maaned")
            compose.onNodeWithText("Dag").performClick()
            foto("kalender_dag")
            compose.onNodeWithText("Uge").performClick()
            compose.onNodeWithText("Ny aftale").performClick()
            vent("Hvem gælder det?")
            foto("kalender_ny_aftale")
            compose.onAllNodesWithText("16:00").onFirst().performClick()
            Thread.sleep(800)
            foto("tidsvaelger")
            compose.onAllNodesWithText("Annuller").onLast().performClick()
            Thread.sleep(500)
            compose.onAllNodesWithTag("dato_knap").onFirst().performClick()
            Thread.sleep(800)
            foto("datovaelger")
            compose.onAllNodesWithText("Annuller").onLast().performClick()
            Thread.sleep(500)
            compose.onAllNodesWithText("Annuller").onLast().performClick()
        }

        trin("grundskema") {
            fane("INDSTILLINGER")
            vent("Åbn grundskema")
            compose.onNodeWithText("Åbn grundskema").performClick()
            vent("Grundskema")
            foto("grundskema_skole")
            compose.onAllNodesWithText("Tilføj time").onFirst().performClick()
            vent("Ny time")
            foto("grundskema_ny_time")
            compose.onAllNodesWithText("Annuller").onLast().performClick()
            Thread.sleep(500)
            compose.onAllNodesWithText("Børnehave").onLast().performClick()
            Thread.sleep(800)
            foto("grundskema_boernehave")
            compose.onNodeWithContentDescription("Tilbage til indstillinger").performClick()
            Thread.sleep(500)
        }

        trin("skole") {
            fane("SKOLE")
            foto("skole_uge")
            compose.onAllNodesWithText("Ret dagen").onFirst().performClick()
            vent("Gem dagen")
            foto("skole_ret_dag")
            compose.onAllNodesWithText("Annuller").onLast().performClick()
        }

        trin("boernehave") {
            fane("BOERNEHAVE")
            foto("boernehave_uge")
            compose.onAllNodesWithText("Ret dagen").onFirst().performClick()
            vent("Gem for denne dag")
            foto("boernehave_ret_dag")
            compose.onAllNodesWithText("Annuller").onLast().performClick()
        }

        trin("voksen_laas") {
            // Koden låses, når tavlen er tilbage på forsiden.
            fane("HJEM")
            Thread.sleep(500)
            check(!app.container.pin.erLaastOp()) { "Voksen-koden skulle være låst på forsiden" }
            fane("SKOLE")
            compose.onAllNodesWithText("Ret dagen").onFirst().performClick()
            ventTag("pin_OK")
            foto("skole_kraever_pin")
            tastPin()
            vent("Gem dagen")
            compose.onAllNodesWithText("Annuller").onLast().performClick()
            // Koden huskes på de andre faner, indtil forsiden.
            fane("OPSKRIFTER")
            compose.onNodeWithContentDescription("Ny opskrift").performClick()
            Thread.sleep(800)
            check(!harTag("pin_OK")) { "Koden skulle huskes, indtil tavlen er på forsiden" }
            foto("ny_opskrift_uden_ny_kode")
            compose.onAllNodesWithText("Annuller").onLast().performClick()
            check(harTag("laas_knap")) { "Lås-knappen skulle vises, mens koden er låst op" }
            compose.onNodeWithTag("laas_knap").performClick()
            Thread.sleep(600)
            check(!app.container.pin.erLaastOp()) { "Lås-knappen skulle låse" }
            check(!harTag("laas_knap"))
            fane("BOERNEHAVE")
            compose.onAllNodesWithText("Ret dagen").onFirst().performClick()
            ventTag("pin_OK")
            compose.onAllNodesWithText("Annuller").onLast().performClick()
            Thread.sleep(400)
            check(!harTag("pin_OK") && compose.onAllNodesWithText("Gem for denne dag").fetchSemanticsNodes().isEmpty()) {
                "Børnehaven må ikke kunne rettes uden kode"
            }
        }

        trin("pligter") {
            fane("PLIGTER")
            foto("pligter")
            compose.onAllNodesWithText("Ny pligt").onFirst().performClick()
            Thread.sleep(600)
            if (harTag("pin_OK")) tastPin()
            vent("Stjerner for pligten")
            foto("pligter_ny")
            compose.onAllNodesWithText("Annuller").onLast().performClick()
        }

        trin("madplan") {
            fane("MADPLAN")
            foto("madplan")
            app.container.pin.laas()
            compose.onNodeWithText("Tacos").performClick()
            Thread.sleep(800)
            foto("madplan_kraever_pin")
            compose.onAllNodesWithText("Annuller").onLast().performClick()
        }

        trin("profil_dialog") {
            fane("INDSTILLINGER")
            compose.onAllNodesWithContentDescription("Redigér Ida").onFirst().performClick()
            Thread.sleep(800)
            foto("profil_rediger")
            compose.onAllNodesWithText("Annuller").onLast().performClick()
        }

        trin("opskrifter") {
            fane("OPSKRIFTER")
            foto("opskrifter")
            compose.onNodeWithText("Søg").performTextInput("Kalvefrikassé")
            Thread.sleep(600)
            foto("opskrift_ny_ret")
            compose.onNode(hasSetTextAction()).performTextReplacement("Lasagne")
            Thread.sleep(600)
            compose.onAllNodesWithText("Lasagne").onFirst().performClick()
            foto("opskrift_lasagne")
        }

        trin("indkoeb") {
            fane("INDKOEB")
            foto("indkoeb_tom")
            compose.onNodeWithTag("indkoeb_input").performTextInput("to liter mælk, æg og et rugbrød")
            compose.onNodeWithTag("indkoeb_tilfoej").performClick()
            Thread.sleep(800)
            runCatching { compose.onNodeWithText("Bananer").performClick() }
            runCatching { compose.onNodeWithText("Toiletpapir").performClick() }
            Thread.sleep(800)
            foto("indkoeb")
        }

        trin("noter") {
            fane("NOTER")
            foto("noter")
            compose.onNodeWithText("Ny note").performClick()
            Thread.sleep(600)
            foto("noter_ny")
            compose.onAllNodesWithText("Annuller").onLast().performClick()
        }

        trin("tastatur") {
            fane("NOTER")
            // 1) Knappen "Skjul tastatur" i hovedvinduet.
            compose.onAllNodesWithText("Tilføj punkt …").onFirst().performTouchInput { click() }
            ventTastatur(true)
            Thread.sleep(800)
            check(harTag("skjul_tastatur")) { "Knappen 'Skjul tastatur' skulle vises" }
            foto("tastatur_med_knap")
            compose.onNodeWithTag("skjul_tastatur").performClick()
            ventTastatur(false)
            // 2) Tryk på tom plads i hovedvinduet.
            compose.onAllNodesWithText("Tilføj punkt …").onFirst().performTouchInput { click() }
            ventTastatur(true)
            compose.onNodeWithText("Huskeliste").performTouchInput { click() }
            ventTastatur(false)
            // 3) Tryk ved siden af tekstfeltet i en dialog.
            compose.onNodeWithText("Ny note").performClick()
            vent("Ny sticky note")
            compose.onAllNodes(hasSetTextAction()).onLast().performTouchInput { click() }
            ventTastatur(true)
            compose.onNodeWithText("Ny sticky note").performTouchInput { click() }
            ventTastatur(false)
            check(compose.onAllNodesWithText("Ny sticky note").fetchSemanticsNodes().isNotEmpty()) { "Dialogen skulle blive stående" }
            // 4) Tryk i tekstfeltet igen må ikke lukke tastaturet.
            compose.onAllNodes(hasSetTextAction()).onLast().performTouchInput { click() }
            ventTastatur(true)
            compose.onAllNodes(hasSetTextAction()).onLast().performTouchInput { click() }
            Thread.sleep(1_000)
            check(tastaturVises()) { "Tryk i tekstfeltet lukkede tastaturet" }
            compose.onAllNodesWithText("Annuller").onLast().performClick()
            // 5) Skift af fane lukker tastaturet.
            compose.onAllNodesWithText("Tilføj punkt …").onFirst().performTouchInput { click() }
            ventTastatur(true)
            fane("INDKOEB")
            ventTastatur(false)
        }

        trin("note_alarm") {
            fane("NOTER")
            compose.onNodeWithText("Ny note").performClick()
            vent("Ny sticky note")
            compose.onAllNodes(hasSetTextAction()).onLast().performTextInput("Hent pakke")
            compose.onNodeWithTag("note_alarm").performClick()
            compose.onNodeWithTag("note_slet_efter").performClick()
            foto("note_med_alarm")
            compose.onNodeWithText("Gem").performClick()
            vent("Hent pakke")
            foto("note_kort_med_alarm")

            val dao = app.container.db.noteDao()
            fun ny(tekst: String, slet: Boolean) = runBlocking {
                dao.upsertNote(dk.familietavlen.data.StickyNoteEntity(
                    text = tekst, colorArgb = 0xFFFFE082, authorProfileId = null,
                    createdAt = System.currentTimeMillis(), alarmAt = System.currentTimeMillis() - 1000, sletEfterAlarm = slet,
                ))
            }
            // 1) Afvis uden "slet efter alarm": noten bliver, alarmen er væk.
            val id1 = ny("Alarm bliver", false)
            ventTag("alarm_afvis")
            foto("alarm_ringer")
            compose.onNodeWithTag("alarm_afvis").performClick()
            compose.waitUntil(5_000) { !harTag("alarm_afvis") }
            Thread.sleep(500)
            val n1 = runBlocking { dao.observeNotes().first() }.firstOrNull { it.id == id1 }
            check(n1 != null && n1.alarmAt == null) { "Noten skulle blive stående uden alarm: $n1" }
            // 2) Afvis med "slet efter alarm": noten slettes.
            val id2 = ny("Alarm slettes", true)
            ventTag("alarm_afvis")
            compose.onNodeWithTag("alarm_afvis").performClick()
            compose.waitUntil(5_000) { !harTag("alarm_afvis") }
            Thread.sleep(500)
            val n2 = runBlocking { dao.observeNotes().first() }.firstOrNull { it.id == id2 }
            check(n2 == null) { "Noten skulle være slettet efter alarmen" }
            // 3) En overset alarm (mere end 2 min gammel) ringer ikke, men noten bliver.
            val id3 = runBlocking {
                dao.upsertNote(dk.familietavlen.data.StickyNoteEntity(
                    text = "Gammel alarm", colorArgb = 0xFFFFE082, authorProfileId = null,
                    createdAt = System.currentTimeMillis(), alarmAt = System.currentTimeMillis() - 3 * 60_000, sletEfterAlarm = true,
                ))
            }
            compose.mainClock.advanceTimeBy(3_000)
            Thread.sleep(2_000)
            compose.mainClock.advanceTimeBy(3_000)
            check(!harTag("alarm_afvis")) { "En gammel alarm må ikke ringe" }
            val n3 = runBlocking { dao.observeNotes().first() }.firstOrNull { it.id == id3 }
            check(n3 != null && n3.alarmAt == null) { "Gammel alarm skulle stoppes og noten blive: $n3" }
            foto("noter_efter_alarm")
        }

        trin("inaktivitet_i_dialog") {
            // Arbejde i en dialog skal holde tavlen væk fra forsiden.
            fane("NOTER")
            compose.onNodeWithText("Ny note").performClick()
            vent("Ny sticky note")
            Thread.sleep(70_000)
            compose.onAllNodes(hasSetTextAction()).onLast().performTouchInput { click() }
            compose.onAllNodes(hasSetTextAction()).onLast().performTextInput("Test")
            Thread.sleep(70_000)
            compose.mainClock.advanceTimeBy(12_000)
            Thread.sleep(1_000)
            foto("dialog_efter_140_sek")
            check(compose.onAllNodesWithText("Ny sticky note").fetchSemanticsNodes().isNotEmpty()) {
                "Dialogen blev lukket af tilbage-til-forsiden, selvom der blev arbejdet i den"
            }
            compose.onAllNodesWithText("Annuller").onLast().performClick()
        }

        trin("forside_igen") {
            fane("HJEM")
            foto("forside_efter")
        }

        trin("natdaempning") {
            runBlocking { app.container.settings.saetNatTider(0, 24 * 60 - 1) }
            // Natskærmen kommer først, når ingen har rørt tavlen i 2 minutter.
            Thread.sleep(125_000)
            compose.mainClock.advanceTimeBy(12_000)
            Thread.sleep(1_000)
            foto("nat")
            runBlocking { app.container.settings.saetNatTider(22 * 60, 6 * 60) }
        }

        File(mappe, "rapport.txt").writeText(rapport.toString())
    }
}
