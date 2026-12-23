package com.lostpawfinder.app.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.compose.foundation.background
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Message
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImage
import com.lostpawfinder.app.BuildConfig
import com.lostpawfinder.app.data.local.NotificationPrefs
import com.lostpawfinder.app.data.local.ReportType
import com.lostpawfinder.app.data.local.ThemeMode
import com.lostpawfinder.app.data.local.UserEntity
import com.lostpawfinder.app.ui.theme.OrangePrimary
import com.lostpawfinder.app.util.GeoUtils
import kotlinx.coroutines.launch
import java.io.File

@Composable
private fun UserAvatar(user: UserEntity?, size: androidx.compose.ui.unit.Dp = 76.dp) {
    val path = user?.profilePhotoPath?.takeIf { it.isNotBlank() }
    val file = path?.let { File(it) }
    if (file != null && file.exists()) {
        AsyncImage(
            model = file,
            contentDescription = "Profile photo of ${user?.name ?: "user"}",
            modifier = Modifier.size(size).clip(CircleShape)
        )
    } else if (!path.isNullOrBlank() && (path.startsWith("content://") || path.startsWith("http"))) {
        AsyncImage(
            model = path,
            contentDescription = "Profile photo",
            modifier = Modifier.size(size).clip(CircleShape)
        )
    } else {
        val initials = user?.name?.split(" ")?.mapNotNull { it.firstOrNull() }?.take(2)?.joinToString("") ?: "?"
        Box(
            modifier = Modifier.size(size).clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary),
            contentAlignment = Alignment.Center
        ) {
            Text(initials.uppercase(), color = Color.White, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
        }
    }
}

@Composable
private fun ProfileActionRow(icon: ImageVector, title: String, subtitle: String? = null, onClick: () -> Unit) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth().clickable { onClick() }
    ) {
        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = OrangePrimary, modifier = Modifier.size(26.dp))
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, fontWeight = FontWeight.SemiBold)
                if (subtitle != null) {
                    Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Text("›", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun ProfileScreen(
    onOpenReport: (String) -> Unit,
    onEditProfile: () -> Unit,
    onSettings: () -> Unit,
    onOpenConversations: () -> Unit,
    onOpenMatches: () -> Unit,
    onOpenAlerts: () -> Unit,
    onSignedOut: () -> Unit,
    viewModel: MainViewModel = hiltViewModel()
) {
    val user by viewModel.currentUser.collectAsState()
    val reports by viewModel.reports.collectAsState()
    val savedIds by viewModel.savedIds.collectAsState()
    val matches by viewModel.matches.collectAsState()
    val scope = rememberCoroutineScope()
    var showLogoutConfirm by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var feedback by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }

    val myReports = reports.filter { it.ownerId == user?.id }
    val myMissing = myReports.filter { it.reportType == ReportType.MISSING }
    val myFound = myReports.filter { it.reportType == ReportType.FOUND }
    val savedReports = reports.filter { it.id in savedIds }

    val sightingsCount by viewModel.observeSightingsCount(user?.id ?: "").collectAsState(initial = 0)

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(top = 20.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                SuccessBanner(feedback)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    UserAvatar(user)
                    Spacer(Modifier.width(16.dp))
                    Column {
                        Text(
                            user?.name ?: "Community Member",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(user?.email ?: "", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        if (!user?.phone.isNullOrBlank()) {
                            Text(user!!.phone, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Spacer(Modifier.height(4.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.LocationOn, contentDescription = null, tint = OrangePrimary, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(
                                "${user?.locationLabel ?: "Central Park Area"} • ${user?.alertRadiusKm ?: 15} km alert radius",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatCard("${myReports.size}", "My reports", Modifier.weight(1f))
                    StatCard("${savedIds.size}", "Saved pets", Modifier.weight(1f))
                    StatCard("$sightingsCount", "Sightings sent", Modifier.weight(1f))
                    StatCard("${matches.size}", "Match alerts", Modifier.weight(1f))
                }
                ProfileActionRow(Icons.Filled.Edit, "Edit profile", "Name, photo, location and alert radius") { onEditProfile() }
                ProfileActionRow(Icons.Filled.Message, "Messages", "Conversations with pet owners & finders") { onOpenConversations() }
                ProfileActionRow(Icons.Filled.Search, "Photo matches", "${matches.size} possible match(es) to review") { onOpenMatches() }
                ProfileActionRow(Icons.Filled.Notifications, "Alerts & notifications", "Nearby reports and updates") { onOpenAlerts() }
                ProfileActionRow(Icons.Filled.Settings, "Settings", "Theme, notifications, Firebase & Maps status") { onSettings() }
            }
        }
        item { SectionHeader("My missing reports (${myMissing.size})") }
        if (myMissing.isEmpty()) {
            item { Text("No missing reports yet. Tap Report → Missing Pet to create one.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
        } else {
            items(myMissing, key = { it.id }) { report ->
                ReportCard(report, user, report.id in savedIds, onClick = { onOpenReport(report.id) })
            }
        }
        item { SectionHeader("My found reports (${myFound.size})") }
        if (myFound.isEmpty()) {
            item { Text("No found reports yet. Tap Report → Found Pet if you find an animal.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
        } else {
            items(myFound, key = { it.id }) { report ->
                ReportCard(report, user, report.id in savedIds, onClick = { onOpenReport(report.id) })
            }
        }
        item { SectionHeader("Saved pets (${savedReports.size})") }
        if (savedReports.isEmpty()) {
            item { Text("Tap the heart on any report to save it here.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
        } else {
            items(savedReports, key = { it.id }) { report ->
                ReportCard(
                    report, user, true,
                    onClick = { onOpenReport(report.id) },
                    onToggleSave = { scope.launch { viewModel.toggleSaved(report.id) } }
                )
            }
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = { showLogoutConfirm = true },
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Log out", fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = { showDeleteConfirm = true },
                    enabled = !busy,
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = androidx.compose.material3.ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    if (busy) CircularProgressIndicator(modifier = Modifier.size(20.dp), color = MaterialTheme.colorScheme.error)
                    else {
                        Icon(Icons.Filled.Delete, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Delete my account", fontWeight = FontWeight.Bold)
                    }
                }
                Text(
                    "Deleting your account removes your profile and your own reports from this device. Sample/demo reports owned by other people are not affected.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }

    if (showLogoutConfirm) {
        AlertDialog(
            onDismissRequest = { showLogoutConfirm = false },
            title = { Text("Log out?") },
            text = { Text("You can sign back in any time. Your reports stay saved on this device.") },
            confirmButton = {
                Button(onClick = {
                    showLogoutConfirm = false
                    viewModel.signOut()
                    onSignedOut()
                }) { Text("Log out") }
            },
            dismissButton = { TextButton(onClick = { showLogoutConfirm = false }) { Text("Cancel") } }
        )
    }
    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete your account?") },
            text = {
                Text(
                    "This permanently deletes your account, your profile photo, and your own missing/found reports from this device. " +
                        "This cannot be undone. (When Firebase is configured, also delete the user in Firebase Console/Auth.)"
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        busy = true
                        scope.launch {
                            val result = viewModel.deleteAccount()
                            busy = false
                            showDeleteConfirm = false
                            result.fold(
                                onSuccess = { onSignedOut() },
                                onFailure = { feedback = it.message ?: "Could not delete account." }
                            )
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text("Delete account") }
            },
            dismissButton = { TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun StatCard(value: String, label: String, modifier: Modifier = Modifier) {
    Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surface, modifier = modifier) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold, color = OrangePrimary)
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun EditProfileScreen(
    onBack: () -> Unit,
    viewModel: MainViewModel = hiltViewModel()
) {
    val user by viewModel.currentUser.collectAsState()
    val scope = rememberCoroutineScope()

    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var locationLabel by remember { mutableStateOf("") }
    var latText by remember { mutableStateOf("") }
    var lonText by remember { mutableStateOf("") }
    var radius by remember { mutableIntStateOf(15) }
    var photoUri by remember { mutableStateOf<Uri?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var success by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    var loadedFor by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(user?.id) {
        val current = user
        if (current != null && loadedFor != current.id) {
            loadedFor = current.id
            name = current.name
            email = current.email
            phone = current.phone
            locationLabel = current.locationLabel
            latText = current.latitude.toString()
            lonText = current.longitude.toString()
            radius = current.alertRadiusKm
        }
    }

    val photoLauncher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        photoUri = uri
    }

    Scaffold(topBar = { ScreenTopBar("Edit profile", onBack = onBack) }) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            ErrorBanner(error)
            SuccessBanner(success)
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (photoUri != null) {
                    AsyncImage(
                        model = photoUri,
                        contentDescription = "New profile photo",
                        modifier = Modifier.size(80.dp).clip(CircleShape)
                    )
                } else {
                    UserAvatar(user, size = 80.dp)
                }
                Spacer(Modifier.width(16.dp))
                Column {
                    OutlinedButton(
                        onClick = {
                            photoLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Filled.PhotoLibrary, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Change photo")
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Your photo is stored on this device (and synced to Firebase Storage when configured).",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            LabeledField("Full name *", name, { name = it }, "Your name")
            LabeledField("Email", email, { email = it }, "you@example.com", keyboardType = KeyboardType.Email)
            LabeledField("Phone", phone, { phone = it }, "+1 555 000 0000", keyboardType = KeyboardType.Phone)
            Text("Home location & alert radius", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            LocationFields(
                label = locationLabel, onLabelChange = { locationLabel = it },
                latText = latText, onLatChange = { latText = it },
                lonText = lonText, onLonChange = { lonText = it },
                viewModel = viewModel
            )
            Column {
                Text("Alert radius: $radius km", fontWeight = FontWeight.SemiBold)
                Text(
                    "You are alerted about new reports within this distance of your home location.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Slider(
                    value = radius.toFloat(),
                    onValueChange = { radius = it.toInt().coerceIn(1, 100) },
                    valueRange = 1f..100f,
                    steps = 98
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("1 km", style = MaterialTheme.typography.labelMedium)
                    Text("100 km", style = MaterialTheme.typography.labelMedium)
                }
            }
            Button(
                onClick = {
                    val lat = latText.toDoubleOrNull()
                    val lon = lonText.toDoubleOrNull()
                    when {
                        name.trim().length < 2 -> error = "Please enter your name (at least 2 characters)."
                        lat == null || lon == null || !GeoUtils.isValidCoordinate(lat, lon) ->
                            error = "Enter valid latitude/longitude (or pick an area preset)."
                        else -> {
                            busy = true; error = null
                            scope.launch {
                                var failed: String? = null
                                val uri = photoUri
                                if (uri != null) {
                                    viewModel.setProfilePhoto(uri).onFailure { failed = it.message }
                                }
                                if (failed == null) {
                                    val result = viewModel.updateProfile(name, email, phone, locationLabel, lat, lon, radius)
                                    result.fold(
                                        onSuccess = { success = "Profile saved." },
                                        onFailure = { error = it.message ?: "Could not save profile." }
                                    )
                                } else {
                                    error = failed
                                }
                                busy = false
                            }
                        }
                    }
                },
                enabled = !busy,
                modifier = Modifier.fillMaxWidth().height(56.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = OrangePrimary)
            ) {
                if (busy) CircularProgressIndicator(color = Color.White, modifier = Modifier.size(22.dp))
                else Text("Save profile", fontWeight = FontWeight.Bold)
            }
            if (success != null) {
                OutlinedButton(onClick = onBack, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
                    Text("Back to profile")
                }
            }
        }
    }
}

@Composable
fun SettingsScreen(
    onBack: (() -> Unit)?,
    onSignedOut: () -> Unit,
    viewModel: MainViewModel = hiltViewModel()
) {
    val scope = rememberCoroutineScope()
    val themeMode by viewModel.themeMode.collectAsState()
    val prefs by viewModel.notificationPrefs.collectAsState()
    val user by viewModel.currentUser.collectAsState()
    var radius by remember { mutableStateOf(user?.alertRadiusKm?.toFloat() ?: 15f) }
    var feedback by remember { mutableStateOf<String?>(null) }
    var showResetConfirm by remember { mutableStateOf(false) }
    var showLogoutConfirm by remember { mutableStateOf(false) }

    LaunchedEffect(user?.alertRadiusKm) {
        user?.let { radius = it.alertRadiusKm.toFloat() }
    }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        SuccessBanner(feedback)
        Text("Theme", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(modifier = Modifier.padding(8.dp)) {
                ThemeModeRow("System default", "Follow your device theme", themeMode == ThemeMode.SYSTEM) {
                    viewModel.setThemeMode(ThemeMode.SYSTEM)
                }
                ThemeModeRow("Light", "Cream & forest-green light theme", themeMode == ThemeMode.LIGHT) {
                    viewModel.setThemeMode(ThemeMode.LIGHT)
                }
                ThemeModeRow("Dark", "Easy on the eyes at night", themeMode == ThemeMode.DARK) {
                    viewModel.setThemeMode(ThemeMode.DARK)
                }
            }
        }

        Text("Notifications", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(modifier = Modifier.padding(8.dp)) {
                PrefSwitchRow("Nearby missing pets", prefs.nearbyMissing) {
                    viewModel.updateNotificationPrefs(prefs.copy(nearbyMissing = it))
                }
                PrefSwitchRow("Nearby found pets", prefs.nearbyFound) {
                    viewModel.updateNotificationPrefs(prefs.copy(nearbyFound = it))
                }
                PrefSwitchRow("Photo matches", prefs.photoMatches) {
                    viewModel.updateNotificationPrefs(prefs.copy(photoMatches = it))
                }
                PrefSwitchRow("Sightings of my pets", prefs.sightings) {
                    viewModel.updateNotificationPrefs(prefs.copy(sightings = it))
                }
                PrefSwitchRow("Messages", prefs.messages) {
                    viewModel.updateNotificationPrefs(prefs.copy(messages = it))
                }
            }
        }

        Text("Alert radius", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("${radius.toInt()} km from ${user?.locationLabel ?: "your home location"}")
                Slider(
                    value = radius,
                    onValueChange = { radius = it },
                    onValueChangeFinished = {
                        scope.launch { viewModel.updateAlertRadius(radius.toInt()) }
                        feedback = "Alert radius set to ${radius.toInt()} km."
                    },
                    valueRange = 1f..100f,
                    steps = 98
                )
            }
        }

        Text("Backend status", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        InfoBanner(viewModel.repository.firebaseStatusMessage())
        Spacer(Modifier.height(8.dp))
        InfoBanner(
            if (viewModel.isMapsConfigured) {
                "Google Maps API key is configured — map pins are live."
            } else {
                "Google Maps API key is not set yet. Add MAPS_API_KEY to local.properties (see SETUP.md) — " +
                    "area presets, coordinates and distance-sorted lists work fully without it."
            }
        )
        Spacer(Modifier.height(8.dp))
        Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Firestore collections (when Firebase is configured)", fontWeight = FontWeight.Bold)
                Text(
                    "users • missing_pets • found_pets • messages • notifications • saved_alerts • match_results",
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    "Security rules are provided in firebase/firestore.rules and firebase/storage.rules — see SETUP.md to deploy them.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Text("Data", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        OutlinedButton(
            onClick = { showResetConfirm = true },
            modifier = Modifier.fillMaxWidth().height(52.dp),
            shape = RoundedCornerShape(14.dp)
        ) {
            Icon(Icons.Filled.Refresh, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Reset sample/demo data")
        }
        Text(
            "Restores the clearly-labelled sample pets, sightings and messages. Your own reports are kept.",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyMedium
        )

        Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Lost Paw Finder", fontWeight = FontWeight.Bold)
                Text("Version ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
                Text(
                    "Every Paw Deserves to Come Home.",
                    color = OrangePrimary,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    "Native Android • Kotlin • Jetpack Compose • Material 3",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        OutlinedButton(
            onClick = { showLogoutConfirm = true },
            modifier = Modifier.fillMaxWidth().height(52.dp),
            shape = RoundedCornerShape(14.dp)
        ) {
            Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Log out", fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(4.dp))
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            title = { Text("Reset sample data?") },
            text = { Text("Sample pets, sightings, conversations and alerts will be restored to their original demo state.") },
            confirmButton = {
                Button(onClick = {
                    showResetConfirm = false
                    scope.launch {
                        viewModel.resetSampleData()
                        feedback = "Sample data reset."
                    }
                }) { Text("Reset sample data") }
            },
            dismissButton = { TextButton(onClick = { showResetConfirm = false }) { Text("Cancel") } }
        )
    }
    if (showLogoutConfirm) {
        AlertDialog(
            onDismissRequest = { showLogoutConfirm = false },
            title = { Text("Log out?") },
            text = { Text("Your reports stay saved on this device. You can sign back in any time.") },
            confirmButton = {
                Button(onClick = {
                    showLogoutConfirm = false
                    viewModel.signOut()
                    onSignedOut()
                }) { Text("Log out") }
            },
            dismissButton = { TextButton(onClick = { showLogoutConfirm = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun ThemeModeRow(title: String, subtitle: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable { onClick() }.padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(selected = selected, onClick = onClick)
        Spacer(Modifier.width(8.dp))
        Column {
            Text(title, fontWeight = FontWeight.SemiBold)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun PrefSwitchRow(title: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, modifier = Modifier.weight(1f), fontWeight = FontWeight.Medium)
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
