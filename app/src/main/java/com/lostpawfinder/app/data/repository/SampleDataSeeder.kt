package com.lostpawfinder.app.data.repository

import com.lostpawfinder.app.data.local.AlertNotificationEntity
import com.lostpawfinder.app.data.local.AlertType
import com.lostpawfinder.app.data.local.ConversationDao
import com.lostpawfinder.app.data.local.ConversationEntity
import com.lostpawfinder.app.data.local.MessageEntity
import com.lostpawfinder.app.data.local.NotificationDao
import com.lostpawfinder.app.data.local.PetReportDao
import com.lostpawfinder.app.data.local.PetReportEntity
import com.lostpawfinder.app.data.local.ReportStatus
import com.lostpawfinder.app.data.local.ReportType
import com.lostpawfinder.app.data.local.SessionStore
import com.lostpawfinder.app.data.local.SightingDao
import com.lostpawfinder.app.data.local.SightingEntity
import com.lostpawfinder.app.data.local.UserDao
import com.lostpawfinder.app.data.local.UserEntity
import com.lostpawfinder.app.data.media.PetMediaStore
import com.lostpawfinder.app.util.PasswordHasher
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SampleDataSeeder @Inject constructor(
    private val userDao: UserDao,
    private val petReportDao: PetReportDao,
    private val sightingDao: SightingDao,
    private val notificationDao: NotificationDao,
    private val conversationDao: ConversationDao,
    private val mediaStore: PetMediaStore,
    private val sessionStore: SessionStore
) {
    suspend fun ensureSeeded(force: Boolean = false) {
        val now = System.currentTimeMillis()
        if (userDao.count() == 0) {
            val salt = PasswordHasher.generateSalt()
            val defaultUser = UserEntity(
                id = SessionStore.DEFAULT_USER_ID,
                name = "Community Member",
                email = "member@lostpawfinder.local",
                passwordHash = PasswordHasher.hash("LostPaw2026!", salt),
                phone = "+1 555 010 2026",
                locationLabel = "Central Park Area",
                latitude = 40.785091,
                longitude = -73.968285,
                alertRadiusKm = 15,
                createdAt = now - 86_400_000L * 10
            )
            userDao.upsert(defaultUser)
        }
        if (sessionStore.activeUserId.value == null) {
            sessionStore.setActiveUser(SessionStore.DEFAULT_USER_ID)
        }

        if (!force && sessionStore.hasSeededSampleData) return

        val goldenMissingPhoto = mediaStore.createSamplePetPhoto(
            fileName = "sample_milo_dog.jpg",
            animalType = "Dog",
            coatHex = "#D99A4E",
            accentHex = "#F4DEC0",
            bgTopHex = "#FFF2DE",
            bgBottomHex = "#F2CFA3"
        )
        val goldenFoundPhoto = mediaStore.createSamplePetPhoto(
            fileName = "sample_found_golden.jpg",
            animalType = "Dog",
            coatHex = "#D49449",
            accentHex = "#EFE0C6",
            bgTopHex = "#FDF0DA",
            bgBottomHex = "#EAC494"
        )
        val tabbyMissingPhoto = mediaStore.createSamplePetPhoto(
            fileName = "sample_luna_cat.jpg",
            animalType = "Cat",
            coatHex = "#6E655E",
            accentHex = "#D8CFC7",
            bgTopHex = "#F1ECE6",
            bgBottomHex = "#D9CFC5",
            spotted = true
        )
        val tabbyFoundPhoto = mediaStore.createSamplePetPhoto(
            fileName = "sample_found_cat.jpg",
            animalType = "Cat",
            coatHex = "#6A6058",
            accentHex = "#DFD5CB",
            bgTopHex = "#EFEAE3",
            bgBottomHex = "#D6CBC1",
            spotted = true
        )
        val cockatielPhoto = mediaStore.createSamplePetPhoto(
            fileName = "sample_kiwi_bird.jpg",
            animalType = "Bird",
            coatHex = "#E4C85E",
            accentHex = "#E8924C",
            bgTopHex = "#ECF7EC",
            bgBottomHex = "#C8E4CA"
        )
        val beagleReunitedPhoto = mediaStore.createSamplePetPhoto(
            fileName = "sample_max_beagle.jpg",
            animalType = "Dog",
            coatHex = "#8C5A34",
            accentHex = "#F5EDE3",
            bgTopHex = "#F9ECE2",
            bgBottomHex = "#E5C8B0",
            spotted = true
        )

        val reports = listOf(
            PetReportEntity(
                id = "sample_missing_milo",
                ownerId = SessionStore.DEFAULT_USER_ID,
                reportType = ReportType.MISSING,
                petName = "Milo",
                animalType = "Dog",
                breed = "Golden Retriever",
                age = "3 years",
                colour = "Golden Cream",
                markings = "White chest patch, feathered tail",
                identifyingFeatures = "Friendly, wearing a teal nylon collar",
                description = "Slipped away near the east pond trail during an evening walk. Responds quickly to his name.",
                photoPath = goldenMissingPhoto,
                latitude = 40.7812,
                longitude = -73.9665,
                locationLabel = "Central Park East Pond",
                eventDateLabel = "Today, 6:15 PM",
                status = ReportStatus.ACTIVE,
                contactName = "Community Member",
                contactPhone = "+1 555 010 2026",
                contactEmail = "member@lostpawfinder.local",
                isSample = true,
                createdAt = now - 3_600_000L * 2,
                updatedAt = now - 3_600_000L * 2
            ),
            PetReportEntity(
                id = "sample_found_golden",
                ownerId = "neighbor_priya",
                reportType = ReportType.FOUND,
                petName = "Unknown Golden Dog",
                animalType = "Dog",
                breed = "Golden Retriever Mix",
                age = "Adult (2-4 yrs)",
                colour = "Golden Tan",
                markings = "White patch on chest",
                identifyingFeatures = "Calm and gentle, wearing a blue-green collar",
                description = "Found resting beside the park entrance bench near 72nd Street. Safe indoors with fresh water.",
                photoPath = goldenFoundPhoto,
                latitude = 40.7764,
                longitude = -73.9628,
                locationLabel = "72nd St Park Entrance",
                eventDateLabel = "Today, 7:10 PM",
                status = ReportStatus.ACTIVE,
                contactName = "Priya Nair",
                contactPhone = "+1 555 014 8832",
                contactEmail = "priya@community.local",
                isSample = true,
                createdAt = now - 3_600_000L,
                updatedAt = now - 3_600_000L
            ),
            PetReportEntity(
                id = "sample_missing_luna",
                ownerId = "neighbor_david",
                reportType = ReportType.MISSING,
                petName = "Luna",
                animalType = "Cat",
                breed = "Domestic Shorthair",
                age = "2 years",
                colour = "Grey Tabby",
                markings = "Cream muzzle and spotted side",
                identifyingFeatures = "Shy around loud traffic, small notch on left ear",
                description = "Indoor cat got out through a propped balcony door. Likely hiding under parked cars or porches.",
                photoPath = tabbyMissingPhoto,
                latitude = 40.8002,
                longitude = -73.9708,
                locationLabel = "Riverside Gardens",
                eventDateLabel = "Yesterday, 9:20 PM",
                status = ReportStatus.ACTIVE,
                contactName = "David Chen",
                contactPhone = "+1 555 018 4410",
                contactEmail = "david@community.local",
                isSample = true,
                createdAt = now - 3_600_000L * 14,
                updatedAt = now - 3_600_000L * 14
            ),
            PetReportEntity(
                id = "sample_found_cat",
                ownerId = "neighbor_sara",
                reportType = ReportType.FOUND,
                petName = "Unknown Grey Cat",
                animalType = "Cat",
                breed = "Grey Tabby Shorthair",
                age = "Young adult",
                colour = "Grey Cream",
                markings = "Soft cream markings and spotted coat",
                identifyingFeatures = "Gentle, hungry, responds to soft clicking sounds",
                description = "Spotted sheltering under the coffee shop awning on 106th Street during light rain.",
                photoPath = tabbyFoundPhoto,
                latitude = 40.7990,
                longitude = -73.9679,
                locationLabel = "106th St Café Awning",
                eventDateLabel = "Today, 8:40 AM",
                status = ReportStatus.ACTIVE,
                contactName = "Sara Patel",
                contactPhone = "+1 555 019 3305",
                contactEmail = "sara@community.local",
                isSample = true,
                createdAt = now - 3_600_000L * 5,
                updatedAt = now - 3_600_000L * 5
            ),
            PetReportEntity(
                id = "sample_missing_kiwi",
                ownerId = "neighbor_omar",
                reportType = ReportType.MISSING,
                petName = "Kiwi",
                animalType = "Bird",
                breed = "Cockatiel",
                age = "1.5 years",
                colour = "Yellow Orange",
                markings = "Bright orange cheek patches and crest",
                identifyingFeatures = "Whistles a short 3-note tune when calm",
                description = "Flew out of an open kitchen window near Oakridge Market. Please approach slowly with seeds.",
                photoPath = cockatielPhoto,
                latitude = 40.7285,
                longitude = -73.9941,
                locationLabel = "Oakridge Market",
                eventDateLabel = "2 days ago",
                status = ReportStatus.ACTIVE,
                contactName = "Omar Farooq",
                contactPhone = "+1 555 012 9044",
                contactEmail = "omar@community.local",
                isSample = true,
                createdAt = now - 86_400_000L * 2,
                updatedAt = now - 86_400_000L * 2
            ),
            PetReportEntity(
                id = "sample_reunited_max",
                ownerId = "neighbor_maya",
                reportType = ReportType.MISSING,
                petName = "Max",
                animalType = "Dog",
                breed = "Beagle",
                age = "4 years",
                colour = "Brown White",
                markings = "White snout and brown spotted coat",
                identifyingFeatures = "Very playful and food-motivated",
                description = "Successfully reunited with family after a neighbor spotted him near the library steps!",
                photoPath = beagleReunitedPhoto,
                latitude = 40.7589,
                longitude = -73.9851,
                locationLabel = "Downtown Library",
                eventDateLabel = "3 days ago",
                status = ReportStatus.REUNITED,
                contactName = "Maya Lin",
                contactPhone = "+1 555 017 7721",
                contactEmail = "maya@community.local",
                isSample = true,
                createdAt = now - 86_400_000L * 4,
                updatedAt = now - 86_400_000L * 2
            )
        )
        petReportDao.upsertAll(reports)

        sightingDao.insert(
            SightingEntity(
                id = "sample_sighting_1",
                reportId = "sample_missing_milo",
                reporterId = "neighbor_priya",
                reporterName = "Priya Nair",
                locationLabel = "72nd St Park Entrance",
                latitude = 40.7764,
                longitude = -73.9628,
                note = "Seen walking south toward the fountain about 45 minutes ago.",
                createdAt = now - 2_700_000L
            )
        )

        val convoId = "convo_sample_missing_milo"
        conversationDao.upsert(
            ConversationEntity(
                id = convoId,
                reportId = "sample_missing_milo",
                reportTitle = "Milo — Golden Retriever",
                otherPartyName = "Priya Nair",
                otherPartyPhone = "+1 555 014 8832",
                lastMessage = "I have a friendly golden dog safe by 72nd St. Could this be Milo?",
                updatedAt = now - 1_800_000L
            )
        )
        conversationDao.insertMessage(
            MessageEntity(
                id = "msg_sample_1",
                conversationId = convoId,
                senderId = "neighbor_priya",
                senderName = "Priya Nair",
                text = "Hi! I found a gentle golden retriever near the 72nd St park bench wearing a teal collar.",
                createdAt = now - 2_100_000L
            )
        )
        conversationDao.insertMessage(
            MessageEntity(
                id = "msg_sample_2",
                conversationId = convoId,
                senderId = "neighbor_priya",
                senderName = "Priya Nair",
                text = "I have a friendly golden dog safe by 72nd St. Could this be Milo?",
                createdAt = now - 1_800_000L
            )
        )

        notificationDao.insertAllIgnore(
            listOf(
                AlertNotificationEntity(
                    id = "seed_alert_nearby_golden",
                    reportId = "sample_found_golden",
                    type = AlertType.NEARBY_FOUND,
                    title = "Found dog reported 1.1 km away",
                    message = "Priya Nair found a Golden Retriever Mix near 72nd St Park Entrance.",
                    isRead = false,
                    createdAt = now - 3_500_000L
                ),
                AlertNotificationEntity(
                    id = "seed_alert_sighting_milo",
                    reportId = "sample_missing_milo",
                    type = AlertType.SIGHTING,
                    title = "New sighting of Milo",
                    message = "Seen walking south toward the fountain near 72nd St Park Entrance.",
                    isRead = false,
                    createdAt = now - 2_600_000L
                ),
                AlertNotificationEntity(
                    id = "seed_alert_message_priya",
                    reportId = "sample_missing_milo",
                    conversationId = convoId,
                    type = AlertType.MESSAGE,
                    title = "Message from Priya Nair",
                    message = "I have a friendly golden dog safe by 72nd St. Could this be Milo?",
                    isRead = false,
                    createdAt = now - 1_750_000L
                ),
                AlertNotificationEntity(
                    id = "seed_alert_reunited_max",
                    reportId = "sample_reunited_max",
                    type = AlertType.STATUS,
                    title = "Happy update: Max is reunited!",
                    message = "Max the Beagle is safely back home near Downtown Library.",
                    isRead = true,
                    createdAt = now - 86_400_000L * 2
                )
            )
        )

        sessionStore.hasSeededSampleData = true
    }
}
