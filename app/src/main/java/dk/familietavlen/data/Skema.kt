package dk.familietavlen.data

import org.json.JSONArray
import org.json.JSONObject

/** Hjælp til grundskema + ændringer for en bestemt dato. */
object Skema {

    fun tilJson(timer: List<SchoolLessonEntity>): String {
        val a = JSONArray()
        timer.sortedBy { it.startMinutes }.forEach { t ->
            a.put(JSONObject().put("s", t.startMinutes).put("e", t.endMinutes).put("f", t.subject).put("c", t.colorArgb))
        }
        return a.toString()
    }

    fun fraJson(json: String, childId: Long, weekday: Int): List<SchoolLessonEntity> = try {
        val a = JSONArray(json)
        (0 until a.length()).map { i ->
            val o = a.getJSONObject(i)
            SchoolLessonEntity(
                id = -(i + 1).toLong(),
                childId = childId,
                weekday = weekday,
                startMinutes = o.getInt("s"),
                endMinutes = o.getInt("e"),
                subject = o.getString("f"),
                colorArgb = o.getLong("c"),
            )
        }.sortedBy { it.startMinutes }
    } catch (e: Exception) {
        emptyList()
    }

    /** Dagens timer: ændring for datoen, hvis den findes, ellers grundskemaet. */
    fun timerForDag(
        childId: Long,
        weekday: Int,
        grund: List<SchoolLessonEntity>,
        aendring: SchoolDateOverrideEntity?,
    ): List<SchoolLessonEntity> = when {
        aendring == null -> grund.filter { it.childId == childId && it.weekday == weekday }.sortedBy { it.startMinutes }
        aendring.fri -> emptyList()
        else -> fraJson(aendring.lessonsJson, childId, weekday)
    }

    fun huskForDag(childId: Long, weekday: Int, grund: List<SchoolDayNoteEntity>, aendring: SchoolDateOverrideEntity?): String? =
        if (aendring != null) aendring.husk?.takeIf { it.isNotBlank() }
        else grund.firstOrNull { it.childId == childId && it.weekday == weekday }?.text?.takeIf { it.isNotBlank() }
}
