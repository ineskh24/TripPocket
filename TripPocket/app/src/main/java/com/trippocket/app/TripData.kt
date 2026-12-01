package com.trippocket.app

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Update
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow
import androidx.room.Upsert

@Entity(tableName = "trips")
data class TripEntity(
    val destination: String,
    val departureDate: String,
    val returnDate: String,
    val budgetCents: Long,
    val coverUri: String? = null,
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0
)

@Dao
interface TripDao {
    @Query("SELECT * FROM trips ORDER BY departureDate ASC, id ASC")
    fun observeTrips(): Flow<List<TripEntity>>

    @Insert
    suspend fun insert(trip: TripEntity)
    @Query("UPDATE trips SET budgetCents = :budgetCents WHERE id = :tripId")
    suspend fun updateBudget(tripId: Long, budgetCents: Long)
}

@Entity(
    tableName = "trip_activities",
    foreignKeys = [
        ForeignKey(
            entity = TripEntity::class,
            parentColumns = ["id"],
            childColumns = ["tripId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["tripId"])]
)
data class TripActivityEntity(
    val tripId: Long,
    val title: String,
    val date: String,
    val time: String,
    val place: String? = null,
    val photoUri: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0
)

@Dao
interface TripActivityDao {
    @Query(
        """
        SELECT * FROM trip_activities
        WHERE tripId = :tripId
        ORDER BY date ASC, time ASC, id ASC
        """
    )
    fun observeActivities(tripId: Long): Flow<List<TripActivityEntity>>

    @Insert
    suspend fun insert(activity: TripActivityEntity)

    @Update
    suspend fun update(activity: TripActivityEntity)
}

@Entity(
    tableName = "trip_expenses",
    foreignKeys = [
        ForeignKey(
            entity = TripEntity::class,
            parentColumns = ["id"],
            childColumns = ["tripId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["tripId"])]
)
data class TripExpenseEntity(
    val tripId: Long,
    val label: String,
    val category: String,
    val amountCents: Long,
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0
)

@Dao
interface TripExpenseDao {
    @Query("SELECT * FROM trip_expenses WHERE tripId = :tripId ORDER BY id DESC")
    fun observeExpenses(tripId: Long): Flow<List<TripExpenseEntity>>

    @Insert
    suspend fun insert(expense: TripExpenseEntity)
}

@Entity(
    tableName = "trip_places",
    foreignKeys = [
        ForeignKey(
            entity = TripEntity::class,
            parentColumns = ["id"],
            childColumns = ["tripId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["tripId"])]
)
data class TripPlaceEntity(
    val tripId: Long,
    val name: String,
    val latitude: Double,
    val longitude: Double,
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0
)

@Dao
interface TripPlaceDao {
    @Query("SELECT * FROM trip_places WHERE tripId = :tripId ORDER BY id DESC")
    fun observePlaces(tripId: Long): Flow<List<TripPlaceEntity>>

    @Insert
    suspend fun insert(place: TripPlaceEntity)
}
@Entity(
    tableName = "trip_budget_allocations",
    primaryKeys = ["tripId", "category"],
    foreignKeys = [
        ForeignKey(
            entity = TripEntity::class,
            parentColumns = ["id"],
            childColumns = ["tripId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class TripBudgetAllocationEntity(
    val tripId: Long,
    val category: String,
    val plannedCents: Long
)

@Dao
interface TripBudgetAllocationDao {
    @Query("SELECT * FROM trip_budget_allocations WHERE tripId = :tripId")
    fun observeAllocations(tripId: Long): Flow<List<TripBudgetAllocationEntity>>

    @Upsert
    suspend fun saveAllocations(allocations: List<TripBudgetAllocationEntity>)
}
@Database(
    entities = [
        TripEntity::class,
        TripActivityEntity::class,
        TripExpenseEntity::class,
        TripPlaceEntity::class,
        CountryEntity::class,
        CityEntity::class,
        TripBudgetAllocationEntity::class
    ],
    version = 10,
    exportSchema = false
)
abstract class TripDatabase : RoomDatabase() {
    abstract fun tripDao(): TripDao
    abstract fun tripActivityDao(): TripActivityDao
    abstract fun tripExpenseDao(): TripExpenseDao
    abstract fun tripPlaceDao(): TripPlaceDao
    abstract fun countryDao(): CountryDao
    abstract fun cityDao(): CityDao
    abstract fun tripBudgetAllocationDao(): TripBudgetAllocationDao

    companion object {
        private val lock = Any()

        private val migration1To2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `trip_activities` (
                        `tripId` INTEGER NOT NULL,
                        `title` TEXT NOT NULL,
                        `date` TEXT NOT NULL,
                        `time` TEXT NOT NULL,
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        FOREIGN KEY(`tripId`) REFERENCES `trips`(`id`)
                            ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_trip_activities_tripId` " +
                            "ON `trip_activities` (`tripId`)"
                )
            }
        }

        private val migration2To3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `trip_expenses` (
                        `tripId` INTEGER NOT NULL,
                        `label` TEXT NOT NULL,
                        `category` TEXT NOT NULL,
                        `amountCents` INTEGER NOT NULL,
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        FOREIGN KEY(`tripId`) REFERENCES `trips`(`id`)
                            ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_trip_expenses_tripId` " +
                            "ON `trip_expenses` (`tripId`)"
                )
            }
        }

        private val migration3To4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `trip_places` (
                        `tripId` INTEGER NOT NULL,
                        `name` TEXT NOT NULL,
                        `latitude` REAL NOT NULL,
                        `longitude` REAL NOT NULL,
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        FOREIGN KEY(`tripId`) REFERENCES `trips`(`id`)
                            ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_trip_places_tripId` " +
                            "ON `trip_places` (`tripId`)"
                )
            }
        }

        private val migration4To5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `trips` ADD COLUMN `coverUri` TEXT")
            }
        }

        private val migration5To6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `trip_activities` ADD COLUMN `place` TEXT")
            }
        }

        private val migration6To7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `countries` (
                        `code` TEXT NOT NULL,
                        `name` TEXT NOT NULL,
                        `photoName` TEXT NOT NULL,
                        PRIMARY KEY(`code`)
                    )
                    """.trimIndent()
                )
                seedCountries(db)
            }
        }

        private val migration7To8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `cities` (
                        `id` TEXT NOT NULL,
                        `name` TEXT NOT NULL,
                        `countryCode` TEXT NOT NULL,
                        `photoName` TEXT NOT NULL,
                        PRIMARY KEY(`id`),
                        FOREIGN KEY(`countryCode`) REFERENCES `countries`(`code`)
                            ON UPDATE NO ACTION ON DELETE NO ACTION
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_cities_countryCode` " +
                            "ON `cities` (`countryCode`)"
                )
                seedCities(db)
            }
        }
        private val migration8To9 = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `trip_activities` ADD COLUMN `photoUri` TEXT")
                db.execSQL("ALTER TABLE `trip_activities` ADD COLUMN `latitude` REAL")
                db.execSQL("ALTER TABLE `trip_activities` ADD COLUMN `longitude` REAL")
            }
        }
        private val migration9To10 = object : Migration(9, 10) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
            CREATE TABLE IF NOT EXISTS `trip_budget_allocations` (
                `tripId` INTEGER NOT NULL,
                `category` TEXT NOT NULL,
                `plannedCents` INTEGER NOT NULL,
                PRIMARY KEY(`tripId`, `category`),
                FOREIGN KEY(`tripId`) REFERENCES `trips`(`id`)
                    ON UPDATE NO ACTION ON DELETE CASCADE
            )
            """.trimIndent()
                )
            }
        }
        private val countrySeedCallback = object : RoomDatabase.Callback() {
            override fun onCreate(db: SupportSQLiteDatabase) {
                seedCountries(db)
                seedCities(db)
            }
        }

        private val instances = mutableMapOf<String, TripDatabase>()

        fun getInstance(context: Context, accountId: String): TripDatabase {
            val databaseName = "trippocket_${android.net.Uri.encode(accountId)}.db"

            return synchronized(lock) {
                instances.getOrPut(databaseName) {
                    Room.databaseBuilder(
                        context.applicationContext,
                        TripDatabase::class.java,
                        databaseName
                    )
                        .addMigrations(
                            migration1To2,
                            migration2To3,
                            migration3To4,
                            migration4To5,
                            migration5To6,
                            migration6To7,
                            migration7To8,
                            migration8To9,
                            migration9To10
                        )
                        .addCallback(countrySeedCallback)
                        .build()
                }
            }
        }
    }
}

class TripRepository(
    private val tripDao: TripDao,
    private val activityDao: TripActivityDao,
    private val expenseDao: TripExpenseDao,
    private val placeDao: TripPlaceDao,
    private val cityDao: CityDao,
    private val budgetAllocationDao: TripBudgetAllocationDao
) {
    val trips: Flow<List<TripEntity>> = tripDao.observeTrips()

    suspend fun addTrip(trip: TripEntity) {
        tripDao.insert(trip)
    }
    suspend fun updateBudget(tripId: Long, budgetCents: Long) {
        tripDao.updateBudget(tripId, budgetCents)
    }
    fun observeActivities(tripId: Long): Flow<List<TripActivityEntity>> {
        return activityDao.observeActivities(tripId)
    }

    suspend fun addActivity(activity: TripActivityEntity) {
        activityDao.insert(activity)
    }

    suspend fun updateActivity(activity: TripActivityEntity) {
        activityDao.update(activity)
    }

    fun observeExpenses(tripId: Long): Flow<List<TripExpenseEntity>> {
        return expenseDao.observeExpenses(tripId)
    }

    suspend fun addExpense(expense: TripExpenseEntity) {
        expenseDao.insert(expense)
    }

    fun observePlaces(tripId: Long): Flow<List<TripPlaceEntity>> {
        return placeDao.observePlaces(tripId)
    }

    suspend fun addPlace(place: TripPlaceEntity) {
        placeDao.insert(place)
    }

    suspend fun listDestinations(): List<DestinationSuggestion> {
        return cityDao.listDestinations()
    }
    fun observeBudgetAllocations(tripId: Long): Flow<List<TripBudgetAllocationEntity>> {
        return budgetAllocationDao.observeAllocations(tripId)
    }

    suspend fun saveBudgetAllocations(allocations: List<TripBudgetAllocationEntity>) {
        budgetAllocationDao.saveAllocations(allocations)
    }
}