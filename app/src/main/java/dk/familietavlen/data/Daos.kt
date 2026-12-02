package dk.familietavlen.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface ProfileDao {
    @Query("SELECT * FROM profiles ORDER BY sortOrder, id")
    fun observeAll(): Flow<List<ProfileEntity>>

    @Query("SELECT * FROM profiles ORDER BY sortOrder, id")
    suspend fun getAll(): List<ProfileEntity>

    @Query("SELECT COUNT(*) FROM profiles")
    suspend fun count(): Int

    @Upsert
    suspend fun upsert(profile: ProfileEntity): Long

    @Delete
    suspend fun delete(profile: ProfileEntity)
}

@Dao
interface SchoolDao {
    @Query("SELECT * FROM school_lessons WHERE weekday = :weekday ORDER BY childId, startMinutes")
    fun observeLessonsForWeekday(weekday: Int): Flow<List<SchoolLessonEntity>>

    @Query("SELECT * FROM school_lessons WHERE childId = :childId ORDER BY weekday, startMinutes")
    fun observeLessonsForChild(childId: Long): Flow<List<SchoolLessonEntity>>

    @Query("SELECT * FROM school_day_notes WHERE weekday = :weekday")
    fun observeDayNotes(weekday: Int): Flow<List<SchoolDayNoteEntity>>

    @Query("SELECT * FROM school_day_notes WHERE childId = :childId")
    fun observeDayNotesForChild(childId: Long): Flow<List<SchoolDayNoteEntity>>

    @Upsert
    suspend fun upsertLesson(lesson: SchoolLessonEntity): Long

    @Delete
    suspend fun deleteLesson(lesson: SchoolLessonEntity)

    @Upsert
    suspend fun upsertDayNote(note: SchoolDayNoteEntity)

    @Query("DELETE FROM school_lessons WHERE childId = :childId")
    suspend fun deleteAllForChild(childId: Long)

    @Query("DELETE FROM school_lessons WHERE childId = :childId AND weekday = :weekday")
    suspend fun deleteDay(childId: Long, weekday: Int)

    @Query("SELECT * FROM school_lessons WHERE childId = :childId AND weekday = :weekday ORDER BY startMinutes")
    suspend fun getDay(childId: Long, weekday: Int): List<SchoolLessonEntity>

    @Query("SELECT * FROM school_date_overrides WHERE date = :date")
    fun observeOverridesForDate(date: String): Flow<List<SchoolDateOverrideEntity>>

    @Query("SELECT * FROM school_date_overrides WHERE childId = :childId AND date >= :fromDate AND date <= :toDate")
    fun observeOverridesBetween(childId: Long, fromDate: String, toDate: String): Flow<List<SchoolDateOverrideEntity>>

    @Upsert
    suspend fun upsertOverride(o: SchoolDateOverrideEntity)

    @Query("DELETE FROM school_date_overrides WHERE childId = :childId AND date = :date")
    suspend fun deleteOverride(childId: Long, date: String)
}

@Dao
interface KindergartenDao {
    @Query("SELECT * FROM kindergarten_weekly WHERE weekday = :weekday")
    fun observeWeekly(weekday: Int): Flow<List<KindergartenWeeklyEntity>>

    @Query("SELECT * FROM kindergarten_weekly WHERE childId = :childId")
    fun observeWeeklyForChild(childId: Long): Flow<List<KindergartenWeeklyEntity>>

    @Query("SELECT * FROM kindergarten_date_notes WHERE date = :date")
    fun observeDateNotes(date: String): Flow<List<KindergartenDateNoteEntity>>

    @Query("SELECT * FROM kindergarten_date_notes WHERE childId = :childId AND date >= :fromDate AND date <= :toDate")
    fun observeDateNotesBetween(childId: Long, fromDate: String, toDate: String): Flow<List<KindergartenDateNoteEntity>>

    @Query("DELETE FROM kindergarten_date_notes WHERE childId = :childId AND date = :date")
    suspend fun deleteDateNoteFor(childId: Long, date: String)

    @Query("SELECT * FROM kindergarten_date_notes WHERE childId = :childId AND date >= :fromDate ORDER BY date")
    fun observeDateNotesForChild(childId: Long, fromDate: String): Flow<List<KindergartenDateNoteEntity>>

    @Upsert
    suspend fun upsertWeekly(entry: KindergartenWeeklyEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDateNote(note: KindergartenDateNoteEntity): Long

    @Delete
    suspend fun deleteDateNote(note: KindergartenDateNoteEntity)
}

@Dao
interface ChoreDao {
    @Query("SELECT * FROM chores WHERE active = 1 ORDER BY childId, id")
    fun observeActive(): Flow<List<ChoreEntity>>

    @Query("SELECT * FROM chore_completions WHERE date = :date")
    fun observeCompletions(date: String): Flow<List<ChoreCompletionEntity>>

    @Query("SELECT * FROM chore_completions WHERE date >= :fromDate AND date <= :toDate")
    fun observeCompletionsBetween(fromDate: String, toDate: String): Flow<List<ChoreCompletionEntity>>

    @Query("SELECT * FROM star_adjustments WHERE date >= :fromDate AND date <= :toDate")
    fun observeAdjustmentsBetween(fromDate: String, toDate: String): Flow<List<StarAdjustmentEntity>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertCompletion(completion: ChoreCompletionEntity): Long

    @Query("DELETE FROM chore_completions WHERE choreId = :choreId AND date = :date")
    suspend fun deleteCompletion(choreId: Long, date: String)

    @Query("DELETE FROM chore_completions WHERE choreId = :choreId")
    suspend fun deleteCompletionsForChore(choreId: Long)

    @Upsert
    suspend fun upsertChore(chore: ChoreEntity): Long

    @Delete
    suspend fun deleteChore(chore: ChoreEntity)

    @Insert
    suspend fun insertAdjustment(adjustment: StarAdjustmentEntity)
}

@Dao
interface RecipeDao {
    @Query("SELECT * FROM recipes ORDER BY name COLLATE NOCASE")
    fun observeAll(): Flow<List<RecipeEntity>>

    @Query("SELECT * FROM recipes WHERE id = :id")
    suspend fun get(id: Long): RecipeEntity?

    @Query("SELECT * FROM recipe_ingredients WHERE recipeId = :recipeId ORDER BY sortOrder")
    suspend fun ingredients(recipeId: Long): List<RecipeIngredientEntity>

    @Query("SELECT * FROM recipe_ingredients WHERE recipeId = :recipeId ORDER BY sortOrder")
    fun observeIngredients(recipeId: Long): Flow<List<RecipeIngredientEntity>>

    @Insert
    suspend fun insert(recipe: RecipeEntity): Long

    @Upsert
    suspend fun upsert(recipe: RecipeEntity): Long

    @Insert
    suspend fun insertIngredients(items: List<RecipeIngredientEntity>)

    @Query("DELETE FROM recipe_ingredients WHERE recipeId = :recipeId")
    suspend fun deleteIngredients(recipeId: Long)

    @Query("DELETE FROM recipes WHERE id = :recipeId")
    suspend fun deleteRecipe(recipeId: Long)

    @Query("SELECT COUNT(*) FROM recipes WHERE builtIn = 1")
    suspend fun builtInCount(): Int

    @Query("SELECT name FROM recipes")
    suspend fun allNames(): List<String>
}

/** Madplan-række sammen med opskriftens navn (hvis der er valgt en). */
data class MealWithName(
    val date: String,
    val recipeId: Long?,
    val freeText: String?,
    val servings: Int,
    val recipeName: String?,
)

@Dao
interface MealPlanDao {
    @Query(
        """SELECT m.date, m.recipeId, m.freeText, m.servings, r.name AS recipeName
           FROM meal_plan m LEFT JOIN recipes r ON r.id = m.recipeId
           WHERE m.date = :date"""
    )
    fun observeForDate(date: String): Flow<MealWithName?>

    @Query(
        """SELECT m.date, m.recipeId, m.freeText, m.servings, r.name AS recipeName
           FROM meal_plan m LEFT JOIN recipes r ON r.id = m.recipeId
           WHERE m.date >= :fromDate AND m.date <= :toDate ORDER BY m.date"""
    )
    fun observeBetween(fromDate: String, toDate: String): Flow<List<MealWithName>>

    @Query("SELECT * FROM meal_plan WHERE date >= :fromDate AND date <= :toDate ORDER BY date")
    suspend fun getBetween(fromDate: String, toDate: String): List<MealPlanEntity>

    @Upsert
    suspend fun upsert(entry: MealPlanEntity)

    @Query("DELETE FROM meal_plan WHERE date = :date")
    suspend fun delete(date: String)
}

@Dao
interface ShoppingDao {
    @Query("SELECT * FROM shopping_items ORDER BY checked, category, name COLLATE NOCASE")
    fun observeAll(): Flow<List<ShoppingItemEntity>>

    @Query("SELECT * FROM shopping_items WHERE checked = 0 ORDER BY category, name COLLATE NOCASE")
    suspend fun getOpen(): List<ShoppingItemEntity>

    @Query("SELECT * FROM shopping_items WHERE checked = 0 AND name = :name COLLATE NOCASE")
    suspend fun findOpenByName(name: String): List<ShoppingItemEntity>

    @Upsert
    suspend fun upsert(item: ShoppingItemEntity): Long

    @Delete
    suspend fun delete(item: ShoppingItemEntity)

    @Query("DELETE FROM shopping_items WHERE checked = 1")
    suspend fun deleteChecked()

    @Query("DELETE FROM shopping_items")
    suspend fun deleteAll()

    @Query("SELECT * FROM quick_items ORDER BY sortOrder, name")
    fun observeQuickItems(): Flow<List<QuickItemEntity>>

    @Insert
    suspend fun insertQuickItems(items: List<QuickItemEntity>)

    @Insert
    suspend fun insertQuickItem(item: QuickItemEntity): Long

    @Delete
    suspend fun deleteQuickItem(item: QuickItemEntity)

    @Query("SELECT COUNT(*) FROM quick_items")
    suspend fun quickItemCount(): Int

    @Query("SELECT * FROM item_history WHERE name LIKE :prefix || '%' ORDER BY useCount DESC, lastUsed DESC LIMIT 8")
    suspend fun suggestions(prefix: String): List<ItemHistoryEntity>

    @Query("SELECT * FROM item_history WHERE name = :name COLLATE NOCASE LIMIT 1")
    suspend fun history(name: String): ItemHistoryEntity?

    @Upsert
    suspend fun upsertHistory(item: ItemHistoryEntity)
}

@Dao
interface NoteDao {
    @Query("SELECT * FROM sticky_notes ORDER BY createdAt DESC")
    fun observeNotes(): Flow<List<StickyNoteEntity>>

    @Query("SELECT * FROM sticky_notes WHERE alarmAt IS NOT NULL ORDER BY alarmAt")
    fun observeAlarmNotes(): Flow<List<StickyNoteEntity>>

    @Query("SELECT * FROM sticky_notes WHERE showOnHome = 1 ORDER BY createdAt DESC")
    fun observeHomeNotes(): Flow<List<StickyNoteEntity>>

    @Upsert
    suspend fun upsertNote(note: StickyNoteEntity): Long

    @Delete
    suspend fun deleteNote(note: StickyNoteEntity)

    /** Afslutter en alarm – kun hvis den ikke er flyttet til et nyt tidspunkt imens. */
    @Query("UPDATE sticky_notes SET alarmAt = NULL WHERE id = :id AND alarmAt = :alarmAt")
    suspend fun stopAlarm(id: Long, alarmAt: Long)

    @Query("DELETE FROM sticky_notes WHERE id = :id AND alarmAt = :alarmAt")
    suspend fun sletEfterAlarm(id: Long, alarmAt: Long)

    @Query("SELECT * FROM todos WHERE done = 0 OR doneAt > :since ORDER BY done, createdAt")
    fun observeTodos(since: Long): Flow<List<TodoEntity>>

    @Query("SELECT * FROM todos ORDER BY done, createdAt")
    fun observeAllTodos(): Flow<List<TodoEntity>>

    @Upsert
    suspend fun upsertTodo(todo: TodoEntity): Long

    @Delete
    suspend fun deleteTodo(todo: TodoEntity)

    @Query("DELETE FROM todos WHERE done = 1")
    suspend fun deleteDoneTodos()
}

@Dao
interface CalendarDao {
    /** Begivenheder der overlapper [fra, til). Sletninger i kø skjules. */
    @Query(
        """SELECT * FROM calendar_events
           WHERE startMillis < :toMillis AND endMillis > :fromMillis AND syncStatus != 'SLET'
           ORDER BY allDay DESC, startMillis"""
    )
    fun observeBetween(fromMillis: Long, toMillis: Long): Flow<List<CalendarEventEntity>>

    @Upsert
    suspend fun upsert(event: CalendarEventEntity): Long

    @Query("SELECT * FROM calendar_events WHERE localUid = :uid")
    suspend fun getByUid(uid: String): List<CalendarEventEntity>

    @Query("SELECT * FROM calendar_events WHERE syncStatus != 'OK'")
    suspend fun getPending(): List<CalendarEventEntity>

    @Query("SELECT * FROM calendar_events WHERE googleCalendarId = :calendarId AND googleEventId = :eventId LIMIT 1")
    suspend fun getByGoogleId(calendarId: String, eventId: String): CalendarEventEntity?

    @Query("DELETE FROM calendar_events WHERE id = :id")
    suspend fun deleteById(id: Long)

    /** Fjerner synkroniserede Google-begivenheder i et tidsrum, før de hentes på ny. */
    @Query(
        """DELETE FROM calendar_events WHERE googleCalendarId = :calendarId AND syncStatus = 'OK'
           AND startMillis < :toMillis AND endMillis > :fromMillis"""
    )
    suspend fun deleteSyncedInRange(calendarId: String, fromMillis: Long, toMillis: Long)

    /** Fjerner begivenheder fra kalendere, der ikke længere er valgt. */
    @Query("DELETE FROM calendar_events WHERE googleCalendarId IS NOT NULL AND googleCalendarId NOT IN (:keep) AND syncStatus = 'OK'")
    suspend fun deleteNotInCalendars(keep: List<String>)

    @Query("DELETE FROM calendar_events WHERE googleCalendarId IS NOT NULL AND syncStatus = 'OK'")
    suspend fun deleteAllSynced()
}

@Dao
interface MaintenanceDao {
    @Query("DELETE FROM school_lessons") suspend fun clearLessons()
    @Query("DELETE FROM school_date_overrides") suspend fun clearOverrides()
    @Query("DELETE FROM school_day_notes") suspend fun clearDayNotes()
    @Query("DELETE FROM kindergarten_weekly") suspend fun clearKgWeekly()
    @Query("DELETE FROM kindergarten_date_notes") suspend fun clearKgNotes()
    @Query("DELETE FROM chores") suspend fun clearChores()
    @Query("DELETE FROM chore_completions") suspend fun clearCompletions()
    @Query("DELETE FROM meal_plan") suspend fun clearMealPlan()
    @Query("DELETE FROM sticky_notes") suspend fun clearNotes()
    @Query("DELETE FROM todos") suspend fun clearTodos()
    @Query("DELETE FROM calendar_events WHERE googleEventId IS NULL AND googleCalendarId IS NULL") suspend fun clearLocalEvents()
}
