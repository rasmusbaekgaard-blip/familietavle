package dk.familietavlen.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/*
 * Hele appens datamodel. Datoer gemmes som ISO-tekst ("2026-11-30"),
 * ugedage som 1 = mandag ... 7 = søndag (java.time.DayOfWeek.value),
 * klokkeslæt som minutter efter midnat, farver som ARGB (Long).
 */

object Rolle {
    const val VOKSEN = "VOKSEN"
    const val SKOLEBARN = "SKOLEBARN"
    const val BOERNEHAVEBARN = "BOERNEHAVEBARN"

    fun navn(rolle: String) = when (rolle) {
        VOKSEN -> "Voksen"
        SKOLEBARN -> "Skolebarn"
        BOERNEHAVEBARN -> "Børnehavebarn"
        else -> rolle
    }
}

@Entity(tableName = "profiles")
data class ProfileEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val role: String,
    val colorArgb: Long,
    val emoji: String,
    val schoolClass: String? = null,
    val sortOrder: Int = 0,
)

// ---------- Skole ----------

@Entity(tableName = "school_lessons", indices = [Index("childId", "weekday")])
data class SchoolLessonEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val childId: Long,
    val weekday: Int,
    val startMinutes: Int,
    val endMinutes: Int,
    val subject: String,
    val colorArgb: Long,
)

/** "Husk"-feltet for en ugedag (fx idrætstøj). */
@Entity(tableName = "school_day_notes", primaryKeys = ["childId", "weekday"])
data class SchoolDayNoteEntity(
    val childId: Long,
    val weekday: Int,
    val text: String,
)

/**
 * Ændring af skoleskemaet for én bestemt dato (fx en udflugt).
 * Timerne gemmes som JSON, så hele dagen kan erstattes uden at røre grundskemaet.
 */
@Entity(tableName = "school_date_overrides", primaryKeys = ["childId", "date"])
data class SchoolDateOverrideEntity(
    val childId: Long,
    val date: String,
    val lessonsJson: String,
    val husk: String?,
    val fri: Boolean,
)

// ---------- Børnehave ----------

@Entity(tableName = "kindergarten_weekly", primaryKeys = ["childId", "weekday"])
data class KindergartenWeeklyEntity(
    val childId: Long,
    val weekday: Int,
    val text: String,
)

/** Enkeltnote til en konkret dato – overskriver den faste ugetekst. */
@Entity(tableName = "kindergarten_date_notes", indices = [Index(value = ["childId", "date"], unique = true)])
data class KindergartenDateNoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val childId: Long,
    val date: String,
    val text: String,
)

// ---------- Pligter ----------

object Gentagelse {
    const val DAGLIG = "DAGLIG"
    const val UGEDAGE = "UGEDAGE"
    const val EN_GANG = "EN_GANG"
}

@Entity(tableName = "chores", indices = [Index("childId")])
data class ChoreEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val childId: Long,
    val title: String,
    val icon: String,
    val recurrence: String,
    /** Bit 0 = mandag ... bit 6 = søndag. Bruges ved UGEDAGE. */
    val weekdaysMask: Int = 0,
    /** Bruges ved EN_GANG. */
    val oneTimeDate: String? = null,
    val stars: Int = 1,
    val active: Boolean = true,
) {
    fun gaelderPaa(dato: java.time.LocalDate): Boolean = when (recurrence) {
        Gentagelse.DAGLIG -> true
        Gentagelse.UGEDAGE -> (weekdaysMask shr (dato.dayOfWeek.value - 1)) and 1 == 1
        Gentagelse.EN_GANG -> oneTimeDate == dato.toString()
        else -> false
    }
}

@Entity(tableName = "chore_completions", indices = [Index(value = ["choreId", "date"], unique = true)])
data class ChoreCompletionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val choreId: Long,
    val childId: Long,
    val date: String,
    val stars: Int,
    val completedAt: Long,
)

/** Stjerner givet, fjernet eller nulstillet af en voksen. */
@Entity(tableName = "star_adjustments", indices = [Index("childId")])
data class StarAdjustmentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val childId: Long,
    val delta: Int,
    val date: String,
    val reason: String,
)

// ---------- Opskrifter og madplan ----------

@Entity(tableName = "recipes")
data class RecipeEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val baseServings: Int = 4,
    val minutes: Int? = null,
    /** Trin adskilt af linjeskift. */
    val steps: String,
    val builtIn: Boolean = false,
)

@Entity(tableName = "recipe_ingredients", indices = [Index("recipeId")])
data class RecipeIngredientEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val recipeId: Long,
    val name: String,
    val amount: Double?,
    val unit: String,
    val category: String,
    val sortOrder: Int = 0,
)

@Entity(tableName = "meal_plan")
data class MealPlanEntity(
    @PrimaryKey val date: String,
    val recipeId: Long? = null,
    val freeText: String? = null,
    val servings: Int = 4,
)

// ---------- Indkøb ----------

@Entity(tableName = "shopping_items")
data class ShoppingItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val amount: Double? = null,
    val unit: String? = null,
    val category: String,
    val addedByProfileId: Long?,
    val addedAt: Long,
    val checked: Boolean = false,
    val source: String? = null,
)

@Entity(tableName = "quick_items")
data class QuickItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val category: String,
    val sortOrder: Int = 0,
)

/** Bruges til forslag mens man skriver. */
@Entity(tableName = "item_history")
data class ItemHistoryEntity(
    @PrimaryKey val name: String,
    val category: String,
    val useCount: Int,
    val lastUsed: Long,
)

// ---------- Noter og huskeliste ----------

@Entity(tableName = "sticky_notes")
data class StickyNoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val text: String,
    val colorArgb: Long,
    val authorProfileId: Long?,
    val showOnHome: Boolean = true,
    val createdAt: Long,
    /** Tidspunkt for alarm i appen (null = ingen alarm). */
    val alarmAt: Long? = null,
    /** Slet noten, når alarmen afvises. */
    @ColumnInfo(defaultValue = "0") val sletEfterAlarm: Boolean = false,
)

@Entity(tableName = "todos")
data class TodoEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val text: String,
    val done: Boolean = false,
    val addedByProfileId: Long?,
    val createdAt: Long,
    val doneAt: Long? = null,
)

// ---------- Kalender (lokal kopi; synkroniseres med Google i fase 4) ----------

object SyncStatus {
    const val OK = "OK"
    const val OPRET = "OPRET"
    const val OPDATER = "OPDATER"
    const val SLET = "SLET"
}

@Entity(tableName = "calendar_events", indices = [Index("startMillis"), Index("localUid")])
data class CalendarEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    /** Fælles id for samme tavle-begivenhed i flere Google-kalendere. */
    val localUid: String,
    val googleCalendarId: String? = null,
    val googleEventId: String? = null,
    val title: String,
    val startMillis: Long,
    val endMillis: Long,
    val allDay: Boolean,
    val colorArgb: Long? = null,
    /** Kommasepareret liste af profil-id'er, begivenheden gælder. */
    val profileIds: String = "",
    val createdOnBoard: Boolean = true,
    val syncStatus: String = SyncStatus.OK,
    val updatedAt: Long,
)
