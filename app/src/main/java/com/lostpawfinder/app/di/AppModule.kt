package com.lostpawfinder.app.di

import android.content.Context
import androidx.room.Room
import com.lostpawfinder.app.data.local.AbuseReportDao
import com.lostpawfinder.app.data.local.ConversationDao
import com.lostpawfinder.app.data.local.LostPawDatabase
import com.lostpawfinder.app.data.local.NotificationDao
import com.lostpawfinder.app.data.local.PetReportDao
import com.lostpawfinder.app.data.local.PhotoMatchDao
import com.lostpawfinder.app.data.local.SessionStore
import com.lostpawfinder.app.data.local.SavedAlertDao
import com.lostpawfinder.app.data.local.SightingDao
import com.lostpawfinder.app.data.local.UserDao
import com.lostpawfinder.app.data.matching.PhotoMatchingEngine
import com.lostpawfinder.app.data.media.PetMediaStore
import com.lostpawfinder.app.location.LocationHelper
import com.lostpawfinder.app.notifications.NotificationHelper
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): LostPawDatabase =
        Room.databaseBuilder(context, LostPawDatabase::class.java, "lostpawfinder.db")
            .fallbackToDestructiveMigration()
            .build()

    @Provides fun provideUserDao(db: LostPawDatabase): UserDao = db.userDao()
    @Provides fun providePetReportDao(db: LostPawDatabase): PetReportDao = db.petReportDao()
    @Provides fun provideNotificationDao(db: LostPawDatabase): NotificationDao = db.notificationDao()
    @Provides fun providePhotoMatchDao(db: LostPawDatabase): PhotoMatchDao = db.photoMatchDao()
    @Provides fun provideSightingDao(db: LostPawDatabase): SightingDao = db.sightingDao()
    @Provides fun provideConversationDao(db: LostPawDatabase): ConversationDao = db.conversationDao()
    @Provides fun provideAbuseReportDao(db: LostPawDatabase): AbuseReportDao = db.abuseReportDao()
    @Provides fun provideSavedAlertDao(db: LostPawDatabase): SavedAlertDao = db.savedAlertDao()

    @Provides
    @Singleton
    fun provideSessionStore(@ApplicationContext context: Context): SessionStore =
        SessionStore(context)

    @Provides
    @Singleton
    fun provideNotificationHelper(@ApplicationContext context: Context): NotificationHelper =
        NotificationHelper(context)

    @Provides
    @Singleton
    fun provideMediaStore(@ApplicationContext context: Context): PetMediaStore =
        PetMediaStore(context)

    @Provides
    @Singleton
    fun providePhotoMatchingEngine(): PhotoMatchingEngine = PhotoMatchingEngine()

    @Provides
    @Singleton
    fun provideLocationHelper(@ApplicationContext context: Context): LocationHelper =
        LocationHelper(context)
}
