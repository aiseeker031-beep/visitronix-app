package com.example.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface BidnexDao {
    @Query("SELECT * FROM browser_profiles ORDER BY id ASC")
    fun observeProfiles(): Flow<List<BrowserProfileEntity>>

    @Query("SELECT * FROM browser_profiles ORDER BY id ASC")
    suspend fun getProfilesOnce(): List<BrowserProfileEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProfile(profile: BrowserProfileEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProfiles(profiles: List<BrowserProfileEntity>)

    @Update
    suspend fun updateProfile(profile: BrowserProfileEntity)

    @Query("DELETE FROM browser_profiles WHERE id = :id")
    suspend fun deleteProfileById(id: Long)

    @Query("UPDATE browser_profiles SET targetUrl = :url")
    suspend fun updateAllTargetUrls(url: String)

    @Query("SELECT * FROM qa_reports ORDER BY timestamp DESC LIMIT 100")
    fun observeReports(): Flow<List<QaReportEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReport(report: QaReportEntity): Long

    @Query("DELETE FROM qa_reports")
    suspend fun clearReports()

    @Query("SELECT * FROM vpn_servers ORDER BY createdAt DESC")
    fun observeVpnServers(): Flow<List<VpnServerEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertVpnServer(server: VpnServerEntity): Long

    @Update
    suspend fun updateVpnServer(server: VpnServerEntity)

    @Query("DELETE FROM vpn_servers WHERE id = :id")
    suspend fun deleteVpnServerById(id: Long)

    @Query("UPDATE vpn_servers SET isConnected = 0")
    suspend fun disconnectAllVpnServers()
}

@Database(
    entities = [BrowserProfileEntity::class, QaReportEntity::class, VpnServerEntity::class],
    version = 2,
    exportSchema = false
)
abstract class BidnexDatabase : RoomDatabase() {
    abstract fun bidnexDao(): BidnexDao

    companion object {
        @Volatile
        private var INSTANCE: BidnexDatabase? = null

        fun getInstance(context: Context): BidnexDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    BidnexDatabase::class.java,
                    "bidnex_v66_db"
                ).fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
