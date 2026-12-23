package com.lostpawfinder.app.ui.screens

import android.Manifest
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImage
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.rememberCameraPositionState
import com.lostpawfinder.app.data.local.ReportType
import com.lostpawfinder.app.data.repository.SubmitReportInput
import com.lostpawfinder.app.ui.theme.OrangePrimary
import com.lostpawfinder.app.util.GeoUtils
import com.lostpawfinder.app.util.TimeUtils
import kotlinx.coroutines.launch

@Composable
fun ReportHubScreen(
    onReportMissing: () -> Unit,
    onReportFound: () -> Unit,
    onFindMyPet: () -> Unit,
    viewModel: MainViewModel = hiltViewModel()
) {
    val user by viewModel.currentUser.collectAsState()
    val myReports by androidx.compose.runtime.produceState(initialValue = emptyList<com.lostpawfinder.app.data.local.PetReportEntity>(), user?.id) {
        if (user != null) {
            viewModel.observeMyReports(user!!.id).collect { value = it }
        }
    }

    Scaffold(topBar = { ScreenTopBar("Report a pet") }) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                "Every Paw Deserves to Come Home.",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                "Is a beloved pet missing, or did you find one wandering? Post a report — neighbours nearby are alerted and photo matching looks for possible reunions automatically.",
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = Color.White
                ),
                modifier = Modifier.fillMaxWidth().clickable { onReportMissing() }
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text("🐶  Report a Missing Pet", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(8.dp))
                    Text("Add photos, last-seen location and details. Nearby users get an alert straight away.")
                    Spacer(Modifier.height(12.dp))
                    Text("Start missing report  →", fontWeight = FontWeight.Bold, color = Color(0xFFFFD9BC))
                }
            }
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(
                    containerColor = OrangePrimary,
                    contentColor = Color.White
                ),
                modifier = Modifier.fillMaxWidth().clickable { onReportFound() }
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text("🐱  Report a Found Pet", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(8.dp))
                    Text("Found a dog, cat or bird? Post a photo and location — we compare it against missing reports and suggest matches.")
                    Spacer(Modifier.height(12.dp))
                    Text("Start found report  →", fontWeight = FontWeight.Bold)
                }
            }
            OutlinedButton(
                onClick = onFindMyPet,
                modifier = Modifier.fillMaxWidth().height(54.dp),
                shape = RoundedCornerShape(16.dp)
            ) {
                Icon(Icons.Filled.Search, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Find My Pet — view photo matches", fontWeight = FontWeight.Bold)
            }
            InfoBanner(
                "Photo matching runs on-device on the photos you add (colour, coat pattern, structure and details). " +
                    "Reports always label sample/demo pets clearly; your own reports are saved on this device and, " +
                    "when Firebase is configured, synced to Firestore/Storage (see SETUP.md)."
            )
            if (user != null && myReports.isNotEmpty()) {
                Text("Saved as ${user!!.name}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(
                    "You currently have ${myReports.size} report(s) on this account.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun LocationFields(
    label: String,
    onLabelChange: (String) -> Unit,
    latText: String,
    onLatChange: (String) -> Unit,
    lonText: String,
    onLonChange: (String) -> Unit,
    viewModel: MainViewModel,
    showMap: Boolean = true
) {
    val scope = rememberCoroutineScope()
    var note by remember { mutableStateOf<String?>(null) }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            scope.launch {
                val loc = viewModel.currentLocation()
                if (loc != null) {
                    onLatChange(loc.latitude.toString())
                    onLonChange(loc.longitude.toString())
                    note = "Current location filled in. Add a readable place name below."
                } else {
                    note = "Could not get current location — check GPS, or pick an area below."
                }
            }
        } else {
            note = "Location permission denied — pick an area or type coordinates manually."
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        LabeledField("Location name *", label, onLabelChange, "e.g. Central Park East Pond")
        Text("Pick an area", fontWeight = FontWeight.SemiBold)
        androidx.compose.foundation.lazy.LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(GeoUtils.DefaultPresets.size) { index ->
                val preset = GeoUtils.DefaultPresets[index]
                FilterChip(
                    selected = label == preset.label,
                    onClick = {
                        onLabelChange(preset.label)
                        onLatChange(preset.latitude.toString())
                        onLonChange(preset.longitude.toString())
                        note = null
                    },
                    label = { Text(preset.label) }
                )
            }
        }
        if (showMap && viewModel.isMapsConfigured) {
            val lat = latText.toDoubleOrNull() ?: 40.785091
            val lon = lonText.toDoubleOrNull() ?: -73.968285
            val cameraState = rememberCameraPositionState {
                position = CameraPosition.fromLatLngZoom(LatLng(lat, lon), 13f)
            }
            Text("Tap the map to drop a pin", fontWeight = FontWeight.SemiBold)
            GoogleMap(
                modifier = Modifier.fillMaxWidth().height(220.dp).clip(RoundedCornerShape(16.dp)),
                cameraPositionState = cameraState,
                onMapClick = { latLng ->
                    onLatChange(latLng.latitude.toString())
                    onLonChange(latLng.longitude.toString())
                    note = "Pin dropped at ${latLng.latitude}, ${latLng.longitude}."
                }
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedButton(
                onClick = {
                    if (viewModel.hasLocationPermission()) {
                        scope.launch {
                            val loc = viewModel.currentLocation()
                            if (loc != null) {
                                onLatChange(loc.latitude.toString())
                                onLonChange(loc.longitude.toString())
                                note = "Current location filled in."
                            } else {
                                note = "Could not get current location — check GPS, or pick an area above."
                            }
                        }
                    } else {
                        permissionLauncher.launch(
                            arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
                        )
                    }
                },
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Filled.LocationOn, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text("Use my location")
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            LabeledField(
                "Latitude *", latText, onLatChange, "40.785091",
                modifier = Modifier.weight(1f), keyboardType = KeyboardType.Decimal
            )
            LabeledField(
                "Longitude *", lonText, onLonChange, "-73.968285",
                modifier = Modifier.weight(1f), keyboardType = KeyboardType.Decimal
            )
        }
        if (note != null) {
            Text(note!!, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (!viewModel.isMapsConfigured) {
            Text(
                "Map pin needs a Google Maps API key (see SETUP.md) — area presets and coordinates work fully without it.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun ReportFormScreen(
    isMissing: Boolean,
    onBack: () -> Unit,
    onOpenReport: (String) -> Unit,
    onOpenMatches: () -> Unit,
    viewModel: MainViewModel = hiltViewModel()
) {
    val user by viewModel.currentUser.collectAsState()
    val scope = rememberCoroutineScope()

    var petName by remember { mutableStateOf("") }
    var animalType by remember { mutableStateOf("Dog") }
    var breed by remember { mutableStateOf("") }
    var age by remember { mutableStateOf("") }
    var colour by remember { mutableStateOf("") }
    var markings by remember { mutableStateOf("") }
    var features by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var locationLabel by remember { mutableStateOf(user?.locationLabel ?: "Central Park Area") }
    var latText by remember { mutableStateOf((user?.latitude ?: 40.785091).toString()) }
    var lonText by remember { mutableStateOf((user?.longitude ?: -73.968285).toString()) }
    var eventDate by remember { mutableStateOf(TimeUtils.todayLabel()) }
    var contactName by remember { mutableStateOf("") }
    var contactPhone by remember { mutableStateOf("") }
    var contactEmail by remember { mutableStateOf("") }
    var photoUri by remember { mutableStateOf<Uri?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    var successResult by remember { mutableStateOf<SubmitReportResultHolder?>(null) }

    LaunchedEffect(user?.id) {
        user?.let {
            if (contactName.isBlank()) contactName = it.name
            if (contactPhone.isBlank()) contactPhone = it.phone
            if (contactEmail.isBlank()) contactEmail = it.email
        }
    }

    val photoLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri -> photoUri = uri }

    Scaffold(topBar = {
        ScreenTopBar(if (isMissing) "Report Missing Pet" else "Report Found Pet", onBack = onBack)
    }) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                if (isMissing) "Tell the community who to look for." else "Tell the community who you found.",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            ErrorBanner(error)

            Text("Pet photograph", fontWeight = FontWeight.SemiBold)
            Text(
                "A clear photo powers photo matching. You can still submit without one — matching then uses the written details.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium
            )
            if (photoUri != null) {
                AsyncImage(
                    model = photoUri,
                    contentDescription = "Chosen pet photo",
                    modifier = Modifier.fillMaxWidth().height(220.dp).clip(RoundedCornerShape(18.dp))
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(onClick = {
                        photoLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    }, shape = RoundedCornerShape(12.dp)) { Text("Change photo") }
                    OutlinedButton(onClick = { photoUri = null }, shape = RoundedCornerShape(12.dp)) { Text("Remove") }
                }
            } else {
                OutlinedButton(
                    onClick = {
                        photoLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    modifier = Modifier.fillMaxWidth().height(56.dp),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Icon(Icons.Filled.PhotoLibrary, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Choose pet photo", fontWeight = FontWeight.Bold)
                }
            }

            LabeledField(
                if (isMissing) "Pet name *" else "Pet name (if known)",
                petName, { petName = it }, "e.g. Milo"
            )
            Column {
                Text("Animal type *", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Dog", "Cat", "Bird", "Other").forEach { option ->
                        FilterChip(
                            selected = animalType == option,
                            onClick = { animalType = option },
                            label = { Text("$option ${animalEmoji(option)}") }
                        )
                    }
                }
            }
            LabeledField("Breed", breed, { breed = it }, "e.g. Golden Retriever")
            LabeledField("Age", age, { age = it }, "e.g. 3 years")
            LabeledField("Colour *", colour, { colour = it }, "e.g. Golden Cream")
            LabeledField("Markings", markings, { markings = it }, "e.g. White chest patch", singleLine = false)
            LabeledField("Identifying features", features, { features = it }, "e.g. Teal collar, friendly", singleLine = false)
            LabeledField(
                if (isMissing) "Description" else "Description (where / how found)",
                description, { description = it },
                if (isMissing) "Temperament, where last seen…" else "Where you found them, how they seem…",
                singleLine = false
            )
            LabeledField(
                if (isMissing) "Date & time last seen" else "Date & time found",
                eventDate, { eventDate = it }, "Today, 6:15 PM"
            )

            Text(
                if (isMissing) "Last-seen location *" else "Found location *",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            LocationFields(
                label = locationLabel, onLabelChange = { locationLabel = it },
                latText = latText, onLatChange = { latText = it },
                lonText = lonText, onLonChange = { lonText = it },
                viewModel = viewModel
            )

            Text("How can people reach you?", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            LabeledField("Contact name", contactName, { contactName = it }, "Your name")
            LabeledField("Contact phone", contactPhone, { contactPhone = it }, "+1 555 000 0000", keyboardType = KeyboardType.Phone)
            LabeledField("Contact email", contactEmail, { contactEmail = it }, "you@example.com", keyboardType = KeyboardType.Email)

            Button(
                onClick = {
                    val lat = latText.toDoubleOrNull()
                    val lon = lonText.toDoubleOrNull()
                    when {
                        isMissing && petName.isBlank() -> error = "Please enter your pet's name."
                        colour.isBlank() -> error = "Please enter the pet's colour — it helps matching."
                        locationLabel.isBlank() -> error = "Please provide the ${if (isMissing) "last-seen" else "found"} location."
                        lat == null || lon == null || !GeoUtils.isValidCoordinate(lat, lon) ->
                            error = "Enter valid latitude/longitude (or pick an area preset above)."
                        contactPhone.isBlank() && contactEmail.isBlank() ->
                            error = "Provide a contact phone or email so people can reach you."
                        else -> {
                            busy = true; error = null
                            val input = SubmitReportInput(
                                reportType = if (isMissing) ReportType.MISSING else ReportType.FOUND,
                                petName = petName,
                                animalType = animalType,
                                breed = breed,
                                age = age,
                                colour = colour,
                                markings = markings,
                                identifyingFeatures = features,
                                description = description,
                                photoUri = photoUri,
                                locationLabel = locationLabel,
                                latitude = lat,
                                longitude = lon,
                                eventDateLabel = eventDate,
                                contactName = contactName,
                                contactPhone = contactPhone,
                                contactEmail = contactEmail
                            )
                            scope.launch {
                                val result = viewModel.submitReport(input)
                                busy = false
                                result.fold(
                                    onSuccess = { value ->
                                        successResult = SubmitReportResultHolder(
                                            value.reportId, value.matchesFound, value.alertSent
                                        )
                                    },
                                    onFailure = { error = it.message ?: "Could not submit report. Please try again." }
                                )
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
                else Text(
                    if (isMissing) "Submit missing alert" else "Submit found report",
                    fontWeight = FontWeight.Bold
                )
            }
            Text(
                "Submitting saves the report on this device, alerts nearby users within your radius, and runs photo matching. " +
                    "When Firebase is configured it also syncs to Firestore/Storage.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium
            )
            Spacer(Modifier.height(8.dp))
        }
    }

    successResult?.let { result ->
        AlertDialog(
            onDismissRequest = { successResult = null; onBack() },
            icon = { Icon(Icons.Filled.Favorite, contentDescription = null, tint = OrangePrimary) },
            title = { Text("Report submitted — thank you!") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        when {
                            result.matchesFound > 0 -> "We found ${result.matchesFound} possible photo match(es). Review them to help reunite this pet."
                            else -> "No possible matches yet — matching runs automatically as new opposite reports arrive."
                        }
                    )
                    if (result.alertSent) Text("Nearby users were alerted.")
                }
            },
            confirmButton = {
                Column {
                    if (result.matchesFound > 0) {
                        Button(onClick = { successResult = null; onOpenMatches() }) { Text("View possible matches") }
                    }
                    TextButton(onClick = { successResult = null; onOpenReport(result.reportId) }) {
                        Text("View this report")
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { successResult = null; onBack() }) { Text("Done") }
            }
        )
    }
}

private data class SubmitReportResultHolder(val reportId: String, val matchesFound: Int, val alertSent: Boolean)
