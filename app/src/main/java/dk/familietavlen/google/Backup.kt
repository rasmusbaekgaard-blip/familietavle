package dk.familietavlen.google

import android.content.Context
import android.content.Intent
import dk.familietavlen.data.FamilieDatabase
import dk.familietavlen.data.SettingsRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

data class BackupFil(val id: String, val navn: String, val oprettet: Long, val stoerrelse: Long)

/**
 * Backup til Google Drive i appens skjulte mappe (appDataFolder).
 * En backup er en zip med databasen og indstillingerne (ikke PIN og login).
 */
class Backup(
    private val context: Context,
    private val db: FamilieDatabase,
    private val settings: SettingsRepository,
    private val google: GoogleKonto,
) {
    companion object {
        const val DB_NAVN = "familietavlen.db"
        const val BEHOLD = 14
        private const val UPLOAD = "https://www.googleapis.com/upload/drive/v3/files?uploadType=multipart"
        private const val FILER = "https://www.googleapis.com/drive/v3/files"
    }

    /** Laver en backup nu. Returnerer null ved succes, ellers en fejltekst. */
    suspend fun lav(): String? {
        val fejl = try {
            val token = google.token()
            val zip = pak()
            val navn = "familietavlen-" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd_HHmm")) + ".zip"
            upload(token, navn, zip)
            ryd(token)
            null
        } catch (e: IkkeLoggetIndException) {
            e.message
        } catch (e: Exception) {
            "Backup fejlede: ${e.message?.take(120)}"
        }
        settings.saetBackupStatus(if (fejl == null) System.currentTimeMillis() else null, fejl)
        return fejl
    }

    suspend fun liste(): List<BackupFil> {
        val token = google.token()
        val url = "$FILER?spaces=appDataFolder&pageSize=100&orderBy=createdTime%20desc&fields=files(id,name,createdTime,size)"
        val json = JSONObject(Http.tekst("GET", url, token))
        val arr = json.optJSONArray("files") ?: return emptyList()
        return (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            BackupFil(
                id = o.getString("id"),
                navn = o.optString("name"),
                oprettet = runCatching { Instant.parse(o.getString("createdTime")).toEpochMilli() }.getOrDefault(0L),
                stoerrelse = o.optString("size", "0").toLongOrNull() ?: 0L,
            )
        }
    }

    /** Henter en backup, lægger den ind og genstarter appen. */
    suspend fun gendan(fil: BackupFil) {
        val token = google.token()
        val data = Http.bytes("GET", "$FILER/${Http.enc(fil.id)}?alt=media", token)
        var dbBytes: ByteArray? = null
        var indst: JSONObject? = null
        withContext(Dispatchers.IO) {
            ZipInputStream(ByteArrayInputStream(data)).use { zin ->
                var e: ZipEntry? = zin.nextEntry
                while (e != null) {
                    when (e.name) {
                        DB_NAVN -> dbBytes = zin.readBytes()
                        "indstillinger.json" -> indst = JSONObject(String(zin.readBytes(), Charsets.UTF_8))
                    }
                    e = zin.nextEntry
                }
            }
        }
        val nyDb = dbBytes ?: throw IllegalStateException("Backup-filen indeholder ingen database")
        indst?.let { settings.importer(it) }
        withContext(Dispatchers.IO) {
            db.close()
            val sti = context.getDatabasePath(DB_NAVN)
            File(sti.path + "-wal").delete()
            File(sti.path + "-shm").delete()
            sti.writeBytes(nyDb)
        }
        genstart()
    }

    private fun genstart() {
        val intent = context.packageManager.getLaunchIntentForPackage(context.packageName)
        if (intent != null) {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
            context.startActivity(intent)
        }
        Runtime.getRuntime().exit(0)
    }

    private suspend fun pak(): ByteArray = withContext(Dispatchers.IO) {
        // Skriv alt fra WAL-loggen ind i databasefilen, før den kopieres.
        db.openHelper.writableDatabase.query("PRAGMA wal_checkpoint(FULL)").use { it.moveToFirst() }
        val dbFil = context.getDatabasePath(DB_NAVN)
        val indst = settings.eksporter().toString()
        val ud = ByteArrayOutputStream()
        ZipOutputStream(ud).use { z ->
            z.putNextEntry(ZipEntry(DB_NAVN))
            z.write(dbFil.readBytes())
            z.closeEntry()
            z.putNextEntry(ZipEntry("indstillinger.json"))
            z.write(indst.toByteArray(Charsets.UTF_8))
            z.closeEntry()
        }
        ud.toByteArray()
    }

    private suspend fun upload(token: String, navn: String, indhold: ByteArray) {
        val graense = "familietavlen" + System.nanoTime()
        val meta = JSONObject().put("name", navn).put("parents", org.json.JSONArray().put("appDataFolder")).toString()
        val ud = ByteArrayOutputStream()
        fun skriv(s: String) = ud.write(s.toByteArray(Charsets.UTF_8))
        skriv("--$graense\r\nContent-Type: application/json; charset=UTF-8\r\n\r\n$meta\r\n")
        skriv("--$graense\r\nContent-Type: application/zip\r\n\r\n")
        ud.write(indhold)
        skriv("\r\n--$graense--\r\n")
        Http.tekst("POST", UPLOAD, token, ud.toByteArray(), "multipart/related; boundary=$graense")
    }

    /** Behold kun de nyeste backups. */
    private suspend fun ryd(token: String) {
        val alle = liste()
        alle.drop(BEHOLD).forEach { f ->
            Http.tekst("DELETE", "$FILER/${Http.enc(f.id)}", token, tilladte = setOf(404))
        }
    }

    fun formatTid(ms: Long): String =
        Instant.ofEpochMilli(ms).atZone(ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("d/M yyyy 'kl.' HH:mm"))
}
