package com.josegarcia.appgym.data.database

import android.content.Context
import android.util.Log
import androidx.room.*
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.josegarcia.appgym.data.queries.*
import com.josegarcia.appgym.data.tables.*
import java.util.concurrent.*

@Database(
    entities = [
        WorkoutSession::class,
        ExerciseSet::class,
        BodyWeightLog::class,
        Routine::class,
        RoutineExercise::class,
        Split::class,
        ExerciseCatalog::class
    ],
    version = 11,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun workoutDao(): WorkoutDao
    abstract fun bodyWeightDao(): BodyWeightDao
    abstract fun routineDao(): RoutineDao
    abstract fun routineExerciseDao(): RoutineExerciseDao
    abstract fun splitDao(): SplitDao
    abstract fun exerciseCatalogDao(): ExerciseCatalogDao

    companion object {
        private const val NUMBER_OF_THREADS = 4

        @Volatile
        private var INSTANCE: AppDatabase? = null

        @JvmField
        val databaseWriteExecutor: ExecutorService = Executors.newFixedThreadPool(NUMBER_OF_THREADS)

        @JvmField
        val MIGRATION_3_4: Migration = object : Migration(3, 4) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    "CREATE TABLE IF NOT EXISTS `body_weight_logs` " +
                        "(`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`timestamp` INTEGER NOT NULL, " +
                        "`weight` REAL NOT NULL, " +
                        "`photoUri` TEXT)"
                )
            }
        }

        @JvmField
        val MIGRATION_4_5: Migration = object : Migration(4, 5) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    "CREATE TABLE IF NOT EXISTS `routines` " +
                        "(`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`name` TEXT, " +
                        "`colorResId` INTEGER NOT NULL, " +
                        "`isSystem` INTEGER NOT NULL)"
                )
            }
        }

        @JvmField
        val MIGRATION_5_6: Migration = object : Migration(5, 6) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    "CREATE TABLE IF NOT EXISTS `routine_exercises` " +
                        "(`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`routineId` INTEGER NOT NULL, " +
                        "`exerciseName` TEXT, " +
                        "`order` INTEGER NOT NULL, " +
                        "FOREIGN KEY(`routineId`) REFERENCES `routines`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)"
                )
                database.execSQL("CREATE INDEX IF NOT EXISTS `index_routine_exercises_routineId` ON `routine_exercises` (`routineId`)")
            }
        }

        @JvmField
        val MIGRATION_6_7: Migration = object : Migration(6, 7) {
            override fun migrate(database: SupportSQLiteDatabase) {
                // Create Splits table
                database.execSQL(
                    "CREATE TABLE IF NOT EXISTS `splits` " +
                        "(`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`name` TEXT, `description` TEXT, `isActive` INTEGER NOT NULL)"
                )

                // Create new Routines table with foreign key to Splits
                database.execSQL(
                    "CREATE TABLE IF NOT EXISTS `routines_new` " +
                        "(`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`splitId` INTEGER NOT NULL, " +
                        "`name` TEXT, " +
                        "`colorResId` INTEGER NOT NULL, " +
                        "`isSystem` INTEGER NOT NULL, " +
                        "FOREIGN KEY(`splitId`) REFERENCES `splits`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)"
                )

                database.execSQL("CREATE INDEX IF NOT EXISTS `index_routines_new_splitId` ON `routines_new` (`splitId`)")

                // Insert default split
                database.execSQL("INSERT INTO `splits` (`id`, `name`, `description`, `isActive`) VALUES (1, 'Default Split', 'Plan predeterminado', 1)")

                // Copy data from old routines to new table, assigning splitId=1
                database.execSQL(
                    "INSERT INTO `routines_new` (`id`, `splitId`, `name`, `colorResId`, `isSystem`) " +
                        "SELECT `id`, 1, `name`, `colorResId`, `isSystem` FROM `routines`"
                )

                // Drop old table
                database.execSQL("DROP TABLE `routines`")

                // Rename new table
                database.execSQL("ALTER TABLE `routines_new` RENAME TO `routines`")
            }
        }

        @JvmField
        val MIGRATION_7_8: Migration = object : Migration(7, 8) {
            override fun migrate(database: SupportSQLiteDatabase) {
                // Add type to splits
                database.execSQL("ALTER TABLE `splits` ADD COLUMN `type` TEXT")

                // Add orderIndex to routines
                database.execSQL("ALTER TABLE `routines` ADD COLUMN `orderIndex` INTEGER NOT NULL DEFAULT 0")

                // Add targetSets and targetUnit to routine_exercises
                database.execSQL("ALTER TABLE `routine_exercises` ADD COLUMN `targetSets` INTEGER NOT NULL DEFAULT 4")
                database.execSQL("ALTER TABLE `routine_exercises` ADD COLUMN `targetUnit` TEXT")
            }
        }

        @JvmField
        val MIGRATION_8_9: Migration = object : Migration(8, 9) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE `splits` ADD COLUMN `isTemplate` INTEGER NOT NULL DEFAULT 0")
                // Set existing Classic splits as templates
                database.execSQL("UPDATE `splits` SET `isTemplate` = 1 WHERE `type` = 'Classic'")
            }
        }

        @JvmField
        val MIGRATION_9_10: Migration = object : Migration(9, 10) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    "CREATE TABLE IF NOT EXISTS `exercise_catalog` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`name` TEXT NOT NULL UNIQUE, " +
                        "`defaultUnit` TEXT, " +
                        "`muscleTag` TEXT NOT NULL, " +
                        "`isActive` INTEGER NOT NULL DEFAULT 1, " +
                        "`createdAt` INTEGER NOT NULL, " +
                        "`updatedAt` INTEGER NOT NULL)"
                )
                database.execSQL("CREATE INDEX `index_exercise_catalog_name` ON `exercise_catalog` (`name`)")
                database.execSQL("CREATE INDEX `index_exercise_catalog_muscleTag` ON `exercise_catalog` (`muscleTag`)")
            }
        }

        @JvmField
        val MIGRATION_10_11: Migration = object : Migration(10, 11) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    "CREATE TABLE IF NOT EXISTS `routines_new` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`splitId` INTEGER NOT NULL, " +
                        "`name` TEXT, " +
                        "`colorKey` TEXT NOT NULL, " +
                        "`isSystem` INTEGER NOT NULL, " +
                        "`orderIndex` INTEGER NOT NULL, " +
                        "FOREIGN KEY(`splitId`) REFERENCES `splits`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)"
                )

                database.execSQL(
                    "INSERT INTO `routines_new` (`id`, `splitId`, `name`, `colorKey`, `isSystem`, `orderIndex`) " +
                        "SELECT `id`, `splitId`, `name`, " +
                        "CASE " +
                        "WHEN LOWER(COALESCE(`name`, '')) LIKE '%pecho/espalda%' THEN 'vivid_gold' " +
                        "WHEN LOWER(COALESCE(`name`, '')) LIKE '%hombro/brazo%' THEN 'vivid_purple' " +
                        "WHEN LOWER(COALESCE(`name`, '')) LIKE '%pierna%' " +
                        "OR LOWER(COALESCE(`name`, '')) LIKE '%legs%' " +
                        "OR LOWER(COALESCE(`name`, '')) LIKE '%full body c%' THEN 'vivid_green' " +
                        "WHEN LOWER(COALESCE(`name`, '')) LIKE '%empuje%' " +
                        "OR LOWER(COALESCE(`name`, '')) LIKE '%push%' " +
                        "OR LOWER(COALESCE(`name`, '')) LIKE '%upper b%' " +
                        "OR LOWER(COALESCE(`name`, '')) LIKE '%lower b%' " +
                        "OR LOWER(COALESCE(`name`, '')) LIKE '%full body b%' THEN 'secondary_accent' " +
                        "WHEN LOWER(COALESCE(`name`, '')) LIKE '%tracción%' " +
                        "OR LOWER(COALESCE(`name`, '')) LIKE '%traccion%' " +
                        "OR LOWER(COALESCE(`name`, '')) LIKE '%pull%' " +
                        "OR LOWER(COALESCE(`name`, '')) LIKE '%upper a%' " +
                        "OR LOWER(COALESCE(`name`, '')) LIKE '%lower a%' " +
                        "OR LOWER(COALESCE(`name`, '')) LIKE '%full body a%' THEN 'primary_accent' " +
                        "ELSE 'primary_accent' END, " +
                        "`isSystem`, `orderIndex` FROM `routines`"
                )

                database.execSQL("DROP TABLE `routines`")
                database.execSQL("ALTER TABLE `routines_new` RENAME TO `routines`")
                database.execSQL("CREATE INDEX IF NOT EXISTS `index_routines_splitId` ON `routines` (`splitId`)")
                database.execSQL("DROP INDEX IF EXISTS `index_exercise_catalog_name`")
                database.execSQL("CREATE INDEX IF NOT EXISTS `index_exercise_catalog_name` ON `exercise_catalog` (`name`)")
            }
        }

        @JvmStatic
        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "gym_database"
                )
                    .addMigrations(
                        MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6,
                        MIGRATION_6_7, MIGRATION_7_8, MIGRATION_8_9, MIGRATION_9_10,
                        MIGRATION_10_11
                    )
                    .addCallback(object : RoomDatabase.Callback() {
                        override fun onCreate(db: SupportSQLiteDatabase) {
                            super.onCreate(db)
                        }

                        override fun onOpen(db: SupportSQLiteDatabase) {
                            super.onOpen(db)
                            // Seed asynchronously to prevent Room initialization deadlocks
                            databaseWriteExecutor.execute {
                                try {
                                    seedIfEmpty()
                                    cleanupAndValidate()
                                } catch (e: Exception) {
                                    Log.e("AppDatabase", "Error in onOpen", e)
                                }
                            }
                        }

                        private fun seedIfEmpty() {
                            try {
                                val instance = INSTANCE ?: return
                                val splitDao = instance.splitDao()
                                val existingSplits = splitDao.getAllSplits()

                                if (existingSplits.isNotEmpty()) {
                                    return // Already has data
                                }

                                // Seed exercise catalog
                                val catalogDao = instance.exerciseCatalogDao()
                                if (catalogDao.getCount() == 0) {
                                    val catalog = getExerciseCatalogSeeds()
                                    catalogDao.insertAll(catalog)
                                }

                                // Seed classic splits
                                val rDao = instance.routineDao()
                                val reDao = instance.routineExerciseDao()

                                // Split 1: Upper/Lower
                                val s1 = Split("Upper / Lower", "Frecuencia 4 días", false, "Classic")
                                s1.isTemplate = true // TEMPLATE, not user split
                                val ulId = splitDao.insert(s1)
                                val ulRoutines = InitialData.getUpperLowerRoutines(ulId.toInt())
                                val ulRoutineIds = rDao.insertAll(ulRoutines)
                                for (i in ulRoutines.indices) {
                                    populateExercisesSync(reDao, ulRoutineIds[i].toInt(), ulRoutines[i].name)
                                }

                                // Split 2: PPL
                                val s2 = Split("Push / Pull / Legs", "Frecuencia 6 días", false, "Classic")
                                s2.isTemplate = true // TEMPLATE, not user split
                                val pplId = splitDao.insert(s2)
                                val pplRoutines = InitialData.getPPLRoutines(pplId.toInt())
                                val pplIds = rDao.insertAll(pplRoutines)
                                for (i in pplRoutines.indices) {
                                    populateExercisesSync(reDao, pplIds[i].toInt(), pplRoutines[i].name)
                                }

                                // Split 3: Arnold
                                val s3 = Split("Arnold Split", "Pecho/Espalda + Hombro/Brazo + Pierna", false, "Classic")
                                s3.isTemplate = true // TEMPLATE, not user split
                                val arnoldId = splitDao.insert(s3)
                                val arnoldRoutines = InitialData.getArnoldRoutines(arnoldId.toInt())
                                val arnoldIds = rDao.insertAll(arnoldRoutines)
                                for (i in arnoldRoutines.indices) {
                                    populateExercisesSync(reDao, arnoldIds[i].toInt(), arnoldRoutines[i].name)
                                }

                                // Split 4: Full Body
                                val s4 = Split("Full Body", "Frecuencia 3 días", false, "Classic")
                                s4.isTemplate = true // TEMPLATE, not user split
                                val fbId = splitDao.insert(s4)
                                val fbRoutines = InitialData.getFullBodyRoutines(fbId.toInt())
                                val fbIds = rDao.insertAll(fbRoutines)
                                for (i in fbRoutines.indices) {
                                    populateExercisesSync(reDao, fbIds[i].toInt(), fbRoutines[i].name)
                                }
                            } catch (e: Exception) {
                                Log.e("AppDatabase", "Error seeding data", e)
                            }
                        }

                        private fun cleanupAndValidate() {
                            try {
                                val instance = INSTANCE ?: return
                                val splitDao = instance.splitDao()
                                val currentSplits = splitDao.getAllSplits()

                                // Cleanup migration artifact "Default Split"
                                if (currentSplits.size == 1 && "Default Split" == currentSplits[0].name) {
                                    splitDao.delete(currentSplits[0])
                                }

                                // RECOVERY: Ensure the ACTIVE split is treated as a User split
                                instance.openHelper.writableDatabase
                                    .execSQL("UPDATE splits SET isTemplate = 0 WHERE isActive = 1")
                            } catch (e: Exception) {
                                Log.e("AppDatabase", "Error in cleanup", e)
                            }
                        }
                    })
                    .build()
                    .also { INSTANCE = it }
            }
        }

        private fun populateExercisesSync(dao: RoutineExerciseDao, routineId: Int, routineName: String?) {
            val list = ArrayList<RoutineExercise>()
            var order = 1

            val exercises = InitialData.getExercisesForRoutine(routineName)
            for (ex in exercises) {
                list.add(RoutineExercise(routineId, ex, order++, 3, "KG"))
            }
            if (list.isNotEmpty()) {
                dao.insertAll(list)
            }
        }

        private fun getExerciseCatalogSeeds(): List<ExerciseCatalog> {
            val exercises = ArrayList<ExerciseCatalog>()

            // Pecho (Chest)
            exercises.add(ExerciseCatalog("Press con Mancuernas", "kg", "Pecho"))
            exercises.add(ExerciseCatalog("Press Banca", "kg", "Pecho"))
            exercises.add(ExerciseCatalog("Aperturas", "kg", "Pecho"))
            exercises.add(ExerciseCatalog("Press Inclinado", "kg", "Pecho"))

            // Espalda (Back)
            exercises.add(ExerciseCatalog("Remo T", "kg", "Espalda"))
            exercises.add(ExerciseCatalog("Jalon al Pecho", "kg", "Espalda"))
            exercises.add(ExerciseCatalog("Remo en Maquina", "kg", "Espalda"))
            exercises.add(ExerciseCatalog("Dominadas", "kg", "Espalda"))
            exercises.add(ExerciseCatalog("Remo Mancuerna", "kg", "Espalda"))
            exercises.add(ExerciseCatalog("Pullover en Polea", "kg", "Espalda"))

            // Hombro (Shoulders)
            exercises.add(ExerciseCatalog("Press Militar", "kg", "Hombro"))
            exercises.add(ExerciseCatalog("Elevaciones Laterales", "kg", "Hombro"))
            exercises.add(ExerciseCatalog("Hombro Posterior", "kg", "Hombro"))
            exercises.add(ExerciseCatalog("Press Arnold", "kg", "Hombro"))

            // Biceps
            exercises.add(ExerciseCatalog("Curl Predicador", "kg", "Biceps"))
            exercises.add(ExerciseCatalog("Curl Mancuerna", "kg", "Biceps"))
            exercises.add(ExerciseCatalog("Curl Barra", "kg", "Biceps"))

            // Triceps
            exercises.add(ExerciseCatalog("Extension de Triceps", "kg", "Triceps"))
            exercises.add(ExerciseCatalog("Press Frances", "kg", "Triceps"))
            exercises.add(ExerciseCatalog("Fondos", "kg", "Triceps"))

            // Pierna (Legs)
            exercises.add(ExerciseCatalog("Sentadilla Libre", "kg", "Pierna"))
            exercises.add(ExerciseCatalog("Sentadilla Hack", "kg", "Pierna"))
            exercises.add(ExerciseCatalog("Prensa de Piernas", "placas", "Pierna"))
            exercises.add(ExerciseCatalog("Curl Femoral", "kg", "Pierna"))
            exercises.add(ExerciseCatalog("Extension de Cuadriceps", "kg", "Pierna"))
            exercises.add(ExerciseCatalog("Pantorrilla", "kg", "Pierna"))
            exercises.add(ExerciseCatalog("Aductores", "kg", "Pierna"))

            // Core
            exercises.add(ExerciseCatalog("Abdominales Maquina", "kg", "Core"))
            exercises.add(ExerciseCatalog("Planchas", "kg", "Core"))
            exercises.add(ExerciseCatalog("Cable Woodchop", "kg", "Core"))

            return exercises
        }
    }
}
