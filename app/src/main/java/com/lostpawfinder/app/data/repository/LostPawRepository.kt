package com.lostpawfinder.app.data.repository

import android.net.Uri
import com.lostpawfinder.app.data.local.AbuseReportDao
import com.lostpawfinder.app.data.local.AbuseReportEntity
import com.lostpawfinder.app.data.local.AlertNotificationEntity
import com.lostpawfinder.app.data.local.AlertType
import com.lostpawfinder.app.data.local.ConversationDao
import com.lostpawfinder.app.data.local.ConversationEntity
import com.lostpawfinder.app.data.local.MatchStatus
import com.lostpawfinder.app.data.local.MessageEntity
import com.lostpawfinder.app.data.local.NotificationDao
import com.lostpawfinder.app.data.local.NotificationPrefs
import com.lostpawfinder.app.data.local.PetReportDao
import com.lostpawfinder.app.data.local.PetReportEntity
import com.lostpawfinder.app.data.local.PhotoMatchDao
import com.lostpawfinder.app.data.local.PhotoMatchEntity
import com.lostpawfinder.app.data.local.ReportStatus
import com.lostpawfinder.app.data.local.ReportType
import com.lostpawfinder.app.data.local.SavedAlertDao
import com.lostpawfinder.app.data.local.SavedAlertEntity
import com.lostpawfinder.app.data.local.SessionStore
import com.lostpawfinder.app.data.local.SightingDao
import com.lostpawfinder.app.data.local.SightingEntity
import com.lostpawfinder.app.data.local.ThemeMode
import com.lostpawfinder.app.data.local.UserDao
import com.lostpawfinder.app.data.local.UserEntity
import com.lostpawfinder.app.data.firebase.FirebaseGateway
import com.lostpawfinder.app.data.matching.PhotoMatchingEngine
import com.lostpawfinder.app.data.media.PetMediaStore
import com.lostpawfinder.app.notifications.NotificationHelper
import com.lostpawfinder.app.util.GeoUtils
import com.lostpawfinder.app.util.PasswordHasher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.util.Locale
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

data class SubmitReportInput(
    val reportType: String,
    val petName: String,
    val animalType: String,
    val breed: String,
    val age: String,
    val colour: String,
    val markings: String,
    val identifyingFeatures: String,
    val description: String,
    val photoUri: Uri?,
    val locationLabel: String,
    val latitude: Double,
    val longitude: Double,
    val eventDateLabel: String,
    val contactName: String,
    val contactPhone: String,
    val contactEmail: String
)

data class SubmitReportResult(
    val reportId: String,
    val matchesFound: Int,
    val alertSent: Boolean
)

@OptIn(ExperimentalCoroutinesApi::class)
@Singleton
class LostPawRepository @Inject constructor(
    private val userDao: UserDao,
    private val petReportDao: PetReportDao,
    private val notificationDao: NotificationDao,
    private val photoMatchDao: PhotoMatchDao,
    private val sightingDao: SightingDao,
    private val conversationDao: ConversationDao,
    private val abuseReportDao: AbuseReportDao,
    private val savedAlertDao: SavedAlertDao,
    private val firebaseGateway: FirebaseGateway,
    private val mediaStore: PetMediaStore,
    private val matchingEngine: PhotoMatchingEngine,
    private val notificationHelper: NotificationHelper,
    private val sessionStore: SessionStore,
    private val seeder: SampleDataSeeder
) {
    val activeUserId: StateFlow<String?> = sessionStore.activeUserId
    val themeMode: StateFlow<ThemeMode> = sessionStore.themeMode
    val notificationPrefs: StateFlow<NotificationPrefs> = sessionStore.notificationPrefs

    val currentUser: Flow<UserEntity?> = sessionStore.activeUserId.flatMapLatest { id ->
        if (id.isNullOrBlank()) flowOf(null) else userDao.observeUser(id)
    }

    val allReports: Flow<List<PetReportEntity>> = petReportDao.observeAll()
    val allNotifications: Flow<List<AlertNotificationEntity>> = notificationDao.observeAll()
    val unreadAlertsCount: Flow<Int> = notificationDao.observeUnreadCount()
    val allMatches: Flow<List<PhotoMatchEntity>> = photoMatchDao.observeAll()
    val allConversations: Flow<List<ConversationEntity>> = conversationDao.observeAll()

    val savedReportIds: Flow<Set<String>> = sessionStore.activeUserId.flatMapLatest { id ->
        if (id.isNullOrBlank()) flowOf(emptySet())
        else savedAlertDao.observeSavedIds(id).map { list -> list.map { it.reportId }.toSet() }
    }

    val hasSeenOnboarding: Boolean get() = sessionStore.hasSeenOnboarding

    fun setOnboardingSeen() {
        sessionStore.hasSeenOnboarding = true
    }

    fun isFirebaseConfigured(): Boolean = firebaseGateway.isConfigured()
    fun firebaseStatusMessage(): String = firebaseGateway.statusMessage()

    fun observeReport(reportId: String): Flow<PetReportEntity?> = petReportDao.observeById(reportId)
    fun observeMyReports(ownerId: String): Flow<List<PetReportEntity>> = petReportDao.observeByOwner(ownerId)
    fun observeMatchesForReport(reportId: String): Flow<List<PhotoMatchEntity>> = photoMatchDao.observeForReport(reportId)
    fun observeMatch(matchId: String): Flow<PhotoMatchEntity?> = photoMatchDao.observeById(matchId)
    fun observeSightings(reportId: String): Flow<List<SightingEntity>> = sightingDao.observeForReport(reportId)
    fun observeSightingsCount(userId: String): Flow<Int> = sightingDao.observeCountByReporter(userId)
    fun observeConversation(id: String): Flow<ConversationEntity?> = conversationDao.observeById(id)
    fun observeMessages(conversationId: String): Flow<List<MessageEntity>> = conversationDao.observeMessages(conversationId)

    suspend fun initialize() = withContext(Dispatchers.IO) {
        seeder.ensureSeeded(force = false)
        // Compute initial genuine on-device matches for active seeded reports once.
        val existingMatches = photoMatchDao.getPair("sample_missing_milo", "sample_found_golden")
        if (existingMatches == null) {
            scanAllActiveMatches(postNotification = false)
        }
    }

    suspend fun resetSampleData() = withContext(Dispatchers.IO) {
        seeder.ensureSeeded(force = true)
        scanAllActiveMatches(postNotification = false)
    }

    suspend fun getCurrentUserSnapshot(): UserEntity? = withContext(Dispatchers.IO) {
        val id = sessionStore.activeUserId.value ?: SessionStore.DEFAULT_USER_ID
        userDao.getUser(id)
    }

    suspend fun getReportSnapshot(reportId: String): PetReportEntity? = withContext(Dispatchers.IO) {
        petReportDao.getById(reportId)
    }

    fun setThemeMode(mode: ThemeMode) = sessionStore.setThemeMode(mode)

    fun updateNotificationPrefs(prefs: NotificationPrefs) = sessionStore.updateNotificationPrefs(prefs)

    // --- Authentication (local salted SHA-256) ---

    suspend fun login(email: String, password: String): Result<UserEntity> = withContext(Dispatchers.IO) {
        val cleanEmail = email.trim().lowercase(Locale.ROOT)
        if (cleanEmail.isBlank() || password.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("Enter both email and password."))
        }
        val user = userDao.getByEmail(cleanEmail)
            ?: return@withContext Result.failure(IllegalArgumentException("No account found for that email."))
        if (!PasswordHasher.verify(password, user.passwordHash)) {
            return@withContext Result.failure(IllegalArgumentException("Incorrect password."))
        }
        sessionStore.setActiveUser(user.id)
        Result.success(user)
    }

    suspend fun register(name: String, email: String, phone: String, password: String): Result<UserEntity> =
        withContext(Dispatchers.IO) {
            val cleanName = name.trim()
            val cleanEmail = email.trim().lowercase(Locale.ROOT)
            if (cleanName.length < 2) return@withContext Result.failure(IllegalArgumentException("Please enter your name."))
            if (!cleanEmail.contains("@")) return@withContext Result.failure(IllegalArgumentException("Enter a valid email address."))
            if (password.length < 6) return@withContext Result.failure(IllegalArgumentException("Password must be at least 6 characters."))
            if (userDao.getByEmail(cleanEmail) != null) {
                return@withContext Result.failure(IllegalArgumentException("An account with this email already exists."))
            }
            val salt = PasswordHasher.generateSalt()
            val user = UserEntity(
                id = "user_${UUID.randomUUID()}",
                name = cleanName,
                email = cleanEmail,
                passwordHash = PasswordHasher.hash(password, salt),
                phone = phone.trim(),
                locationLabel = "Central Park Area",
                latitude = 40.785091,
                longitude = -73.968285,
                alertRadiusKm = 15
            )
            userDao.upsert(user)
            sessionStore.setActiveUser(user.id)
            runCatching { firebaseGateway.syncUser(user) }
            Result.success(user)
        }

    suspend fun resetPassword(email: String, newPassword: String): Result<Unit> = withContext(Dispatchers.IO) {
        val cleanEmail = email.trim().lowercase(Locale.ROOT)
        if (newPassword.length < 6) {
            return@withContext Result.failure(IllegalArgumentException("New password must be at least 6 characters."))
        }
        val existing = userDao.getByEmail(cleanEmail)
            ?: return@withContext Result.failure(IllegalArgumentException("No local account found for that email."))
        val salt = PasswordHasher.generateSalt()
        userDao.upsert(existing.copy(passwordHash = PasswordHasher.hash(newPassword, salt)))
        Result.success(Unit)
    }

    fun signOut() {
        sessionStore.setActiveUser(null)
    }

    suspend fun continueAsCommunityGuest() = withContext(Dispatchers.IO) {
        seeder.ensureSeeded(force = false)
        sessionStore.setActiveUser(SessionStore.DEFAULT_USER_ID)
    }

    suspend fun updateProfile(
        name: String,
        email: String,
        phone: String,
        locationLabel: String,
        latitude: Double,
        longitude: Double,
        alertRadiusKm: Int
    ): Result<UserEntity> = withContext(Dispatchers.IO) {
        val existing = getCurrentUserSnapshot()
            ?: return@withContext Result.failure(IllegalStateException("Please sign in first."))
        if (name.trim().length < 2) {
            return@withContext Result.failure(IllegalArgumentException("Name must be at least 2 characters."))
        }
        if (!GeoUtils.isValidCoordinate(latitude, longitude)) {
            return@withContext Result.failure(IllegalArgumentException("Enter valid latitude/longitude values."))
        }
        val updated = existing.copy(
            name = name.trim(),
            email = email.trim(),
            phone = phone.trim(),
            locationLabel = locationLabel.trim().ifBlank { existing.locationLabel },
            latitude = latitude,
            longitude = longitude,
            alertRadiusKm = alertRadiusKm.coerceIn(1, 100)
        )
        userDao.upsert(updated)
        Result.success(updated)
    }

    suspend fun updateAlertRadius(radiusKm: Int) = withContext(Dispatchers.IO) {
        val user = getCurrentUserSnapshot() ?: return@withContext
        userDao.upsert(user.copy(alertRadiusKm = radiusKm.coerceIn(1, 100)))
    }

    suspend fun setProfilePhoto(photoUri: Uri): Result<Unit> = withContext(Dispatchers.IO) {
        val user = getCurrentUserSnapshot()
            ?: return@withContext Result.failure(IllegalStateException("Please sign in first."))
        val path = mediaStore.copyFromUri(photoUri)
            ?: return@withContext Result.failure(IllegalArgumentException("Could not read that photo."))
        userDao.upsert(user.copy(profilePhotoPath = path))
        Result.success(Unit)
    }

    suspend fun toggleSaved(reportId: String): Result<Boolean> = withContext(Dispatchers.IO) {
        val userId = sessionStore.activeUserId.value ?: SessionStore.DEFAULT_USER_ID
        val existing = savedAlertDao.getSaved(userId, reportId)
        val nowSaved = existing == null
        if (nowSaved) {
            savedAlertDao.insert(
                SavedAlertEntity(id = "${userId}_$reportId", userId = userId, reportId = reportId)
            )
        } else {
            savedAlertDao.delete(userId, reportId)
        }
        runCatching { firebaseGateway.syncSaved(userId, reportId, nowSaved) }
        Result.success(nowSaved)
    }

    suspend fun deleteAccount(): Result<Unit> = withContext(Dispatchers.IO) {
        val user = getCurrentUserSnapshot()
            ?: return@withContext Result.failure(IllegalStateException("No signed-in account to delete."))
        // Remove the user's own reports (plus their matches/sightings) so no
        // orphaned content is left behind, then the account itself.
        for (report in petReportDao.getByOwner(user.id)) {
            photoMatchDao.deleteForReport(report.id)
            sightingDao.deleteForReport(report.id)
            savedAlertDao.deleteForReport(report.id)
            petReportDao.deleteById(report.id)
        }
        savedAlertDao.deleteAllForUser(user.id)
        userDao.deleteById(user.id)
        sessionStore.setActiveUser(null)
        Result.success(Unit)
    }

    suspend fun sendFirebasePasswordReset(email: String): Result<Unit> {
        val configured = firebaseGateway.isConfigured()
        if (!configured) return Result.failure(IllegalStateException("Firebase is not configured."))
        return firebaseGateway.sendPasswordResetEmail(email)
    }

    // --- Reports ---

    suspend fun submitReport(input: SubmitReportInput): Result<SubmitReportResult> = withContext(Dispatchers.IO) {
        if (input.animalType.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("Select an animal type."))
        }
        if (input.colour.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("Enter the pet's colour."))
        }
        if (input.locationLabel.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("Provide the last-seen or found location."))
        }
        if (input.contactPhone.isBlank() && input.contactEmail.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("Provide a contact phone or email."))
        }
        if (!GeoUtils.isValidCoordinate(input.latitude, input.longitude)) {
            return@withContext Result.failure(IllegalArgumentException("Coordinates are out of valid range."))
        }

        val owner = getCurrentUserSnapshot()
        val ownerId = owner?.id ?: SessionStore.DEFAULT_USER_ID
        val storedPhotoPath = input.photoUri?.let { mediaStore.copyFromUri(it) } ?: ""

        val reportId = "rep_${UUID.randomUUID()}"
        val now = System.currentTimeMillis()
        val finalName = input.petName.trim().ifBlank {
            if (input.reportType == ReportType.FOUND) "Unknown ${input.animalType}" else "Unnamed ${input.animalType}"
        }
        val report = PetReportEntity(
            id = reportId,
            ownerId = ownerId,
            reportType = input.reportType,
            petName = finalName,
            animalType = input.animalType.trim(),
            breed = input.breed.trim().ifBlank { "Mixed / Unknown" },
            age = input.age.trim().ifBlank { "Unknown" },
            colour = input.colour.trim(),
            markings = input.markings.trim(),
            identifyingFeatures = input.identifyingFeatures.trim(),
            description = input.description.trim(),
            photoPath = storedPhotoPath,
            latitude = input.latitude,
            longitude = input.longitude,
            locationLabel = input.locationLabel.trim(),
            eventDateLabel = input.eventDateLabel.trim().ifBlank { "Just now" },
            status = ReportStatus.ACTIVE,
            contactName = input.contactName.trim().ifBlank { owner?.name ?: "Community Member" },
            contactPhone = input.contactPhone.trim(),
            contactEmail = input.contactEmail.trim(),
            isSample = false,
            createdAt = now,
            updatedAt = now
        )
        petReportDao.upsert(report)

        // Nearby alert fan-out check using Haversine distance
        var alertSent = false
        val prefs = sessionStore.notificationPrefs.value
        val typeAllowed = if (report.reportType == ReportType.MISSING) prefs.nearbyMissing else prefs.nearbyFound
        val distanceKm = if (owner != null) {
            GeoUtils.distanceKm(owner.latitude, owner.longitude, report.latitude, report.longitude)
        } else 0.0
        val radiusKm = owner?.alertRadiusKm ?: 15

        if (typeAllowed && distanceKm <= radiusKm) {
            val alertType = if (report.reportType == ReportType.MISSING) AlertType.NEARBY_MISSING else AlertType.NEARBY_FOUND
            val prefix = if (report.reportType == ReportType.MISSING) "Missing" else "Found"
            val title = "$prefix ${report.animalType.lowercase()}: ${report.petName}"
            val msg = "${GeoUtils.formatDistance(distanceKm)} near ${report.locationLabel}."
            val alert = AlertNotificationEntity(
                id = "nearby_${report.id}",
                reportId = report.id,
                type = alertType,
                title = title,
                message = msg,
                createdAt = now
            )
            notificationDao.insertIgnore(alert)
            notificationHelper.showAlert(report.id.hashCode(), title, msg)
            alertSent = true
        }

        // Real on-device photo matching against opposite-type active reports
        val matchesFound = runMatchesForReport(report)
        // Best-effort Firebase sync (missing_pets/found_pets + Storage photo);
        // a fast no-op when Firebase is not configured.
        runCatching { firebaseGateway.syncReport(report) }
        Result.success(SubmitReportResult(reportId, matchesFound, alertSent))
    }

    private suspend fun runMatchesForReport(report: PetReportEntity): Int {
        val oppositeType = if (report.reportType == ReportType.MISSING) ReportType.FOUND else ReportType.MISSING
        val candidates = petReportDao.getActiveByType(oppositeType)
        val prefs = sessionStore.notificationPrefs.value
        var created = 0
        for (other in candidates) {
            val missing = if (report.reportType == ReportType.MISSING) report else other
            val found = if (report.reportType == ReportType.FOUND) report else other
            val result = matchingEngine.compare(missing, found, mediaStore)
            if (result.overallScore >= PhotoMatchingEngine.MIN_MATCH_THRESHOLD) {
                val existing = photoMatchDao.getPair(missing.id, found.id)
                val matchId = existing?.id ?: "match_${missing.id}_${found.id}"
                val status = existing?.status ?: MatchStatus.SUGGESTED
                photoMatchDao.upsert(
                    PhotoMatchEntity(
                        id = matchId,
                        missingReportId = missing.id,
                        foundReportId = found.id,
                        similarityScore = result.overallScore,
                        colourScore = result.colourScore,
                        textureScore = result.textureScore,
                        structureScore = result.structureScore,
                        metadataScore = result.metadataScore,
                        status = status,
                        explanation = result.explanation,
                        createdAt = System.currentTimeMillis()
                    )
                )
                runCatching {
                    firebaseGateway.syncMatch(photoMatchDao.getPair(missing.id, found.id)!!)
                }
                if (existing == null) {
                    created++
                    if (prefs.photoMatches) {
                        val percent = (result.overallScore * 100).toInt()
                        val title = "Possible match found ($percent%)"
                        val msg = "${missing.petName} may match ${found.petName} (${found.locationLabel})."
                        notificationDao.insertIgnore(
                            AlertNotificationEntity(
                                id = "match_alert_$matchId",
                                reportId = missing.id,
                                matchId = matchId,
                                type = AlertType.PHOTO_MATCH,
                                title = title,
                                message = msg
                            )
                        )
                        notificationHelper.showAlert(matchId.hashCode(), title, msg)
                    }
                }
            }
        }
        return created
    }

    suspend fun scanAllActiveMatches(postNotification: Boolean = true): Int = withContext(Dispatchers.IO) {
        val missingList = petReportDao.getActiveByType(ReportType.MISSING)
        val foundList = petReportDao.getActiveByType(ReportType.FOUND)
        var newOrUpdated = 0
        for (missing in missingList) {
            for (found in foundList) {
                val result = matchingEngine.compare(missing, found, mediaStore)
                if (result.overallScore >= PhotoMatchingEngine.MIN_MATCH_THRESHOLD) {
                    val existing = photoMatchDao.getPair(missing.id, found.id)
                    val matchId = existing?.id ?: "match_${missing.id}_${found.id}"
                    photoMatchDao.upsert(
                        PhotoMatchEntity(
                            id = matchId,
                            missingReportId = missing.id,
                            foundReportId = found.id,
                            similarityScore = result.overallScore,
                            colourScore = result.colourScore,
                            textureScore = result.textureScore,
                            structureScore = result.structureScore,
                            metadataScore = result.metadataScore,
                            status = existing?.status ?: MatchStatus.SUGGESTED,
                            explanation = result.explanation,
                            createdAt = existing?.createdAt ?: System.currentTimeMillis()
                        )
                    )
                    if (existing == null) {
                        newOrUpdated++
                        if (postNotification && sessionStore.notificationPrefs.value.photoMatches) {
                            val percent = (result.overallScore * 100).toInt()
                            notificationDao.insertIgnore(
                                AlertNotificationEntity(
                                    id = "match_alert_$matchId",
                                    reportId = missing.id,
                                    matchId = matchId,
                                    type = AlertType.PHOTO_MATCH,
                                    title = "Possible match found ($percent%)",
                                    message = "${missing.petName} may match ${found.petName}."
                                )
                            )
                        }
                    }
                }
            }
        }
        newOrUpdated
    }

    suspend fun updateMatchStatus(matchId: String, status: String) = withContext(Dispatchers.IO) {
        photoMatchDao.updateStatus(matchId, status)
    }

    suspend fun updateReportStatus(reportId: String, newStatus: String) = withContext(Dispatchers.IO) {
        val report = petReportDao.getById(reportId) ?: return@withContext
        petReportDao.updateStatus(reportId, newStatus, System.currentTimeMillis())
        if (newStatus == ReportStatus.REUNITED) {
            val title = "${report.petName} marked as reunited!"
            val msg = "Thank you to the community near ${report.locationLabel}."
            notificationDao.insertIgnore(
                AlertNotificationEntity(
                    id = "reunited_${report.id}_${System.currentTimeMillis() / 1000}",
                    reportId = report.id,
                    type = AlertType.STATUS,
                    title = title,
                    message = msg
                )
            )
            notificationHelper.showAlert(title.hashCode(), title, msg)
        }
    }

    suspend fun deleteReport(reportId: String) = withContext(Dispatchers.IO) {
        photoMatchDao.deleteForReport(reportId)
        sightingDao.deleteForReport(reportId)
        petReportDao.deleteById(reportId)
    }

    // --- Sightings ---

    suspend fun addSighting(
        reportId: String,
        locationLabel: String,
        latitude: Double,
        longitude: Double,
        note: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        if (locationLabel.isBlank() || note.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("Enter the location and sighting note."))
        }
        val report = petReportDao.getById(reportId)
            ?: return@withContext Result.failure(IllegalArgumentException("Report not found."))
        val user = getCurrentUserSnapshot()
        val sighting = SightingEntity(
            id = "sight_${UUID.randomUUID()}",
            reportId = reportId,
            reporterId = user?.id ?: SessionStore.DEFAULT_USER_ID,
            reporterName = user?.name ?: "Community Member",
            locationLabel = locationLabel.trim(),
            latitude = latitude,
            longitude = longitude,
            note = note.trim()
        )
        sightingDao.insert(sighting)

        if (sessionStore.notificationPrefs.value.sightings) {
            val title = "New sighting of ${report.petName}"
            val msg = "${sighting.reporterName} spotted near ${sighting.locationLabel}: ${sighting.note}"
            notificationDao.insertIgnore(
                AlertNotificationEntity(
                    id = "sight_alert_${sighting.id}",
                    reportId = reportId,
                    type = AlertType.SIGHTING,
                    title = title,
                    message = msg
                )
            )
            notificationHelper.showAlert(sighting.id.hashCode(), title, msg)
        }
        Result.success(Unit)
    }

    // --- Alerts ---

    suspend fun markAlertRead(id: String) = withContext(Dispatchers.IO) {
        notificationDao.markRead(id)
    }

    suspend fun markAllAlertsRead() = withContext(Dispatchers.IO) {
        notificationDao.markAllRead()
    }

    suspend fun deleteAlert(id: String) = withContext(Dispatchers.IO) {
        notificationDao.deleteById(id)
    }

    suspend fun clearReadAlerts() = withContext(Dispatchers.IO) {
        notificationDao.deleteRead()
    }

    // --- Conversations & Messaging ---

    suspend fun getOrCreateConversation(report: PetReportEntity): String = withContext(Dispatchers.IO) {
        val existing = conversationDao.getByReportId(report.id)
        if (existing != null) return@withContext existing.id
        val convoId = "convo_${report.id}"
        conversationDao.upsert(
            ConversationEntity(
                id = convoId,
                reportId = report.id,
                reportTitle = "${report.petName} — ${report.breed}",
                otherPartyName = report.contactName.ifBlank { "Pet Owner" },
                otherPartyPhone = report.contactPhone,
                lastMessage = "Conversation started for ${report.petName}",
                updatedAt = System.currentTimeMillis()
            )
        )
        convoId
    }

    suspend fun sendMessage(conversationId: String, text: String) = withContext(Dispatchers.IO) {
        val clean = text.trim()
        if (clean.isEmpty()) return@withContext
        val user = getCurrentUserSnapshot()
        val now = System.currentTimeMillis()
        val message = MessageEntity(
            id = "msg_${UUID.randomUUID()}",
            conversationId = conversationId,
            senderId = user?.id ?: SessionStore.DEFAULT_USER_ID,
            senderName = user?.name ?: "You",
            text = clean,
            createdAt = now
        )
        conversationDao.insertMessage(message)
        runCatching { firebaseGateway.syncMessage(conversationId, message) }
        conversationDao.getById(conversationId)?.let { existing ->
            conversationDao.update(existing.copy(lastMessage = clean, updatedAt = now))
        }
    }

    suspend fun updateConversationPreview(convo: ConversationEntity, text: String) =
        withContext(Dispatchers.IO) {
            conversationDao.update(convo.copy(lastMessage = text.trim(), updatedAt = System.currentTimeMillis()))
        }

    suspend fun deleteConversation(conversationId: String) = withContext(Dispatchers.IO) {
        conversationDao.deleteMessagesFor(conversationId)
        conversationDao.deleteById(conversationId)
    }

    // --- Moderation / Abuse report ---

    suspend fun reportAbuse(targetReportId: String, reason: String) = withContext(Dispatchers.IO) {
        val user = getCurrentUserSnapshot()
        abuseReportDao.insert(
            AbuseReportEntity(
                id = "abuse_${UUID.randomUUID()}",
                reporterId = user?.id ?: SessionStore.DEFAULT_USER_ID,
                targetReportId = targetReportId,
                reason = reason.trim().ifBlank { "Flagged for community review" }
            )
        )
    }
}
