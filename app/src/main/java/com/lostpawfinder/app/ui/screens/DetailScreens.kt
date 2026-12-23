package com.lostpawfinder.app.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Message
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.lostpawfinder.app.data.local.MatchStatus
import com.lostpawfinder.app.data.local.PetReportEntity
import com.lostpawfinder.app.data.local.PhotoMatchEntity
import com.lostpawfinder.app.data.local.ReportStatus
import com.lostpawfinder.app.ui.theme.OrangePrimary
import com.lostpawfinder.app.util.GeoUtils
import com.lostpawfinder.app.util.TimeUtils
import kotlinx.coroutines.launch

@Composable
fun ReportDetailScreen(
    reportId: String,
    onBack: () -> Unit,
    onOpenChat: (String) -> Unit,
    onOpenSighting: (String) -> Unit,
    onOpenMatches: () -> Unit,
    viewModel: MainViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val user by viewModel.currentUser.collectAsState()
    val report by viewModel.observeReport(reportId).collectAsState(initial = null)
    val sightings by viewModel.observeSightings(reportId).collectAsState(initial = emptyList())
    val matches by viewModel.observeMatchesForReport(reportId).collectAsState(initial = emptyList())
    val savedIds by viewModel.savedIds.collectAsState()

    var showReunitedConfirm by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showAbuseDialog by remember { mutableStateOf(false) }
    var abuseReason by remember { mutableStateOf("") }
    var feedback by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }

    Scaffold(topBar = { ScreenTopBar("Pet report", onBack = onBack) }) { padding ->
        val current = report
        if (current == null) {
            Box(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(color = OrangePrimary)
                    Spacer(Modifier.height(12.dp))
                    Text("Loading report…")
                }
            }
            return@Scaffold
        }

        val isMine = current.ownerId == user?.id
        val isSaved = current.id in savedIds

        Column(
            modifier = Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            SuccessBanner(feedback)
            PetPhoto(
                photoPath = current.photoPath,
                animalType = current.animalType,
                contentDescription = "Photo of ${current.petName}",
                modifier = Modifier.fillMaxWidth().height(280.dp).clip(RoundedCornerShape(24.dp))
            )
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatusChip(current)
                if (current.isSample) SampleChip()
                Surface(shape = RoundedCornerShape(50), color = MaterialTheme.colorScheme.surfaceVariant) {
                    Text(
                        "${current.animalType} • ${current.breed}",
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }
            Column {
                Text(current.petName, style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.ExtraBold)
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.LocationOn, contentDescription = null, tint = OrangePrimary, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(
                        "${current.locationLabel} • ${GeoUtils.formatDistance(reportDistanceKm(user, current))}",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    "${if (current.reportType == "MISSING") "Last seen" else "Found"}: ${current.eventDateLabel} • Posted ${TimeUtils.timeAgo(current.createdAt)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    DetailRow("Breed", current.breed)
                    DetailRow("Age", current.age)
                    DetailRow("Colour", current.colour)
                    if (current.markings.isNotBlank()) DetailRow("Markings", current.markings)
                    if (current.identifyingFeatures.isNotBlank()) DetailRow("Identifying features", current.identifyingFeatures)
                    if (current.description.isNotBlank()) {
                        Spacer(Modifier.height(2.dp))
                        Text("About", fontWeight = FontWeight.Bold)
                        Text(current.description)
                    }
                }
            }

            Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Contact", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(current.contactName)
                    if (current.contactPhone.isNotBlank()) Text(current.contactPhone)
                    if (current.contactEmail.isNotBlank()) Text(current.contactEmail)
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (current.contactPhone.isNotBlank()) {
                            IconButton(
                                onClick = {
                                    val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${current.contactPhone}"))
                                    context.startActivity(intent)
                                },
                                modifier = Modifier.clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.surface)
                            ) { Icon(Icons.Filled.Call, contentDescription = "Call ${current.contactName}") }
                        }
                        if (current.contactEmail.isNotBlank()) {
                            IconButton(
                                onClick = {
                                    val intent = Intent(
                                        Intent.ACTION_SENDTO,
                                        Uri.parse("mailto:${current.contactEmail}")
                                    ).putExtra(Intent.EXTRA_SUBJECT, "About ${current.petName} on Lost Paw Finder")
                                    context.startActivity(intent)
                                },
                                modifier = Modifier.clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.surface)
                            ) { Icon(Icons.Filled.Email, contentDescription = "Email ${current.contactName}") }
                        }
                        Button(
                            onClick = {
                                scope.launch {
                                    busy = true
                                    val convoId = viewModel.getOrCreateConversation(current)
                                    busy = false
                                    onOpenChat(convoId)
                                }
                            },
                            enabled = !busy,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = OrangePrimary)
                        ) {
                            Icon(Icons.Filled.Message, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Message")
                        }
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = {
                        scope.launch {
                            val result = viewModel.toggleSaved(current.id)
                            feedback = result.fold(
                                onSuccess = { if (it) "Saved to your pets." else "Removed from saved pets." },
                                onFailure = { it.message }
                            )
                        }
                    },
                    modifier = Modifier.weight(1f).height(50.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(if (isSaved) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(if (isSaved) "Saved" else "Save")
                }
                OutlinedButton(
                    onClick = {
                        val shareText = buildString {
                            appendLine("${if (current.reportType == "MISSING") "Missing" else "Found"} pet: ${current.petName} (${current.animalType}, ${current.breed})")
                            appendLine("Colour: ${current.colour}")
                            if (current.markings.isNotBlank()) appendLine("Markings: ${current.markings}")
                            appendLine("Location: ${current.locationLabel}")
                            appendLine(current.description)
                            appendLine("Shared via Lost Paw Finder — Every Paw Deserves to Come Home.")
                        }
                        val intent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_SUBJECT, "${current.petName} — Lost Paw Finder")
                            putExtra(Intent.EXTRA_TEXT, shareText)
                        }
                        context.startActivity(Intent.createChooser(intent, "Share this report"))
                    },
                    modifier = Modifier.weight(1f).height(50.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Filled.Share, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Share")
                }
            }

            OutlinedButton(
                onClick = { onOpenSighting(current.id) },
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Filled.LocationOn, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text("I saw this pet — add a sighting", fontWeight = FontWeight.Bold)
            }

            if (matches.isNotEmpty()) {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth().clickable { onOpenMatches() }
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Possible photo matches", fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "${matches.size} possible match(es) found by on-device photo matching. Tap to review scores and contact details.",
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (isMine && current.status == ReportStatus.ACTIVE) {
                Button(
                    onClick = { showReunitedConfirm = true },
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                    shape = RoundedCornerShape(14.dp)
                ) { Text("Mark pet as reunited 🎉", fontWeight = FontWeight.Bold) }
            }

            Text("Community sightings (${sightings.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            if (sightings.isEmpty()) {
                Text(
                    "No sightings yet. If you think you have seen this pet, add one above.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                sightings.forEach { sighting ->
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(sighting.note)
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "${sighting.reporterName} • ${sighting.locationLabel} • ${TimeUtils.timeAgo(sighting.createdAt)}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = { showAbuseDialog = true }) {
                    Icon(Icons.Filled.Flag, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Report inappropriate post")
                }
                if (isMine) {
                    TextButton(onClick = { showDeleteConfirm = true }) {
                        Icon(Icons.Filled.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                        Spacer(Modifier.width(6.dp))
                        Text("Delete report", color = MaterialTheme.colorScheme.error)
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
        }
    }

    if (showReunitedConfirm) {
        AlertDialog(
            onDismissRequest = { showReunitedConfirm = false },
            title = { Text("Mark as reunited?") },
            text = { Text("This will close the active alert for ${report?.petName ?: "this pet"} and notify the community. This is a happy ending!") },
            confirmButton = {
                Button(onClick = {
                    showReunitedConfirm = false
                    scope.launch {
                        viewModel.updateReportStatus(reportId, ReportStatus.REUNITED)
                        feedback = "Marked as reunited. Welcome home!"
                    }
                }) { Text("Yes, reunited") }
            },
            dismissButton = { TextButton(onClick = { showReunitedConfirm = false }) { Text("Cancel") } }
        )
    }
    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete this report?") },
            text = { Text("This permanently removes the report, its sightings and matches. This cannot be undone.") },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        scope.launch {
                            viewModel.deleteReport(reportId)
                            onBack()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") } }
        )
    }
    if (showAbuseDialog) {
        AlertDialog(
            onDismissRequest = { showAbuseDialog = false },
            title = { Text("Report inappropriate post") },
            text = {
                Column {
                    Text("Why are you reporting this post? Your report is sent for community review.")
                    Spacer(Modifier.height(12.dp))
                    LabeledField("Reason", abuseReason, { abuseReason = it }, "e.g. Spam / unsafe content", singleLine = false)
                }
            },
            confirmButton = {
                Button(onClick = {
                    scope.launch {
                        viewModel.reportAbuse(reportId, abuseReason)
                        showAbuseDialog = false
                        abuseReason = ""
                        feedback = "Thanks — this post was flagged for review."
                    }
                }) { Text("Submit report") }
            },
            dismissButton = { TextButton(onClick = { showAbuseDialog = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth()) {
        Text(label, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(0.42f))
        Text(value, modifier = Modifier.weight(0.58f), color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
fun PhotoMatchesScreen(
    matchId: String?,
    onBack: (() -> Unit)?,
    onOpenReport: (String) -> Unit,
    onOpenChat: (String) -> Unit,
    onExplore: () -> Unit,
    viewModel: MainViewModel = hiltViewModel()
) {
    val scope = rememberCoroutineScope()
    val matches by viewModel.matches.collectAsState()
    val reports by viewModel.reports.collectAsState()
    var feedback by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }

    val visibleMatches = if (matchId == null) matches else matches.filter { it.id == matchId }

    Scaffold(topBar = { ScreenTopBar(if (matchId == null) "Possible matches" else "Match details", onBack = onBack) }) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            SuccessBanner(feedback)
            Text(
                "On-device photo matching compares missing and found photos by colour, coat pattern, structure and written details. Scores suggest possible matches — people always confirm.",
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = {
                        busy = true
                        scope.launch {
                            val count = viewModel.scanMatches()
                            busy = false
                            feedback = if (count > 0) "Scan complete: $count possible match(es) found." else "Scan complete: no new matches above the threshold."
                        }
                    },
                    enabled = !busy,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = OrangePrimary)
                ) {
                    if (busy) {
                        CircularProgressIndicator(color = androidx.compose.ui.graphics.Color.White, modifier = Modifier.size(20.dp))
                    } else {
                        Icon(Icons.Filled.Refresh, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Scan all reports now")
                    }
                }
                OutlinedButton(onClick = onExplore, shape = RoundedCornerShape(14.dp)) {
                    Icon(Icons.Filled.Search, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Search manually")
                }
            }
            if (visibleMatches.isEmpty()) {
                EmptyState(
                    "No possible matches yet. Matches appear automatically when a missing and a found photo are similar enough — or tap “Scan all reports now”.",
                    "Browse all reports"
                ) { onExplore() }
            } else {
                visibleMatches.forEach { match ->
                    val missing = reports.find { it.id == match.missingReportId }
                    val found = reports.find { it.id == match.foundReportId }
                    MatchCard(
                        match = match,
                        missing = missing,
                        found = found,
                        onOpenReport = onOpenReport,
                        onConfirm = {
                            scope.launch {
                                viewModel.updateMatchStatus(match.id, MatchStatus.CONFIRMED_BY_USERS)
                                feedback = "Match confirmed. Contact the owner to arrange reunion."
                            }
                        },
                        onReject = {
                            scope.launch {
                                viewModel.updateMatchStatus(match.id, MatchStatus.REJECTED)
                                feedback = "Match marked as not a match."
                            }
                        },
                        onContactMissingOwner = {
                            if (missing != null) {
                                scope.launch {
                                    val convoId = viewModel.getOrCreateConversation(missing)
                                    onOpenChat(convoId)
                                }
                            }
                        }
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun MatchCard(
    match: PhotoMatchEntity,
    missing: PetReportEntity?,
    found: PetReportEntity?,
    onOpenReport: (String) -> Unit,
    onConfirm: () -> Unit,
    onReject: () -> Unit,
    onContactMissingOwner: () -> Unit
) {
    val percent = (match.similarityScore.coerceIn(0f, 1f) * 100).toInt()
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Possible match — $percent%", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
                    Text(
                        when (match.status) {
                            MatchStatus.CONFIRMED_BY_USERS -> "Confirmed by users"
                            MatchStatus.REJECTED -> "Rejected"
                            else -> "Suggested — awaiting review"
                        },
                        color = OrangePrimary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Box(
                    modifier = Modifier.size(64.dp).clip(RoundedCornerShape(16.dp))
                        .background(OrangePrimary),
                    contentAlignment = Alignment.Center
                ) {
                    Text("$percent%", color = androidx.compose.ui.graphics.Color.White, fontWeight = FontWeight.ExtraBold, style = MaterialTheme.typography.titleMedium)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
               matchSide("Missing", missing, Modifier.weight(1f)) { if (missing != null) onOpenReport(missing.id) }
                matchSide("Found", found, Modifier.weight(1f)) { if (found != null) onOpenReport(found.id) }
            }
            ScoreBar("Fur colour", match.colourScore)
            ScoreBar("Coat pattern", match.textureScore)
            ScoreBar("Photo structure", match.structureScore)
            ScoreBar("Written details", match.metadataScore)
            Text(match.explanation, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onConfirm, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp)) {
                    Text("✅ This looks right")
                }
                OutlinedButton(onClick = onReject, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp)) {
                    Text("Not a match")
                }
            }
            OutlinedButton(
                onClick = onContactMissingOwner,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Filled.Message, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text("Contact the missing pet's owner")
            }
        }
    }
}

@Composable
private fun matchSide(label: String, report: PetReportEntity?, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Column(
        modifier = modifier.clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.surfaceVariant)
            .clickable { onClick() }.padding(10.dp)
    ) {
        Text(label.uppercase(), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = OrangePrimary)
        Spacer(Modifier.height(8.dp))
        if (report == null) {
            Text("Report unavailable")
        } else {
            PetPhoto(
                photoPath = report.photoPath,
                animalType = report.animalType,
                modifier = Modifier.fillMaxWidth().height(110.dp).clip(RoundedCornerShape(12.dp))
            )
            Spacer(Modifier.height(8.dp))
            Text(report.petName, fontWeight = FontWeight.Bold)
            Text(
                "${report.animalType} • ${report.breed}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(report.locationLabel, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
