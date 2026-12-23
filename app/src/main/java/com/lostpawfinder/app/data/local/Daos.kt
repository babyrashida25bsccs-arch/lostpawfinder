package com.lostpawfinder.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface UserDao {
    @Query("SELECT * FROM users WHERE id = :id LIMIT 1")
    fun observeUser(id: String): Flow<UserEntity?>

    @Query("SELECT * FROM users WHERE id = :id LIMIT 1")
    suspend fun getUser(id: String): UserEntity?

    @Query("SELECT * FROM users WHERE LOWER(email) = LOWER(:email) LIMIT 1")
    suspend fun getByEmail(email: String): UserEntity?

    @Query("SELECT COUNT(*) FROM users")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(user: UserEntity)

    @Query("DELETE FROM users WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface PetReportDao {
    @Query("SELECT * FROM pet_reports ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<PetReportEntity>>

    @Query("SELECT * FROM pet_reports WHERE id = :id LIMIT 1")
    fun observeById(id: String): Flow<PetReportEntity?>

    @Query("SELECT * FROM pet_reports WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): PetReportEntity?

    @Query("SELECT * FROM pet_reports ORDER BY createdAt DESC")
    suspend fun getAll(): List<PetReportEntity>

    @Query("SELECT * FROM pet_reports WHERE reportType = :type AND status = 'ACTIVE'")
    suspend fun getActiveByType(type: String): List<PetReportEntity>

    @Query("SELECT * FROM pet_reports WHERE ownerId = :ownerId ORDER BY createdAt DESC")
    fun observeByOwner(ownerId: String): Flow<List<PetReportEntity>>

    @Query("SELECT * FROM pet_reports WHERE ownerId = :ownerId ORDER BY createdAt DESC")
    suspend fun getByOwner(ownerId: String): List<PetReportEntity>

    @Query("SELECT COUNT(*) FROM pet_reports")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(report: PetReportEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(reports: List<PetReportEntity>)

    @Query("UPDATE pet_reports SET status = :status, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updateStatus(id: String, status: String, updatedAt: Long)

    @Query("DELETE FROM pet_reports WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM pet_reports WHERE isSample = 1")
    suspend fun deleteSamples()
}

@Dao
interface NotificationDao {
    @Query("SELECT * FROM notifications ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<AlertNotificationEntity>>

    @Query("SELECT COUNT(*) FROM notifications WHERE isRead = 0")
    fun observeUnreadCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIgnore(alert: AlertNotificationEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAllIgnore(alerts: List<AlertNotificationEntity>)

    @Query("UPDATE notifications SET isRead = 1 WHERE id = :id")
    suspend fun markRead(id: String)

    @Query("UPDATE notifications SET isRead = 1")
    suspend fun markAllRead()

    @Query("DELETE FROM notifications WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM notifications WHERE isRead = 1")
    suspend fun deleteRead()

    @Query("DELETE FROM notifications")
    suspend fun deleteAll()
}

@Dao
interface PhotoMatchDao {
    @Query("SELECT * FROM photo_matches ORDER BY similarityScore DESC, createdAt DESC")
    fun observeAll(): Flow<List<PhotoMatchEntity>>

    @Query("SELECT * FROM photo_matches WHERE id = :id LIMIT 1")
    fun observeById(id: String): Flow<PhotoMatchEntity?>

    @Query(
        "SELECT * FROM photo_matches " +
            "WHERE missingReportId = :reportId OR foundReportId = :reportId " +
            "ORDER BY similarityScore DESC"
    )
    fun observeForReport(reportId: String): Flow<List<PhotoMatchEntity>>

    @Query(
        "SELECT * FROM photo_matches " +
            "WHERE missingReportId = :missingId AND foundReportId = :foundId LIMIT 1"
    )
    suspend fun getPair(missingId: String, foundId: String): PhotoMatchEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(match: PhotoMatchEntity)

    @Query("UPDATE photo_matches SET status = :status WHERE id = :id")
    suspend fun updateStatus(id: String, status: String)

    @Query("DELETE FROM photo_matches WHERE missingReportId = :reportId OR foundReportId = :reportId")
    suspend fun deleteForReport(reportId: String)
}

@Dao
interface SightingDao {
    @Query("SELECT * FROM sightings WHERE reportId = :reportId ORDER BY createdAt DESC")
    fun observeForReport(reportId: String): Flow<List<SightingEntity>>

    @Query("SELECT COUNT(*) FROM sightings WHERE reporterId = :userId")
    fun observeCountByReporter(userId: String): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(sighting: SightingEntity)

    @Query("DELETE FROM sightings WHERE reportId = :reportId")
    suspend fun deleteForReport(reportId: String)
}

@Dao
interface ConversationDao {
    @Query("SELECT * FROM conversations ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<ConversationEntity>>

    @Query("SELECT * FROM conversations WHERE id = :id LIMIT 1")
    fun observeById(id: String): Flow<ConversationEntity?>

    @Query("SELECT * FROM conversations WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): ConversationEntity?

    @Query("SELECT * FROM conversations WHERE reportId = :reportId LIMIT 1")
    suspend fun getByReportId(reportId: String): ConversationEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(conversation: ConversationEntity)

    @Update
    suspend fun update(conversation: ConversationEntity)

    @Query("DELETE FROM conversations WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("SELECT * FROM messages WHERE conversationId = :conversationId ORDER BY createdAt ASC")
    fun observeMessages(conversationId: String): Flow<List<MessageEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(message: MessageEntity)

    @Query("DELETE FROM messages WHERE conversationId = :conversationId")
    suspend fun deleteMessagesFor(conversationId: String)
}

@Dao
interface SavedAlertDao {
    @Query("SELECT * FROM saved_alerts WHERE userId = :userId ORDER BY createdAt DESC")
    fun observeSavedIds(userId: String): Flow<List<SavedAlertEntity>>

    @Query("SELECT * FROM saved_alerts WHERE userId = :userId AND reportId = :reportId LIMIT 1")
    suspend fun getSaved(userId: String, reportId: String): SavedAlertEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(saved: SavedAlertEntity)

    @Query("DELETE FROM saved_alerts WHERE userId = :userId AND reportId = :reportId")
    suspend fun delete(userId: String, reportId: String)

    @Query("DELETE FROM saved_alerts WHERE userId = :userId")
    suspend fun deleteAllForUser(userId: String)

    @Query("DELETE FROM saved_alerts WHERE reportId = :reportId")
    suspend fun deleteForReport(reportId: String)
}

@Dao
interface AbuseReportDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(report: AbuseReportEntity)

    @Query("SELECT COUNT(*) FROM abuse_reports WHERE targetReportId = :reportId")
    suspend fun countForReport(reportId: String): Int
}
