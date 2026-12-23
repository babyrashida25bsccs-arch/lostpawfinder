package com.lostpawfinder.app.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [
        UserEntity::class,
        PetReportEntity::class,
        AlertNotificationEntity::class,
        PhotoMatchEntity::class,
        SightingEntity::class,
        ConversationEntity::class,
        MessageEntity::class,
        AbuseReportEntity::class,
        SavedAlertEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class LostPawDatabase : RoomDatabase() {
    abstract fun userDao(): UserDao
    abstract fun petReportDao(): PetReportDao
    abstract fun notificationDao(): NotificationDao
    abstract fun photoMatchDao(): PhotoMatchDao
    abstract fun sightingDao(): SightingDao
    abstract fun conversationDao(): ConversationDao
    abstract fun abuseReportDao(): AbuseReportDao
    abstract fun savedAlertDao(): SavedAlertDao
}
