package dk.familietavlen.google

import org.json.JSONObject
import java.util.Base64

/** Afsendelse af mail via Gmail API (kræver kun gmail.send). */
object GmailApi {

    suspend fun send(token: String, til: List<String>, emne: String, html: String) {
        val b64 = Base64.getMimeEncoder()
        val mime = buildString {
            append("To: ").append(til.joinToString(", ")).append("\r\n")
            append("Subject: =?UTF-8?B?").append(Base64.getEncoder().encodeToString(emne.toByteArray(Charsets.UTF_8))).append("?=\r\n")
            append("MIME-Version: 1.0\r\n")
            append("Content-Type: text/html; charset=UTF-8\r\n")
            append("Content-Transfer-Encoding: base64\r\n\r\n")
            append(b64.encodeToString(html.toByteArray(Charsets.UTF_8)))
        }
        val raw = Base64.getUrlEncoder().withoutPadding().encodeToString(mime.toByteArray(Charsets.UTF_8))
        Http.tekst(
            "POST",
            "https://gmail.googleapis.com/gmail/v1/users/me/messages/send",
            token,
            JSONObject().put("raw", raw).toString().toByteArray(),
        )
    }
}
