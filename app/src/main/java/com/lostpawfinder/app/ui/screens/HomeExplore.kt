package com.lostpawfinder.app.ui.screens

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.rememberCameraPositionState
import com.google.maps.android.compose.rememberMarkerState
import com.lostpawfinder.app.data.local.PetReportEntity
import com.lostpawfinder.app.data.local.ReportStatus
import com.lostpawfinder.app.data.local.ReportType
import com.lostpawfinder.app.data.repository.ReportFilter
import com.lostpawfinder.app.data.repository.ReportFilterCriteria
import com.lostpawfinder.app.data.repository.ReportSort
import com.lostpawfinder.app.ui.components.PawLogo
import com.lostpawfinder.app.ui.theme.OrangePrimary
import com.lostpawfinder.app.util.GeoUtils
import com.lostpawfinder.app.util.TimeUtils
import kotlinx.coroutines.launch

@Composable
fun HomeScreen(
    onOpenReport: (String) -> Unit,
    onReportMissing: () -> Unit,
    onReportFound: () -> Unit,
    onFindMyPet: () -> Unit,
    onExplore: () -> Unit,
    onAlerts: () -> Unit,
    viewModel: MainViewModel = hiltViewModel()
) {
    val user by viewModel.currentUser.collectAsState()
    val reports by viewModel.reports.collectAsState()
    val notifications by viewModel.notifications.collectAsState()
    val savedIds by viewModel.savedIds.collectAsState()
    val scope = rememberCoroutineScope()
    var search by remember { mutableStateOf("") }

    val missingNearby = reports.filter { it.reportType == ReportType.MISSING && it.status == ReportStatus.ACTIVE }
        .sortedBy { reportDistanceKm(user, it) }.take(5)
    val recentlyFound = reports.filter { it.reportType == ReportType.FOUND && it.status == ReportStatus.ACTIVE }
        .sortedByDescending { it.createdAt }.take(5)

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp),
        contentPadding = PaddingValues(top = 20.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                PawLogo(size = 52.dp)
                Spacer(Modifier.width(12.dp))
                Column {
                    Text("Lost Paw Finder", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
                    Text(
                        "Every Paw Deserves to Come Home.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = OrangePrimary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
        item {
            Column {
                val firstName = user?.name?.substringBefore(" ") ?: "friend"
                Text("Hello, $firstName 👋", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(4.dp))
                Text(
                    "Missing pets near ${user?.locationLabel ?: "you"} need their community. Acts of kindness reunite families.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        item {
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                placeholder = { Text("Search by name, breed, colour or area…") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = "Search") },
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { onExplore() }),
                modifier = Modifier.fillMaxWidth()
            )
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                HomeActionCard(
                    title = "Report Missing Pet",
                    subtitle = "Alert the neighbourhood",
                    icon = Icons.Filled.Pets,
                    container = MaterialTheme.colorScheme.primary,
                    content = Color.White,
                    modifier = Modifier.weight(1f),
                    onClick = onReportMissing
                )
                HomeActionCard(
                    title = "Report Found Pet",
                    subtitle = "Help them get home",
                    icon = Icons.Filled.Favorite,
                    container = OrangePrimary,
                    content = Color.White,
                    modifier = Modifier.weight(1f),
                    onClick = onReportFound
                )
            }
        }
        item {
            Button(
                onClick = onFindMyPet,
                modifier = Modifier.fillMaxWidth().height(54.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
            ) {
                Icon(Icons.Filled.Search, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Find My Pet — photo matching", fontWeight = FontWeight.Bold)
            }
        }
        item {
            SectionHeader("Missing pets nearby", "See all") { onExplore() }
        }
        if (missingNearby.isEmpty()) {
            item { EmptyState("No active missing-pet reports nearby yet.") }
        } else {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(missingNearby, key = { it.id }) { report ->
                        MiniReportCard(report, user) { onOpenReport(report.id) }
                    }
                }
            }
        }
        item {
            SectionHeader("Recently found pets", "See all") { onExplore() }
        }
        if (recentlyFound.isEmpty()) {
            item { EmptyState("No found-pet reports yet. Be the first to help one home.") }
        } else {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(recentlyFound, key = { it.id }) { report ->
                        MiniReportCard(report, user) { onOpenReport(report.id) }
                    }
                }
            }
        }
        item {
            SectionHeader("Community alerts", "All alerts") { onAlerts() }
        }
        if (notifications.isEmpty()) {
            item { EmptyState("No alerts yet. Nearby reports and matches will appear here.") }
        } else {
            items(notifications.take(3), key = { it.id }) { alert ->
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth().clickable { onAlerts() }
                ) {
                    Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.Top) {
                        Icon(
                            Icons.Filled.Notifications, contentDescription = null,
                            tint = OrangePrimary, modifier = Modifier.size(22.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(alert.title, fontWeight = FontWeight.Bold)
                            Text(
                                alert.message,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                TimeUtils.timeAgo(alert.createdAt),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
        item {
            Spacer(Modifier.height(4.dp))
            Box(
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer).padding(18.dp)
            ) {
                Column {
                    Text("How photo matching works", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "When a found pet is reported, Lost Paw Finder compares its photo on-device (colour, coat pattern, structure and details) against missing reports and suggests possible matches with an explainable score. It never auto-reunites pets — owners confirm.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        }
    }
}

@Composable
private fun HomeActionCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    container: Color,
    content: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = container, contentColor = content),
        modifier = modifier.clickable { onClick() }
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(28.dp))
            Spacer(Modifier.height(10.dp))
            Text(title, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun MiniReportCard(report: PetReportEntity, user: com.lostpawfinder.app.data.local.UserEntity?, onClick: () -> Unit) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.width(230.dp).clickable { onClick() }
    ) {
        Column {
            PetPhoto(
                photoPath = report.photoPath,
                animalType = report.animalType,
                modifier = Modifier.fillMaxWidth().height(132.dp)
            )
            Column(modifier = Modifier.padding(12.dp)) {
                Text(report.petName, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    "${report.animalType} • ${report.breed}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1, overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(6.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatusChip(report)
                    if (report.isSample) SampleChip()
                }
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.LocationOn, contentDescription = null, tint = OrangePrimary, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(3.dp))
                    Text(
                        "${GeoUtils.formatDistance(reportDistanceKm(user, report))} • ${report.locationLabel}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1, overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
fun ExploreScreen(
    onOpenReport: (String) -> Unit,
    onOpenMap: () -> Unit,
    viewModel: MainViewModel = hiltViewModel()
) {
    val user by viewModel.currentUser.collectAsState()
    val reports by viewModel.reports.collectAsState()
    val savedIds by viewModel.savedIds.collectAsState()
    val scope = rememberCoroutineScope()

    var query by remember { mutableStateOf("") }
    var typeFilter by remember { mutableStateOf("All") }
    var animalFilter by remember { mutableStateOf("All") }
    var distanceFilter by remember { mutableStateOf("Any distance") }
    var sort by remember { mutableStateOf("Newest") }
    var userLat by remember { mutableStateOf(user?.latitude ?: 40.785091) }
    var userLon by remember { mutableStateOf(user?.longitude ?: -73.968285) }
    var locationNote by remember { mutableStateOf<String?>(null) }

    androidx.compose.runtime.LaunchedEffect(user?.latitude) {
        userLat = user?.latitude ?: 40.785091
        userLon = user?.longitude ?: -73.968285
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            scope.launch {
                val loc = viewModel.currentLocation()
                if (loc != null) {
                    userLat = loc.latitude; userLon = loc.longitude
                    locationNote = "Using your current location for distances."
                } else {
                    locationNote = "Location unavailable right now — showing distances from ${user?.locationLabel ?: "Central Park Area"}."
                }
            }
        } else {
            locationNote = "Location permission denied — distances use ${user?.locationLabel ?: "Central Park Area"}."
        }
    }

    val criteria = ReportFilterCriteria(
        query = query,
        reportType = when (typeFilter) {
            "Missing" -> ReportType.MISSING
            "Found" -> ReportType.FOUND
            "Reunited" -> ReportStatus.REUNITED
            else -> null
        },
        animalType = animalFilter.takeIf { it != "All" },
        maxDistanceKm = when (distanceFilter) {
            "Within 2 km" -> 2
            "Within 5 km" -> 5
            "Within 15 km" -> 15
            "Within 50 km" -> 50
            else -> null
        },
        sort = if (sort == "Nearest") ReportSort.NEAREST else ReportSort.NEWEST
    )
    val filtered = ReportFilter.apply(reports, criteria, userLat, userLon)

    Scaffold(topBar = {
        ScreenTopBar("Explore pets", actions = {
            IconButton(onClick = onOpenMap) {
                Icon(Icons.Filled.Map, contentDescription = "Open map")
            }
        })
    }) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 20.dp),
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Search name, breed, colour, area…") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = "Search") },
                    singleLine = true,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Button(
                        onClick = {
                            if (viewModel.hasLocationPermission()) {
                                scope.launch {
                                    val loc = viewModel.currentLocation()
                                    if (loc != null) {
                                        userLat = loc.latitude; userLon = loc.longitude
                                        locationNote = "Using your current location for distances."
                                    } else {
                                        locationNote = "Could not get current location — check GPS and try again."
                                    }
                                }
                            } else {
                                permissionLauncher.launch(
                                    arrayOf(
                                        Manifest.permission.ACCESS_FINE_LOCATION,
                                        Manifest.permission.ACCESS_COARSE_LOCATION
                                    )
                                )
                            }
                        },
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Filled.LocationOn, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Use my location")
                    }
                    Button(
                        onClick = onOpenMap,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = OrangePrimary)
                    ) {
                        Icon(Icons.Filled.Map, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Map view")
                    }
                }
                if (locationNote != null) {
                    Spacer(Modifier.height(6.dp))
                    Text(locationNote!!, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            item {
                Text("Report type", fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(6.dp))
                FilterChipRow(listOf("All", "Missing", "Found", "Reunited"), typeFilter) { typeFilter = it }
            }
            item {
                Text("Animal", fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(6.dp))
                FilterChipRow(listOf("All", "Dog", "Cat", "Bird", "Other"), animalFilter) { animalFilter = it }
            }
            item {
                Text("Distance", fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(6.dp))
                FilterChipRow(
                    listOf("Any distance", "Within 2 km", "Within 5 km", "Within 15 km", "Within 50 km"),
                    distanceFilter
                ) { distanceFilter = it }
            }
            item {
                Text("Sort by", fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = sort == "Newest", onClick = { sort = "Newest" }, label = { Text("Newest") })
                    FilterChip(selected = sort == "Nearest", onClick = { sort = "Nearest" }, label = { Text("Nearest") })
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    "${filtered.size} report(s) found",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (filtered.isEmpty()) {
                item {
                    EmptyState(
                        "No reports match those filters. Try widening the distance or clearing the search.",
                        "Clear filters"
                    ) {
                        query = ""; typeFilter = "All"; animalFilter = "All"; distanceFilter = "Any distance"; sort = "Newest"
                    }
                }
            } else {
                items(filtered, key = { it.id }) { report ->
                    ReportCard(
                        report = report,
                        user = user,
                        isSaved = report.id in savedIds,
                        onClick = { onOpenReport(report.id) },
                        onToggleSave = {
                            scope.launch { viewModel.toggleSaved(report.id) }
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun MapScreen(
    onBack: () -> Unit,
    onOpenReport: (String) -> Unit,
    viewModel: MainViewModel = hiltViewModel()
) {
    val user by viewModel.currentUser.collectAsState()
    val reports by viewModel.reports.collectAsState()
    var animalFilter by remember { mutableStateOf("All") }
    var typeFilter by remember { mutableStateOf("Active") }

    val criteria = ReportFilterCriteria(
        reportType = when (typeFilter) {
            "Missing" -> ReportType.MISSING
            "Found" -> ReportType.FOUND
            else -> null
        },
        animalType = animalFilter.takeIf { it != "All" }
    )
    val filtered = ReportFilter.apply(
        reports.filter { it.status == ReportStatus.ACTIVE },
        criteria,
        user?.latitude ?: 40.785091,
        user?.longitude ?: -73.968285
    )

    Scaffold(topBar = { ScreenTopBar("Map of reports", onBack = onBack) }) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            Column(modifier = Modifier.padding(horizontal = 20.dp)) {
                Spacer(Modifier.height(8.dp))
                if (!viewModel.isMapsConfigured) {
                    InfoBanner(
                        "Google Maps needs a MAPS_API_KEY (see SETUP.md). Until it is added, " +
                            "locations are shown as a working list below with distances — tap any pet to open its report."
                    )
                    Spacer(Modifier.height(12.dp))
                }
                FilterChipRow(listOf("All", "Dog", "Cat", "Bird", "Other"), animalFilter) { animalFilter = it }
                Spacer(Modifier.height(8.dp))
                FilterChipRow(listOf("Active", "Missing", "Found"), typeFilter) { typeFilter = it }
                Spacer(Modifier.height(12.dp))
            }
            if (viewModel.isMapsConfigured) {
                val centerLat = user?.latitude ?: filtered.firstOrNull()?.latitude ?: 40.785091
                val centerLon = user?.longitude ?: filtered.firstOrNull()?.longitude ?: -73.968285
                val cameraState = rememberCameraPositionState {
                    position = CameraPosition.fromLatLngZoom(LatLng(centerLat, centerLon), 12f)
                }
                GoogleMap(
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    cameraPositionState = cameraState
                ) {
                    filtered.forEach { report ->
                        Marker(
                            state = rememberMarkerState(key = report.id, position = LatLng(report.latitude, report.longitude)),
                            title = "${report.petName} — ${report.animalType}",
                            snippet = "${report.locationLabel} • ${GeoUtils.formatDistance(reportDistanceKm(user, report))}",
                            onClick = {
                                onOpenReport(report.id)
                                true
                            }
                        )
                    }
                }
            }
            LazyColumn(
                modifier = Modifier.fillMaxWidth().weight(if (viewModel.isMapsConfigured) 0.45f else 1f)
                    .padding(horizontal = 20.dp),
                contentPadding = PaddingValues(top = 12.dp, bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Text(
                        if (viewModel.isMapsConfigured) "Reports on this map" else "Reports near you",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                if (filtered.isEmpty()) {
                    item { EmptyState("No reports in this area match the current filters.") }
                } else {
                    items(filtered, key = { it.id }) { report ->
                        ReportCard(report = report, user = user, isSaved = false, onClick = { onOpenReport(report.id) })
                    }
                }
            }
        }
    }
}
