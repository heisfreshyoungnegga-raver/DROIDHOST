package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "user_profiles")
data class UserProfile(
    @PrimaryKey val id: String = "current_user",
    val email: String,
    val displayName: String,
    val plan: String = "free", // free, pro, business, enterprise
    val vmLimit: Int = 1,
    val ramLimitMb: Int = 2048,
    val storageLimitGb: Int = 10,
    val snapshotLimit: Int = 0,
    val bandwidthLimitGb: Int = 10,
    val monthlyBandwidthUsedGb: Double = 0.0,
    val aiRequestsToday: Int = 0,
    val aiRequestsResetAt: Long = System.currentTimeMillis() + 86400000L,
    val countryCode: String = "US"
)

@Entity(tableName = "vm_profiles")
data class VmProfile(
    @PrimaryKey val id: String,
    val name: String,
    val description: String,
    val osType: String, // windows, linux, bsd, android, other
    val osVersion: String,
    val osArchitecture: String = "arm64", // arm64, x86_64, x86
    val backend: String = "auto", // auto, pkvm, qemu_kvm, qemu_tcg, crosvm_gunyah
    val ramMb: Int = 2048,
    val cpuCores: Int = 2,
    val storageGb: Int = 20,
    val diskFormat: String = "qcow2", // qcow2, raw
    val bootMode: String = "uefi", // uefi, bios
    val networkMode: String = "nat", // nat, hostonly, none
    val portForwardsJson: String = "", // formatted like "2222:22,8080:80"
    val audioEnabled: Boolean = true,
    val usbOtgEnabled: Boolean = false,
    val tpmEnabled: Boolean = false,
    val status: String = "stopped", // stopped, starting, running, paused, stopping, error, saving, syncing
    val lastError: String? = null,
    val totalUptimeSeconds: Long = 0,
    val bootCount: Int = 0,
    val lastBootAt: Long? = null,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "iso_downloads")
data class IsoDownload(
    @PrimaryKey val id: String,
    val catalogId: String,
    val isoName: String,
    val isoUrl: String,
    val isoVersion: String,
    val isoArchitecture: String,
    val status: String, // pending, downloading, paused, verifying, complete, failed, cancelled
    val totalBytes: Long,
    val downloadedBytes: Long,
    val downloadSpeedBps: Long = 0,
    val startedAt: Long = System.currentTimeMillis(),
    val completedAt: Long? = null,
    val lastError: String? = null,
    val tempFilePath: String = "",
    val finalFilePath: String = ""
)

@Entity(tableName = "vm_snapshots")
data class VmSnapshot(
    @PrimaryKey val id: String,
    val vmProfileId: String,
    val name: String,
    val description: String,
    val snapshotType: String = "full", // full, incremental
    val fileSizeBytes: Long = 0,
    val status: String = "ready", // creating, ready, syncing, synced, failed, deleting
    val isCloudSynced: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "audit_logs")
data class AuditLog(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val timestamp: Long = System.currentTimeMillis(),
    val vmId: String? = null,
    val action: String,
    val message: String,
    val level: String = "INFO" // INFO, WARNING, ERROR
)

@Dao
interface UserProfileDao {
    @Query("SELECT * FROM user_profiles WHERE id = 'current_user' LIMIT 1")
    fun getUserProfileFlow(): Flow<UserProfile?>

    @Query("SELECT * FROM user_profiles WHERE id = 'current_user' LIMIT 1")
    suspend fun getUserProfile(): UserProfile?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdateProfile(profile: UserProfile)

    @Update
    suspend fun updateProfile(profile: UserProfile)
}

@Dao
interface VmProfileDao {
    @Query("SELECT * FROM vm_profiles ORDER BY createdAt DESC")
    fun getAllVmsFlow(): Flow<List<VmProfile>>

    @Query("SELECT * FROM vm_profiles WHERE id = :id LIMIT 1")
    fun getVmFlow(id: String): Flow<VmProfile?>

    @Query("SELECT * FROM vm_profiles WHERE id = :id LIMIT 1")
    suspend fun getVm(id: String): VmProfile?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertVm(vm: VmProfile)

    @Update
    suspend fun updateVm(vm: VmProfile)

    @Query("DELETE FROM vm_profiles WHERE id = :id")
    suspend fun deleteVm(id: String)
}

@Dao
interface IsoDownloadDao {
    @Query("SELECT * FROM iso_downloads ORDER BY startedAt DESC")
    fun getAllDownloadsFlow(): Flow<List<IsoDownload>>

    @Query("SELECT * FROM iso_downloads WHERE id = :id LIMIT 1")
    suspend fun getDownload(id: String): IsoDownload?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDownload(download: IsoDownload)

    @Update
    suspend fun updateDownload(download: IsoDownload)

    @Query("DELETE FROM iso_downloads WHERE id = :id")
    suspend fun deleteDownload(id: String)
}

@Dao
interface VmSnapshotDao {
    @Query("SELECT * FROM vm_snapshots WHERE vmProfileId = :vmId ORDER BY createdAt DESC")
    fun getSnapshotsForVmFlow(vmId: String): Flow<List<VmSnapshot>>

    @Query("SELECT * FROM vm_snapshots ORDER BY createdAt DESC")
    fun getAllSnapshotsFlow(): Flow<List<VmSnapshot>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSnapshot(snapshot: VmSnapshot)

    @Query("DELETE FROM vm_snapshots WHERE id = :snapshotId")
    suspend fun deleteSnapshot(snapshotId: String)
}

@Dao
interface AuditLogDao {
    @Query("SELECT * FROM audit_logs ORDER BY timestamp DESC")
    fun getAllLogsFlow(): Flow<List<AuditLog>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLog(log: AuditLog)
}

@Database(
    entities = [
        UserProfile::class,
        VmProfile::class,
        IsoDownload::class,
        VmSnapshot::class,
        AuditLog::class
    ],
    version = 1,
    exportSchema = false
)
abstract class DroidHostDatabase : RoomDatabase() {
    abstract fun userProfileDao(): UserProfileDao
    abstract fun vmProfileDao(): VmProfileDao
    abstract fun isoDownloadDao(): IsoDownloadDao
    abstract fun vmSnapshotDao(): VmSnapshotDao
    abstract fun auditLogDao(): AuditLogDao

    companion object {
        @Volatile
        private var INSTANCE: DroidHostDatabase? = null

        fun getDatabase(context: Context): DroidHostDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    DroidHostDatabase::class.java,
                    "droidhost_database"
                )
                .fallbackToDestructiveMigration() // safe for early prototype
                .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
