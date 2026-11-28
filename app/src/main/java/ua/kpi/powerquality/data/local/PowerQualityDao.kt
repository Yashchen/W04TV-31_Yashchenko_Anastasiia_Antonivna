package ua.kpi.powerquality.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

/** DAO інкапсулює SQL-запити до локальної таблиці вимірювань. */
@Dao
interface PowerQualityDao {
    @Query("SELECT * FROM power_quality_measurements ORDER BY measuredAt DESC")
    fun observeAll(): Flow<List<PowerQualityMeasurement>>

    @Query("SELECT * FROM power_quality_measurements WHERE id = :id LIMIT 1")
    suspend fun findById(id: Long): PowerQualityMeasurement?

    @Query("SELECT COUNT(*) FROM power_quality_measurements")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(measurement: PowerQualityMeasurement): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(measurements: List<PowerQualityMeasurement>): List<Long>

    @Update
    suspend fun update(measurement: PowerQualityMeasurement)

    @Delete
    suspend fun delete(measurement: PowerQualityMeasurement)

    @Query("DELETE FROM power_quality_measurements WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM power_quality_measurements")
    suspend fun deleteAll()
}
