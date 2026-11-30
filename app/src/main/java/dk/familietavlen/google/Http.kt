package dk.familietavlen.google

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

class HttpFejl(val kode: Int, val tekst: String) : IOException("HTTP $kode: ${tekst.take(300)}")

/** Minimal HTTP-klient til Google's REST-API'er (ingen ekstra biblioteker). */
object Http {

    fun enc(s: String): String = URLEncoder.encode(s, "UTF-8").replace("+", "%20")

    suspend fun tekst(
        metode: String,
        url: String,
        token: String,
        body: ByteArray? = null,
        contentType: String = "application/json; charset=UTF-8",
        tilladte: Set<Int> = emptySet(),
    ): String = String(bytes(metode, url, token, body, contentType, tilladte), Charsets.UTF_8)

    suspend fun bytes(
        metode: String,
        url: String,
        token: String,
        body: ByteArray? = null,
        contentType: String = "application/json; charset=UTF-8",
        tilladte: Set<Int> = emptySet(),
    ): ByteArray = withContext(Dispatchers.IO) {
        val c = URL(url).openConnection() as HttpURLConnection
        try {
            // HttpURLConnection kan ikke PATCH – Google forstår X-HTTP-Method-Override.
            if (metode == "PATCH") {
                c.requestMethod = "POST"
                c.setRequestProperty("X-HTTP-Method-Override", "PATCH")
            } else {
                c.requestMethod = metode
            }
            c.connectTimeout = 20_000
            c.readTimeout = 60_000
            c.setRequestProperty("Authorization", "Bearer $token")
            c.setRequestProperty("Accept", "application/json")
            if (body != null) {
                c.doOutput = true
                c.setRequestProperty("Content-Type", contentType)
                c.setFixedLengthStreamingMode(body.size)
                c.outputStream.use { it.write(body) }
            }
            val kode = c.responseCode
            if (kode in 200..299) {
                c.inputStream.use { it.readBytes() }
            } else if (kode in tilladte) {
                ByteArray(0)
            } else {
                val fejl = c.errorStream?.use { String(it.readBytes(), Charsets.UTF_8) }.orEmpty()
                throw HttpFejl(kode, fejl)
            }
        } finally {
            c.disconnect()
        }
    }
}
