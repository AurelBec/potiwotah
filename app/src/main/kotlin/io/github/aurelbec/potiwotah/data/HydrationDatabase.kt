package io.github.aurelbec.potiwotah.data

import android.content.Context
import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Transaction
import androidx.room.Upsert
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import java.time.Instant
import java.time.ZoneId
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
    /** Le contenant ([io.github.aurelbec.potiwotah.domain.Vessel], par son nom), null s'il est inconnu. */
    val vessel: String? = null,
    /** Décalage du fuseau à l'enregistrement : l'heure affichée ne change pas après un voyage. */
    @ColumnInfo(defaultValue = "0") val offsetSeconds: Int,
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

    @Query("DELETE FROM intake WHERE day IN (:days)")
    suspend fun deleteIntakesOn(days: List<String>)

    @Transaction
    suspend fun replaceDays(days: List<String>, intakes: List<IntakeEntity>) {
        deleteIntakesOn(days)
        insertIntakes(intakes)
    }

    @Query("SELECT * FROM intake WHERE day = :day ORDER BY timestamp DESC, id DESC LIMIT 1")
    suspend fun lastIntakeOn(day: String): IntakeEntity?

    @Query("SELECT * FROM intake ORDER BY timestamp DESC, id DESC LIMIT 1")
    suspend fun lastIntake(): IntakeEntity?

    @Query("SELECT * FROM intake WHERE day = :day ORDER BY timestamp")
    fun observeIntakesOn(day: String): Flow<List<IntakeEntity>>

    @Query("SELECT * FROM intake ORDER BY timestamp")
    suspend fun allIntakes(): List<IntakeEntity>

    @Query("SELECT MIN(day) FROM intake")
    fun observeFirstDay(): Flow<String?>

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
@Database(entities = [IntakeEntity::class, GoalChangeEntity::class], version = 3, exportSchema = true)
abstract class HydrationDatabase : RoomDatabase() {
    abstract fun hydrationDao(): HydrationDao

    companion object {
        fun build(context: Context): HydrationDatabase =
            Room.databaseBuilder(context, HydrationDatabase::class.java, "potiwotah.db")
                .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                .build()

        /** v2 : chaque prise garde son contenant ; les anciennes le retrouvent d'après leur quantité. */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE intake ADD COLUMN vessel TEXT")
                db.execSQL(
                    "UPDATE intake SET vessel = CASE amountMl " +
                        "WHEN 100 THEN 'SMALL_GLASS' WHEN 250 THEN 'CUP' WHEN 500 THEN 'FLASK' END",
                )
            }
        }

        /** v3 : chaque prise garde son décalage horaire ; les anciennes reçoivent celui du fuseau actuel. */
        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE intake ADD COLUMN offsetSeconds INTEGER NOT NULL DEFAULT 0")
                val zone = ZoneId.systemDefault()
                val offsets = db.query("SELECT id, timestamp FROM intake").use { rows ->
                    buildList { while (rows.moveToNext()) add(rows.getLong(0) to zone.offsetSecondsAt(rows.getLong(1))) }
                }
                offsets.forEach { (id, offset) ->
                    db.execSQL("UPDATE intake SET offsetSeconds = ? WHERE id = ?", arrayOf<Any>(offset, id))
                }
            }
        }
    }
}

internal fun ZoneId.offsetSecondsAt(timestamp: Long): Int = rules.getOffset(Instant.ofEpochMilli(timestamp)).totalSeconds
