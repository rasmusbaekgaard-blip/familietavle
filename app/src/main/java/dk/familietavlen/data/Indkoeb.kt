package dk.familietavlen.data

import androidx.room.withTransaction
import java.time.LocalDate
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToLong

/** Hjælpefunktioner til indkøbslisten: kategorier, sammenlægning, tale og formatering. */
object Indkoeb {

    val KATEGORIER = listOf(
        "Frugt og grønt", "Brød", "Mejeri", "Kød og fisk", "Kolonial", "Frost",
        "Drikkevarer", "Husholdning", "Baby og børn", "Andet", Opskrifter.BASIS,
    )

    private val noegleord: List<Pair<String, List<String>>> = listOf(
        "Frugt og grønt" to listOf(
            "æble", "banan", "pære", "appelsin", "citron", "lime", "vindrue", "jordbær", "blåbær", "melon", "kiwi",
            "agurk", "tomat", "salat", "løg", "hvidløg", "gulerod", "gulerødder", "kartof", "porre", "broccoli",
            "blomkål", "kål", "peberfrugt", "squash", "aubergine", "champignon", "svamp", "spinat", "persille",
            "dild", "purløg", "basilikum", "ingefær", "avocado", "majs", "ærter", "selleri", "pastinak", "rødbede",
        ),
        "Brød" to listOf("brød", "bolle", "rugbrød", "toast", "tortilla", "pita", "naan", "baguette", "knækbrød", "tartelet"),
        "Mejeri" to listOf(
            "mælk", "smør", "ost", "yoghurt", "skyr", "fløde", "creme fraiche", "æg", "parmesan", "mozzarella",
            "cheddar", "kærnemælk", "gær", "margarine",
        ),
        "Kød og fisk" to listOf(
            "kød", "hakket", "kylling", "flæsk", "bacon", "pølse", "medister", "skinke", "pålæg", "laks", "fisk",
            "torsk", "rødspætte", "rejer", "tun", "mørbrad", "bøf", "kalkun", "leverpostej", "spegepølse",
        ),
        "Frost" to listOf("frost", "is ", "isvafler", "pommes", "ovnkartofler", "frosne"),
        "Drikkevarer" to listOf("juice", "saft", "sodavand", "vand", "øl", "vin", "kaffe", "te ", "cola", "kakao"),
        "Husholdning" to listOf(
            "toiletpapir", "køkkenrulle", "opvask", "vaskemiddel", "skyllemiddel", "sæbe", "shampoo",
            "tandpasta", "affaldsposer", "folie", "bagepapir", "batteri", "pære ", "rengøring", "svamp ",
        ),
        "Baby og børn" to listOf("ble", "bleer", "vådserviet", "grød", "modermælk", "sutteflaske"),
        "Kolonial" to listOf(
            "pasta", "spaghetti", "ris", "mel", "sukker", "havregryn", "müsli", "cornflakes", "olie", "eddike",
            "ketchup", "sennep", "mayonnaise", "remoulade", "dåse", "tomatpuré", "bouillon", "krydderi", "karry",
            "paprika", "nudler", "bønner", "kokosmælk", "honning", "marmelade", "nutella", "chips", "slik", "kiks",
        ),
    )

    /** Gætter kategorien ud fra navnet (bruges når varen ikke er set før). */
    fun gaetKategori(navn: String): String {
        val n = " ${navn.lowercase(Locale.ROOT)} "
        for ((kategori, ord) in noegleord) {
            if (ord.any { n.contains(it) }) return kategori
        }
        return "Andet"
    }

    suspend fun kategoriFor(db: FamilieDatabase, navn: String): String =
        db.shoppingDao().history(navn)?.category ?: gaetKategori(navn)

    /**
     * Tilføjer en vare. Findes samme vare (navn og enhed) allerede uafkrydset,
     * lægges mængderne sammen i stedet for at oprette en ny linje.
     */
    suspend fun tilfoej(
        db: FamilieDatabase,
        navn: String,
        maengde: Double?,
        enhed: String?,
        profilId: Long?,
        kilde: String? = null,
        kategori: String? = null,
    ) {
        val rent = navn.trim().replaceFirstChar { it.uppercase() }
        if (rent.isEmpty()) return
        val dao = db.shoppingDao()
        val kat = kategori ?: kategoriFor(db, rent)
        val enh = enhed?.trim()?.takeIf { it.isNotEmpty() }
        val nu = System.currentTimeMillis()
        db.withTransaction {
            val eksisterende = dao.findOpenByName(rent).firstOrNull { (it.unit ?: "") == (enh ?: "") }
            if (eksisterende != null) {
                val sum = when {
                    eksisterende.amount != null && maengde != null -> eksisterende.amount + maengde
                    else -> eksisterende.amount ?: maengde
                }
                dao.upsert(eksisterende.copy(amount = sum))
            } else {
                dao.upsert(
                    ShoppingItemEntity(
                        name = rent, amount = maengde, unit = enh, category = kat,
                        addedByProfileId = profilId, addedAt = nu, source = kilde,
                    )
                )
            }
            val h = dao.history(rent)
            dao.upsertHistory(
                ItemHistoryEntity(name = h?.name ?: rent, category = kat, useCount = (h?.useCount ?: 0) + 1, lastUsed = nu)
            )
        }
    }

    /** Overfører alle ingredienser fra madplanen i perioden til indkøbslisten. Returnerer antal varer. */
    suspend fun overfoerMadplan(db: FamilieDatabase, fra: LocalDate, til: LocalDate, profilId: Long?, medBasis: Boolean): Int {
        data class Noegle(val navn: String, val enhed: String)

        val plan = db.mealPlanDao().getBetween(fra.toString(), til.toString())
        val sum = LinkedHashMap<Noegle, Pair<Double?, String>>()
        for (dag in plan) {
            val id = dag.recipeId ?: continue
            val opskrift = db.recipeDao().get(id) ?: continue
            val faktor = dag.servings.toDouble() / opskrift.baseServings.coerceAtLeast(1)
            for (ing in db.recipeDao().ingredients(id)) {
                if (!medBasis && ing.category == Opskrifter.BASIS) continue
                val k = Noegle(ing.name.lowercase(Locale.ROOT), ing.unit)
                val tidligere = sum[k]
                val ny = ing.amount?.times(faktor)
                val samlet = when {
                    tidligere == null -> ny
                    tidligere.first != null && ny != null -> tidligere.first!! + ny
                    else -> tidligere.first ?: ny
                }
                sum[k] = samlet to ing.category
            }
        }
        // Behold opskriftens stavemåde (første forekomst)
        var antal = 0
        for ((k, v) in sum) {
            tilfoej(db, k.navn, v.first?.let { rundOp(it, k.enhed) }, k.enhed, profilId, "Madplan", v.second)
            antal++
        }
        return antal
    }

    /** Runder af til et pænt tal: hele stk/fed op, ellers til nærmeste halve/tiendedel. */
    fun rundOp(v: Double, enhed: String): Double = when (enhed) {
        "stk", "fed", "dåse", "glas", "pose", "pakke", "bundt", "skiver" -> kotlin.math.ceil(v - 0.01)
        "g" -> if (v >= 100) (v / 25).roundToLong() * 25.0 else v.roundToLong().toDouble()
        else -> (v * 10).roundToLong() / 10.0
    }

    fun formatMaengde(v: Double?): String {
        if (v == null) return ""
        if (abs(v - v.roundToLong()) < 0.001) return v.roundToLong().toString()
        val tekst = String.format(Locale.ROOT, "%.2f", v).trimEnd('0').trimEnd('.')
        return when (tekst) {
            "0.5" -> "½"
            "0.25" -> "¼"
            "0.75" -> "¾"
            else -> tekst.replace('.', ',')
        }
    }

    fun visVare(i: ShoppingItemEntity): String {
        val m = formatMaengde(i.amount)
        return listOf(m, i.unit.orEmpty(), i.name).filter { it.isNotBlank() }.joinToString(" ")
    }

    // ---------- Stemmeinput ----------

    data class TaleVare(val navn: String, val maengde: Double?, val enhed: String?)

    private val tal = mapOf(
        "en" to 1.0, "et" to 1.0, "én" to 1.0, "ét" to 1.0, "to" to 2.0, "tre" to 3.0, "fire" to 4.0,
        "fem" to 5.0, "seks" to 6.0, "syv" to 7.0, "otte" to 8.0, "ni" to 9.0, "ti" to 10.0,
        "elleve" to 11.0, "tolv" to 12.0, "femten" to 15.0, "tyve" to 20.0, "halv" to 0.5, "halvt" to 0.5,
        "halvanden" to 1.5, "et halvt" to 0.5, "en halv" to 0.5,
    )

    private val enheder = mapOf(
        "liter" to "l", "l" to "l", "deciliter" to "dl", "dl" to "dl",
        "kilo" to "kg", "kg" to "kg", "kilogram" to "kg", "gram" to "g", "g" to "g",
        "stk" to "stk", "stykker" to "stk", "styk" to "stk",
        "pakke" to "pakke", "pakker" to "pakke", "pk" to "pakke",
        "dåse" to "dåse", "dåser" to "dåse", "flaske" to "flaske", "flasker" to "flaske",
        "pose" to "pose", "poser" to "pose", "bakke" to "bakke", "bakker" to "bakke",
        "glas" to "glas", "rulle" to "rulle", "ruller" to "rulle", "bundt" to "bundt", "bundter" to "bundt",
    )

    /** "to liter mælk, æg og et rugbrød" → [2 l mælk, æg, 1 rugbrød] */
    fun fortolkTale(tekst: String): List<TaleVare> {
        val dele = tekst.lowercase(Locale.ROOT)
            .replace(" og ", ",")
            .replace(" samt ", ",")
            .split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
        return dele.mapNotNull { del ->
            val ord = del.split(Regex("\\s+")).toMutableList()
            var maengde: Double? = null
            var enhed: String? = null
            // Tal (som ciffer eller ord), evt. "en halv"
            if (ord.size >= 2 && tal.containsKey("${ord[0]} ${ord[1]}")) {
                maengde = tal["${ord[0]} ${ord[1]}"]; ord.removeAt(0); ord.removeAt(0)
            } else if (ord.isNotEmpty()) {
                val f = ord[0].replace(',', '.').toDoubleOrNull() ?: tal[ord[0]]
                if (f != null && ord.size > 1) {
                    maengde = f; ord.removeAt(0)
                }
            }
            if (ord.size > 1 && enheder.containsKey(ord[0])) {
                enhed = enheder[ord[0]]; ord.removeAt(0)
            }
            val navn = ord.joinToString(" ").trim()
            if (navn.isEmpty()) null else TaleVare(navn, maengde, enhed)
        }
    }

    // ---------- Mail ----------

    fun mailHtml(varer: List<ShoppingItemEntity>, profiler: List<ProfileEntity>, afsender: String?): String {
        val sb = StringBuilder()
        sb.append("<div style=\"font-family:Arial,sans-serif;font-size:16px\">")
        sb.append("<h2 style=\"margin:0 0 8px\">Indkøbsliste</h2>")
        if (afsender != null) sb.append("<p style=\"color:#666;margin:0 0 16px\">Sendt fra Familietavlen af $afsender</p>")
        val grupper = varer.groupBy { it.category }
        for (kat in KATEGORIER + grupper.keys.filter { it !in KATEGORIER }) {
            val liste = grupper[kat] ?: continue
            sb.append("<h3 style=\"margin:16px 0 4px;color:#b8860b\">").append(escape(kat)).append("</h3><ul style=\"margin:0\">")
            for (v in liste) {
                val hvem = profiler.firstOrNull { it.id == v.addedByProfileId }
                sb.append("<li>").append(escape(visVare(v)))
                if (hvem != null) sb.append(" <span style=\"color:#999\">(").append(escape(hvem.name)).append(")</span>")
                sb.append("</li>")
            }
            sb.append("</ul>")
        }
        sb.append("</div>")
        return sb.toString()
    }

    private fun escape(s: String) = s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
}
