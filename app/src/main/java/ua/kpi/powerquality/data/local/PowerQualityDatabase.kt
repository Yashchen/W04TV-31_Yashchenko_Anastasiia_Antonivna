package ua.kpi.powerquality.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

/** Локальна Room Database для збереження історії контролю якості електроенергії. */
@Database(
    entities = [PowerQualityMeasurement::class],
    version = 1,
    exportSchema = false
)
abstract class PowerQualityDatabase : RoomDatabase() {
    abstract fun powerQualityDao(): PowerQualityDao

    companion object {
        @Volatile private var INSTANCE: PowerQualityDatabase? = null

        fun getInstance(context: Context): PowerQualityDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    PowerQualityDatabase::class.java,
                    "power_quality_monitor.db"
                ).build().also { INSTANCE = it }
            }
    }
}
