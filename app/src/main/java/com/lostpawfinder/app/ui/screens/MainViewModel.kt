package com.lostpawfinder.app.ui.screens

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lostpawfinder.app.BuildConfig
import com.lostpawfinder.app.data.local.AlertNotificationEntity
import com.lostpawfinder.app.data.local.ConversationEntity
import com.lostpawfinder.app.data.local.NotificationPrefs
import com.lostpawfinder.app.data.local.PetReportEntity
import com.lostpawfinder.app.data.local.PhotoMatchEntity
import com.lostpawfinder.app.data.local.ThemeMode
import com.lostpawfinder.app.data.local.UserEntity
import com.lostpawfinder.app.data.repository.LostPawRepository
import com.lostpawfinder.app.data.repository.SubmitReportInput
import com.lostpawfinder.app.data.repository.SubmitReportResult
import com.lostpawfinder.app.location.GeoPoint
import com.lostpawfinder.app.location.LocationHelper
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class MainViewModel @Inject constructor(
    val repository: LostPawRepository,
    val locationHelper: LocationHelper
) : ViewModel() {

    val currentUser: StateFlow<UserEntity?> =
        repository.currentUser.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
    val activeUserId: StateFlow<String?> =
        repository.activeUserId.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), repository.activeUserId.value)
    val reports: StateFlow<List<PetReportEntity>> =
        repository.allReports.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val notifications: StateFlow<List<AlertNotificationEntity>> =
        repository.allNotifications.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val unreadCount: StateFlow<Int> =
        repository.unreadAlertsCount.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)
    val matches: StateFlow<List<PhotoMatchEntity>> =
        repository.allMatches.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val conversations: StateFlow<List<ConversationEntity>> =
        repository.allConversations.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val savedIds: StateFlow<Set<String>> =
        repository.savedReportIds.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())
    val themeMode: StateFlow<ThemeMode> =
        repository.themeMode.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ThemeMode.SYSTEM)
    val notificationPrefs: StateFlow<NotificationPrefs> =
        repository.notificationPrefs.stateIn(
            viewModelScope, SharingStarted.WhileSubscribed(5_000), NotificationPrefs()
        )

    val isMapsConfigured: Boolean = BuildConfig.MAPS_API_KEY.isNotBlank()
    val isFirebaseConfigured: Boolean get() = repository.isFirebaseConfigured()

    fun observeReport(reportId: String): Flow<PetReportEntity?> = repository.observeReport(reportId)
    fun observeMatchesForReport(reportId: String): Flow<List<PhotoMatchEntity>> =
        repository.observeMatchesForReport(reportId)
    fun observeMatch(matchId: String): Flow<PhotoMatchEntity?> = repository.observeMatch(matchId)
    fun observeSightings(reportId: String) = repository.observeSightings(reportId)
    fun observeConversation(id: String) = repository.observeConversation(id)
    fun observeMessages(conversationId: String) = repository.observeMessages(conversationId)
    fun observeMyReports(ownerId: String) = repository.observeMyReports(ownerId)
    fun observeSightingsCount(userId: String) = repository.observeSightingsCount(userId)

    fun hasSeenOnboarding(): Boolean = repository.hasSeenOnboarding
    fun setOnboardingSeen() = repository.setOnboardingSeen()

    suspend fun login(email: String, password: String): Result<UserEntity> = repository.login(email, password)
    suspend fun register(name: String, email: String, phone: String, password: String): Result<UserEntity> =
        repository.register(name, email, phone, password)
    suspend fun resetPassword(email: String, newPassword: String): Result<Unit> =
        repository.resetPassword(email, newPassword)
    suspend fun sendFirebaseReset(email: String): Result<Unit> = repository.sendFirebasePasswordReset(email)

    suspend fun continueAsGuest() = repository.continueAsCommunityGuest()

    fun signOut() {
        repository.signOut()
    }

    suspend fun submitReport(input: SubmitReportInput): Result<SubmitReportResult> =
        repository.submitReport(input)

    suspend fun scanMatches(): Int = repository.scanAllActiveMatches(postNotification = true)
    suspend fun updateMatchStatus(matchId: String, status: String) =
        repository.updateMatchStatus(matchId, status)
    suspend fun updateReportStatus(reportId: String, status: String) =
        repository.updateReportStatus(reportId, status)
    suspend fun deleteReport(reportId: String) = repository.deleteReport(reportId)
    suspend fun addSighting(
        reportId: String, locationLabel: String, lat: Double, lon: Double, note: String
    ): Result<Unit> = repository.addSighting(reportId, locationLabel, lat, lon, note)

    suspend fun getOrCreateConversation(report: PetReportEntity): String =
        repository.getOrCreateConversation(report)
    suspend fun sendMessage(conversationId: String, text: String) =
        repository.sendMessage(conversationId, text)
    suspend fun deleteConversation(conversationId: String) =
        repository.deleteConversation(conversationId)

    suspend fun markAlertRead(id: String) = repository.markAlertRead(id)
    suspend fun markAllAlertsRead() = repository.markAllAlertsRead()
    suspend fun deleteAlert(id: String) = repository.deleteAlert(id)
    suspend fun clearReadAlerts() = repository.clearReadAlerts()

    suspend fun reportAbuse(reportId: String, reason: String) = repository.reportAbuse(reportId, reason)
    suspend fun toggleSaved(reportId: String): Result<Boolean> = repository.toggleSaved(reportId)

    suspend fun updateProfile(
        name: String, email: String, phone: String, locationLabel: String,
        latitude: Double, longitude: Double, alertRadiusKm: Int
    ): Result<UserEntity> = repository.updateProfile(
        name, email, phone, locationLabel, latitude, longitude, alertRadiusKm
    )

    suspend fun setProfilePhoto(uri: Uri): Result<Unit> = repository.setProfilePhoto(uri)
    suspend fun updateAlertRadius(radiusKm: Int) = repository.updateAlertRadius(radiusKm)
    suspend fun deleteAccount(): Result<Unit> = repository.deleteAccount()
    suspend fun resetSampleData() = repository.resetSampleData()

    fun setThemeMode(mode: ThemeMode) = repository.setThemeMode(mode)
    fun updateNotificationPrefs(prefs: NotificationPrefs) = repository.updateNotificationPrefs(prefs)

    suspend fun currentLocation(): GeoPoint? = locationHelper.getCurrentLocation()
    fun hasLocationPermission(): Boolean = locationHelper.hasLocationPermission()

    fun launch(block: suspend () -> Unit) {
        viewModelScope.launch { block() }
    }
}
