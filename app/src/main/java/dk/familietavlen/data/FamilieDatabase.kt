package dk.familietavlen.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        ProfileEntity::class,
        SchoolLessonEntity::class,
        SchoolDayNoteEntity::class,
        KindergartenWeeklyEntity::class,
        KindergartenDateNoteEntity::class,
        ChoreEntity::class,
        ChoreCompletionEntity::class,
        StarAdjustmentEntity::class,
        RecipeEntity::class,
        RecipeIngredientEntity::class,
        MealPlanEntity::class,
        ShoppingItemEntity::class,
        QuickItemEntity::class,
        ItemHistoryEntity::class,
        StickyNoteEntity::class,
        TodoEntity::class,
        CalendarEventEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
abstract class FamilieDatabase : RoomDatabase() {
    abstract fun profileDao(): ProfileDao
    abstract fun schoolDao(): SchoolDao
    abstract fun kindergartenDao(): KindergartenDao
    abstract fun choreDao(): ChoreDao
    abstract fun recipeDao(): RecipeDao
    abstract fun mealPlanDao(): MealPlanDao
    abstract fun shoppingDao(): ShoppingDao
    abstract fun noteDao(): NoteDao
    abstract fun calendarDao(): CalendarDao
    abstract fun maintenanceDao(): MaintenanceDao

    companion object {
        fun create(context: Context): FamilieDatabase =
            Room.databaseBuilder(context, FamilieDatabase::class.java, "familietavlen.db")
                .build()
    }
}
