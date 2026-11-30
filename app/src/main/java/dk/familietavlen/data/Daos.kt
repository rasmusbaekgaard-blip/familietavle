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

    @Upsert
    suspend fun upsertLesson(lesson: SchoolLessonEntity): Long

    @Delete
    suspend fun deleteLesson(lesson: SchoolLessonEntity)

    @Upsert
    suspend fun upsertDayNote(note: SchoolDayNoteEntity)

    @Query("DELETE FROM school_lessons WHERE childId = :childId")
    suspend fun deleteAllForChild(childId: Long)
}

@Dao
interface KindergartenDao {
    @Query("SELECT * FROM kindergarten_weekly WHERE weekday = :weekday")
    fun observeWeekly(weekday: Int): Flow<List<KindergartenWeeklyEntity>>

    @Query("SELECT * FROM kindergarten_date_notes WHERE date = :date")
    fun observeDateNotes(date: String): Flow<List<KindergartenDateNoteEntity>>

    @Upsert
    suspend fun upsertWeekly(entry: KindergartenWeeklyEntity)

    @Upsert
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

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertCompletion(completion: ChoreCompletionEntity): Long

    @Query("DELETE FROM chore_completions WHERE choreId = :choreId AND date = :date")
    suspend fun deleteCompletion(choreId: Long, date: String)

    @Upsert
    suspend fun upsertChore(chore: ChoreEntity): Long

    @Delete
    suspend fun deleteChore(chore: ChoreEntity)

    @Insert
    suspend fun insertAdjustment(adjustment: StarAdjustmentEntity)
}

@Dao
interface RecipeDao {
    @Query("SELECT * FROM recipes ORDER BY name")
    fun observeAll(): Flow<List<RecipeEntity>>

    @Query("SELECT * FROM recipes WHERE id = :id")
    suspend fun get(id: Long): RecipeEntity?

    @Query("SELECT * FROM recipe_ingredients WHERE recipeId = :recipeId ORDER BY sortOrder")
    suspend fun ingredients(recipeId: Long): List<RecipeIngredientEntity>

    @Insert
    suspend fun insert(recipe: RecipeEntity): Long

    @Insert
    suspend fun insertIngredients(items: List<RecipeIngredientEntity>)

    @Query("SELECT COUNT(*) FROM recipes WHERE builtIn = 1")
    suspend fun builtInCount(): Int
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

    @Upsert
    suspend fun upsert(entry: MealPlanEntity)
}

@Dao
interface ShoppingDao {
    @Query("SELECT * FROM shopping_items ORDER BY checked, category, name")
    fun observeAll(): Flow<List<ShoppingItemEntity>>

    @Upsert
    suspend fun upsert(item: ShoppingItemEntity): Long

    @Query("DELETE FROM shopping_items WHERE checked = 1")
    suspend fun deleteChecked()

    @Query("DELETE FROM shopping_items")
    suspend fun deleteAll()

    @Query("SELECT * FROM quick_items ORDER BY sortOrder, name")
    fun observeQuickItems(): Flow<List<QuickItemEntity>>

    @Insert
    suspend fun insertQuickItems(items: List<QuickItemEntity>)

    @Query("SELECT COUNT(*) FROM quick_items")
    suspend fun quickItemCount(): Int
}

@Dao
interface NoteDao {
    @Query("SELECT * FROM sticky_notes ORDER BY createdAt DESC")
    fun observeNotes(): Flow<List<StickyNoteEntity>>

    @Query("SELECT * FROM sticky_notes WHERE showOnHome = 1 ORDER BY createdAt DESC")
    fun observeHomeNotes(): Flow<List<StickyNoteEntity>>

    @Upsert
    suspend fun upsertNote(note: StickyNoteEntity): Long

    @Delete
    suspend fun deleteNote(note: StickyNoteEntity)

    @Query("SELECT * FROM todos WHERE done = 0 OR doneAt > :since ORDER BY done, createdAt")
    fun observeTodos(since: Long): Flow<List<TodoEntity>>

    @Upsert
    suspend fun upsertTodo(todo: TodoEntity): Long

    @Delete
    suspend fun deleteTodo(todo: TodoEntity)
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
}

@Dao
interface MaintenanceDao {
    @Query("DELETE FROM school_lessons") suspend fun clearLessons()
    @Query("DELETE FROM school_day_notes") suspend fun clearDayNotes()
    @Query("DELETE FROM kindergarten_weekly") suspend fun clearKgWeekly()
    @Query("DELETE FROM kindergarten_date_notes") suspend fun clearKgNotes()
    @Query("DELETE FROM chores") suspend fun clearChores()
    @Query("DELETE FROM chore_completions") suspend fun clearCompletions()
    @Query("DELETE FROM meal_plan") suspend fun clearMealPlan()
    @Query("DELETE FROM sticky_notes") suspend fun clearNotes()
    @Query("DELETE FROM todos") suspend fun clearTodos()
    @Query("DELETE FROM calendar_events WHERE googleEventId IS NULL") suspend fun clearLocalEvents()
}
