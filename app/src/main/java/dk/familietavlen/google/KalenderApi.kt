package dk.familietavlen.google

import org.json.JSONObject
import java.time.Instant
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

data class GoogleKalender(val id: String, val navn: String, val farve: Long, val kanSkrive: Boolean, val primaer: Boolean)

data class GoogleBegivenhed(
    val id: String,
    val titel: String,
    val startMs: Long,
    val slutMs: Long,
    val heleDagen: Boolean,
    val tavleUid: String?,
    val icalUid: String?,
    val profiler: String,
)

/** Google Calendar API v3. */
object KalenderApi {
    private const val BASIS = "https://www.googleapis.com/calendar/v3"
    private val zone: ZoneId get() = ZoneId.systemDefault()

    suspend fun kalendere(token: String): List<GoogleKalender> {
        val ud = mutableListOf<GoogleKalender>()
        var side: String? = null
        do {
            val url = "$BASIS/users/me/calendarList?minAccessRole=reader&maxResults=250" + (side?.let { "&pageToken=${Http.enc(it)}" } ?: "")
            val json = JSONObject(Http.tekst("GET", url, token))
            val items = json.optJSONArray("items")
            if (items != null) for (i in 0 until items.length()) {
                val o = items.getJSONObject(i)
                val rolle = o.optString("accessRole")
                ud += GoogleKalender(
                    id = o.getString("id"),
                    navn = o.optString("summaryOverride").ifBlank { o.optString("summary", o.getString("id")) },
                    farve = hexTilArgb(o.optString("backgroundColor", "#8AB6F0")),
                    kanSkrive = rolle == "owner" || rolle == "writer",
                    primaer = o.optBoolean("primary", false),
                )
            }
            side = json.optString("nextPageToken").ifBlank { null }
        } while (side != null)
        return ud.sortedWith(compareByDescending<GoogleKalender> { it.primaer }.thenBy { it.navn.lowercase() })
    }

    /** E-mailadressen på den konto, der er logget ind (= id på den primære kalender). */
    suspend fun kontoEmail(token: String): String {
        val json = JSONObject(Http.tekst("GET", "$BASIS/users/me/calendarList/primary", token))
        return json.getString("id")
    }

    suspend fun begivenheder(token: String, kalenderId: String, fraMs: Long, tilMs: Long): List<GoogleBegivenhed> {
        val ud = mutableListOf<GoogleBegivenhed>()
        var side: String? = null
        val fra = Http.enc(DateTimeFormatter.ISO_OFFSET_DATE_TIME.format(Instant.ofEpochMilli(fraMs).atZone(zone)))
        val til = Http.enc(DateTimeFormatter.ISO_OFFSET_DATE_TIME.format(Instant.ofEpochMilli(tilMs).atZone(zone)))
        do {
            val url = "$BASIS/calendars/${Http.enc(kalenderId)}/events?singleEvents=true&maxResults=2500&timeMin=$fra&timeMax=$til" +
                (side?.let { "&pageToken=${Http.enc(it)}" } ?: "")
            val json = JSONObject(Http.tekst("GET", url, token))
            val items = json.optJSONArray("items")
            if (items != null) for (i in 0 until items.length()) {
                val o = items.getJSONObject(i)
                if (o.optString("status") == "cancelled") continue
                val start = o.optJSONObject("start") ?: continue
                val slut = o.optJSONObject("end") ?: continue
                val heleDagen = start.has("date") && !start.has("dateTime")
                val startMs = tidTilMs(start, heleDagen) ?: continue
                val slutMs = tidTilMs(slut, heleDagen) ?: (startMs + 3_600_000)
                val privat = o.optJSONObject("extendedProperties")?.optJSONObject("private")
                ud += GoogleBegivenhed(
                    id = o.getString("id"),
                    titel = o.optString("summary").ifBlank { "(uden titel)" },
                    startMs = startMs,
                    slutMs = slutMs,
                    heleDagen = heleDagen,
                    tavleUid = privat?.optString("familietavlenUid")?.ifBlank { null },
                    icalUid = o.optString("iCalUID").ifBlank { null },
                    profiler = privat?.optString("familietavlenProfiler").orEmpty(),
                )
            }
            side = json.optString("nextPageToken").ifBlank { null }
        } while (side != null)
        return ud
    }

    suspend fun opret(token: String, kalenderId: String, titel: String, startMs: Long, slutMs: Long, heleDagen: Boolean, uid: String, profiler: String): String {
        val body = begivenhedJson(titel, startMs, slutMs, heleDagen, uid, profiler)
        val svar = JSONObject(Http.tekst("POST", "$BASIS/calendars/${Http.enc(kalenderId)}/events", token, body.toString().toByteArray()))
        return svar.getString("id")
    }

    suspend fun opdater(token: String, kalenderId: String, eventId: String, titel: String, startMs: Long, slutMs: Long, heleDagen: Boolean, uid: String, profiler: String) {
        val body = begivenhedJson(titel, startMs, slutMs, heleDagen, uid, profiler)
        Http.tekst("PATCH", "$BASIS/calendars/${Http.enc(kalenderId)}/events/${Http.enc(eventId)}", token, body.toString().toByteArray())
    }

    suspend fun slet(token: String, kalenderId: String, eventId: String) {
        Http.tekst("DELETE", "$BASIS/calendars/${Http.enc(kalenderId)}/events/${Http.enc(eventId)}", token, tilladte = setOf(404, 410))
    }

    private fun begivenhedJson(titel: String, startMs: Long, slutMs: Long, heleDagen: Boolean, uid: String, profiler: String): JSONObject {
        val tz = zone.id
        fun tid(ms: Long): JSONObject = if (heleDagen) {
            JSONObject().put("date", Instant.ofEpochMilli(ms).atZone(zone).toLocalDate().toString())
        } else {
            JSONObject()
                .put("dateTime", DateTimeFormatter.ISO_OFFSET_DATE_TIME.format(Instant.ofEpochMilli(ms).atZone(zone)))
                .put("timeZone", tz)
        }
        val o = JSONObject()
            .put("summary", titel)
            .put("start", tid(startMs))
            .put("end", tid(slutMs))
        // Kun tavlens egne begivenheder får tavle-id, så de kan genkendes på tværs af kalendere.
        if (!uid.startsWith("ical:") && !uid.startsWith("g:")) {
            o.put("extendedProperties", JSONObject().put("private", JSONObject().put("familietavlenUid", uid).put("familietavlenProfiler", profiler)))
        }
        return o
    }

    private fun tidTilMs(o: JSONObject, heleDagen: Boolean): Long? = try {
        if (heleDagen) {
            LocalDate.parse(o.getString("date")).atStartOfDay(zone).toInstant().toEpochMilli()
        } else {
            OffsetDateTime.parse(o.getString("dateTime")).toInstant().toEpochMilli()
        }
    } catch (e: Exception) {
        null
    }

    fun hexTilArgb(hex: String): Long = try {
        0xFF000000 or hex.removePrefix("#").toLong(16)
    } catch (e: Exception) {
        0xFF8AB6F0
    }
}
