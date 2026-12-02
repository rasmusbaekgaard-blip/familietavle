package dk.familietavlen.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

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
        SchoolDateOverrideEntity::class,
    ],
    version = 3,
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
                .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                .build()

        /** Version 3: alarm på sticky notes. */
        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `sticky_notes` ADD COLUMN `alarmAt` INTEGER")
                db.execSQL("ALTER TABLE `sticky_notes` ADD COLUMN `sletEfterAlarm` INTEGER NOT NULL DEFAULT 0")
            }
        }

        /** Version 2: dag-ændringer i skoleskemaet. */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `school_date_overrides` (" +
                        "`childId` INTEGER NOT NULL, `date` TEXT NOT NULL, `lessonsJson` TEXT NOT NULL, " +
                        "`husk` TEXT, `fri` INTEGER NOT NULL, PRIMARY KEY(`childId`, `date`))"
                )
            }
        }
    }
}
