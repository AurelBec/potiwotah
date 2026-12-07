package io.github.aurelbec.potiwotah.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

/** Une prise. */
@Entity(tableName = "intake", indices = [Index("day")])
data class IntakeEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    /** Instant de la prise, en millisecondes depuis l'epoch. */
    val timestamp: Long,
    /** Journée locale de la prise (ISO yyyy-MM-dd), figée au moment de l'enregistrement. */
    val day: String,
    val amountMl: Int,
)

/** Un changement d'objectif, effectif à partir de la journée [effectiveFrom] (ISO yyyy-MM-dd). */
@Entity(tableName = "goal_change")
data class GoalChangeEntity(
    @PrimaryKey val effectiveFrom: String,
    val goalMl: Int,
)

data class DayTotal(val day: String, val totalMl: Int)

@Dao
interface HydrationDao {
    @Insert
    suspend fun insertIntake(intake: IntakeEntity)

    @Insert
    suspend fun insertIntakes(intakes: List<IntakeEntity>)

    @Query("DELETE FROM intake WHERE day = :day")
    suspend fun deleteIntakesOn(day: String)

    @Query("SELECT * FROM intake WHERE day = :day ORDER BY timestamp DESC, id DESC LIMIT 1")
    suspend fun lastIntakeOn(day: String): IntakeEntity?

    @Query("DELETE FROM intake WHERE id = :id")
    suspend fun deleteIntake(id: Long)

    @Query("SELECT COALESCE(SUM(amountMl), 0) FROM intake WHERE day = :day")
    suspend fun totalOn(day: String): Int

    @Query("SELECT COALESCE(SUM(amountMl), 0) FROM intake WHERE day = :day")
    fun observeTotalOn(day: String): Flow<Int>

    @Query(
        "SELECT day, SUM(amountMl) AS totalMl FROM intake " +
            "WHERE day BETWEEN :startDay AND :endDay GROUP BY day",
    )
    fun observeTotalsBetween(startDay: String, endDay: String): Flow<List<DayTotal>>

    @Upsert
    suspend fun upsertGoalChange(change: GoalChangeEntity)

    @Query("SELECT * FROM goal_change")
    suspend fun goalChanges(): List<GoalChangeEntity>

    @Query("SELECT * FROM goal_change")
    fun observeGoalChanges(): Flow<List<GoalChangeEntity>>
}

/**
 * Toute évolution du schéma passe par une migration : une migration destructive effacerait
 * l'historique de la personne qui utilise l'app.
 */
@Database(entities = [IntakeEntity::class, GoalChangeEntity::class], version = 1, exportSchema = true)
abstract class HydrationDatabase : RoomDatabase() {
    abstract fun hydrationDao(): HydrationDao

    companion object {
        fun build(context: Context): HydrationDatabase =
            Room.databaseBuilder(context, HydrationDatabase::class.java, "potiwotah.db").build()
    }
}
