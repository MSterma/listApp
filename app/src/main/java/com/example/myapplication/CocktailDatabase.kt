package com.example.myapplication

import android.content.Context
import androidx.room.*
import kotlinx.coroutines.flow.Flow

// 1. Encja (Tabela w bazie)
@Entity(tableName = "cocktail_times")
data class CocktailTimeEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val cocktailId: String,
    val cocktailName: String,
    val timeInSeconds: Int,
    val dateSaved: Long = System.currentTimeMillis()
)
// Encja dla aktywnych stoperów (stan trwający)
@Entity(tableName = "active_stopwatches")
data class ActiveStopwatchEntity(
    @PrimaryKey val cocktailId: String,
    val lastKnownSeconds: Int = 0, // Czas uzbierany przed ostatnim kliknięciem "Start"
    val startTimestamp: Long? = null, // Kiedy ostatnio kliknięto "Start"
    val isRunning: Boolean = false
)

// 2. DAO (Interfejs dostępu do danych)
@Dao
interface CocktailTimeDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTime(time: CocktailTimeEntity)

    @Query("SELECT * FROM cocktail_times WHERE cocktailId = :cocktailId ORDER BY dateSaved DESC")
    fun getTimesForCocktail(cocktailId: String): Flow<List<CocktailTimeEntity>>
    @Query("SELECT * FROM active_stopwatches WHERE cocktailId = :cocktailId")
    suspend fun getActiveStopwatch(cocktailId: String): ActiveStopwatchEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveActiveStopwatch(stopwatch: ActiveStopwatchEntity)

    @Query("DELETE FROM active_stopwatches WHERE cocktailId = :cocktailId")
    suspend fun deleteActiveStopwatch(cocktailId: String)
}

// 3. Główna klasa bazy danych
@Database(entities = [CocktailTimeEntity::class, ActiveStopwatchEntity::class], version = 2, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun cocktailTimeDao(): CocktailTimeDao
}

object DatabaseProvider {
    @Volatile
    private var INSTANCE: AppDatabase? = null

    fun getDatabase(context: Context): AppDatabase {
        return INSTANCE ?: synchronized(this) {
            val instance = Room.databaseBuilder(
                context.applicationContext,
                AppDatabase::class.java,
                "cocktail_database"
            ).fallbackToDestructiveMigration().build()
            INSTANCE = instance
            instance
        }
    }
}