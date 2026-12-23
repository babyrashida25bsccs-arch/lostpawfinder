package com.lostpawfinder.app.data.firebase

import android.content.Context
import android.net.Uri
import com.lostpawfinder.app.BuildConfig
import com.lostpawfinder.app.data.local.MessageEntity
import com.lostpawfinder.app.data.local.PetReportEntity
import com.lostpawfinder.app.data.local.PhotoMatchEntity
import com.lostpawfinder.app.data.local.ReportType
import com.lostpawfinder.app.data.local.UserEntity
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.storage.FirebaseStorage
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.tasks.await
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Real Firebase integration used only when credentials are supplied
 * (app/google-services.json or FIREBASE_* fields in local.properties).
 * Every method is a fast no-op returning false/failure when Firebase is
 * not configured, so the offline-first Room backend remains the source
 * of truth in demo mode. Nothing here fabricates a remote success.
 */
@Singleton
class FirebaseGateway @Inject constructor(
    @ApplicationContext private val context: Context
) {
    fun isConfigured(): Boolean =
        FirebaseApp.getApps(context).isNotEmpty() ||
            (BuildConfig.FIREBASE_PROJECT_ID.isNotBlank() &&
                BuildConfig.FIREBASE_API_KEY.isNotBlank() &&
                BuildConfig.FIREBASE_APP_ID.isNotBlank())

    fun statusMessage(): String = if (isConfigured()) {
        "Firebase connected. Reports sync to Firestore (missing_pets / found_pets) and photos to Storage."
    } else {
        "Firebase not configured yet. Add app/google-services.json (see SETUP.md). " +
            "The app is running on its local offline database; no remote data is being faked."
    }

    suspend fun signInEmail(email: String, password: String): Result<String> {
        if (!isConfigured()) return Result.failure(IllegalStateException("Firebase is not configured. See SETUP.md."))
        return runCatching {
            FirebaseAuth.getInstance().signInWithEmailAndPassword(email.trim(), password).await()
                .user?.uid ?: error("Firebase sign-in returned no user.")
        }
    }

    suspend fun registerEmail(email: String, password: String): Result<String> {
        if (!isConfigured()) return Result.failure(IllegalStateException("Firebase is not configured. See SETUP.md."))
        return runCatching {
            FirebaseAuth.getInstance().createUserWithEmailAndPassword(email.trim(), password).await()
                .user?.uid ?: error("Firebase registration returned no user.")
        }
    }

    suspend fun sendPasswordResetEmail(email: String): Result<Unit> {
        if (!isConfigured()) return Result.failure(IllegalStateException("Firebase is not configured. See SETUP.md."))
        return runCatching {
            FirebaseAuth.getInstance().sendPasswordResetEmail(email.trim()).await()
        }
    }

    suspend fun syncUser(user: UserEntity): Boolean {
        if (!isConfigured()) return false
        return runCatching {
            FirebaseFirestore.getInstance().collection("users").document(user.id).set(
                mapOf(
                    "name" to user.name,
                    "email" to user.email,
                    "phone" to user.phone,
                    "locationLabel" to user.locationLabel,
                    "latitude" to user.latitude,
                    "longitude" to user.longitude,
                    "alertRadiusKm" to user.alertRadiusKm,
                    "updatedAt" to System.currentTimeMillis()
                )
            ).await()
            true
        }.getOrDefault(false)
    }

    suspend fun syncReport(report: PetReportEntity): Boolean {
        if (!isConfigured()) return false
        return runCatching {
            var imageUrl = ""
            val photoFile = report.photoPath.takeIf { it.isNotBlank() }?.let { File(it) }
            if (photoFile != null && photoFile.exists()) {
                val ref = FirebaseStorage.getInstance().reference
                    .child("pet_reports/${report.id}.jpg")
                val snapshot = ref.putFile(Uri.fromFile(photoFile)).await()
                imageUrl = snapshot.storage.downloadUrl.await().toString()
            }
            val collection = if (report.reportType == ReportType.MISSING) "missing_pets" else "found_pets"
            FirebaseFirestore.getInstance().collection(collection).document(report.id).set(
                mapOf(
                    "ownerId" to report.ownerId,
                    "petName" to report.petName,
                    "animalType" to report.animalType,
                    "breed" to report.breed,
                    "age" to report.age,
                    "colour" to report.colour,
                    "markings" to report.markings,
                    "identifyingFeatures" to report.identifyingFeatures,
                    "description" to report.description,
                    "latitude" to report.latitude,
                    "longitude" to report.longitude,
                    "locationLabel" to report.locationLabel,
                    "eventDateLabel" to report.eventDateLabel,
                    "status" to report.status,
                    "contactName" to report.contactName,
                    "contactPhone" to report.contactPhone,
                    "contactEmail" to report.contactEmail,
                    "imageUrl" to imageUrl,
                    "updatedAt" to System.currentTimeMillis()
                )
            ).await()
            true
        }.getOrDefault(false)
    }

    suspend fun syncMatch(match: PhotoMatchEntity): Boolean {
        if (!isConfigured()) return false
        return runCatching {
            FirebaseFirestore.getInstance().collection("match_results").document(match.id).set(
                mapOf(
                    "missingReportId" to match.missingReportId,
                    "foundReportId" to match.foundReportId,
                    "similarityScore" to match.similarityScore.toDouble(),
                    "colourScore" to match.colourScore.toDouble(),
                    "textureScore" to match.textureScore.toDouble(),
                    "structureScore" to match.structureScore.toDouble(),
                    "metadataScore" to match.metadataScore.toDouble(),
                    "status" to match.status,
                    "explanation" to match.explanation
                )
            ).await()
            true
        }.getOrDefault(false)
    }

    suspend fun syncMessage(conversationId: String, message: MessageEntity): Boolean {
        if (!isConfigured()) return false
        return runCatching {
            FirebaseFirestore.getInstance().collection("messages").document(message.id).set(
                mapOf(
                    "conversationId" to conversationId,
                    "senderId" to message.senderId,
                    "senderName" to message.senderName,
                    "text" to message.text,
                    "createdAt" to message.createdAt
                )
            ).await()
            true
        }.getOrDefault(false)
    }

    suspend fun syncSaved(userId: String, reportId: String, saved: Boolean): Boolean {
        if (!isConfigured()) return false
        return runCatching {
            val doc = FirebaseFirestore.getInstance().collection("saved_alerts")
                .document("${userId}_$reportId")
            if (saved) {
                doc.set(mapOf("userId" to userId, "reportId" to reportId, "createdAt" to System.currentTimeMillis())).await()
            } else {
                doc.delete().await()
            }
            true
        }.getOrDefault(false)
    }

    companion object {
        val Collections = listOf(
            "users", "missing_pets", "found_pets", "messages",
            "notifications", "saved_alerts", "match_results"
        )
    }
}
