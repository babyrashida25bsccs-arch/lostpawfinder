package com.lostpawfinder.app.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

object ReportType {
    const val MISSING = "MISSING"
    const val FOUND = "FOUND"
}

object ReportStatus {
    const val ACTIVE = "ACTIVE"
    const val REUNITED = "REUNITED"
    const val CLOSED = "CLOSED"
}

object AlertType {
    const val NEARBY_MISSING = "NEARBY_MISSING"
    const val NEARBY_FOUND = "NEARBY_FOUND"
    const val PHOTO_MATCH = "PHOTO_MATCH"
    const val SIGHTING = "SIGHTING"
    const val MESSAGE = "MESSAGE"
    const val STATUS = "STATUS"
}

object MatchStatus {
    const val SUGGESTED = "SUGGESTED"
    const val CONFIRMED_BY_USERS = "CONFIRMED_BY_USERS"
    const val REJECTED = "REJECTED"
}

@Entity(
    tableName = "users",
    indices = [Index(value = ["email"], unique = true)]
)
data class UserEntity(
    @PrimaryKey val id: String,
    val name: String,
    val email: String,
    val passwordHash: String,
    val phone: String,
    val locationLabel: String,
    val latitude: Double,
    val longitude: Double,
    val alertRadiusKm: Int = 15,
    val profilePhotoPath: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "pet_reports",
    indices = [Index("reportType"), Index("status"), Index("ownerId")]
)
data class PetReportEntity(
    @PrimaryKey val id: String,
    val ownerId: String,
    val reportType: String,
    val petName: String,
    val animalType: String,
    val breed: String,
    val age: String,
    val colour: String,
    val markings: String,
    val identifyingFeatures: String,
    val description: String,
    val photoPath: String,
    val latitude: Double,
    val longitude: Double,
    val locationLabel: String,
    val eventDateLabel: String,
    val status: String = ReportStatus.ACTIVE,
    val contactName: String,
    val contactPhone: String,
    val contactEmail: String,
    val isSample: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "notifications",
    indices = [Index("isRead"), Index("reportId")]
)
data class AlertNotificationEntity(
    @PrimaryKey val id: String,
    val reportId: String,
    val matchId: String? = null,
    val conversationId: String? = null,
    val type: String,
    val title: String,
    val message: String,
    val isRead: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "photo_matches",
    indices = [Index(value = ["missingReportId", "foundReportId"], unique = true)]
)
data class PhotoMatchEntity(
    @PrimaryKey val id: String,
    val missingReportId: String,
    val foundReportId: String,
    val similarityScore: Float,
    val colourScore: Float,
    val textureScore: Float,
    val structureScore: Float,
    val metadataScore: Float,
    val status: String = MatchStatus.SUGGESTED,
    val explanation: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "sightings",
    indices = [Index("reportId")]
)
data class SightingEntity(
    @PrimaryKey val id: String,
    val reportId: String,
    val reporterId: String,
    val reporterName: String,
    val locationLabel: String,
    val latitude: Double,
    val longitude: Double,
    val note: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "conversations")
data class ConversationEntity(
    @PrimaryKey val id: String,
    val reportId: String,
    val reportTitle: String,
    val otherPartyName: String,
    val otherPartyPhone: String,
    val lastMessage: String,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "messages",
    indices = [Index("conversationId")]
)
data class MessageEntity(
    @PrimaryKey val id: String,
    val conversationId: String,
    val senderId: String,
    val senderName: String,
    val text: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "saved_alerts",
    indices = [Index(value = ["userId", "reportId"], unique = true)]
)
data class SavedAlertEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val reportId: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "abuse_reports")
data class AbuseReportEntity(
    @PrimaryKey val id: String,
    val reporterId: String,
    val targetReportId: String,
    val reason: String,
    val createdAt: Long = System.currentTimeMillis()
)
