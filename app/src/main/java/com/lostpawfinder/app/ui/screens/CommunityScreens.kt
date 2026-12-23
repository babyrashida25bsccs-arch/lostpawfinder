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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Message
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Send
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
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.lostpawfinder.app.ui.theme.OrangePrimary
import com.lostpawfinder.app.util.GeoUtils
import com.lostpawfinder.app.util.TimeUtils
import kotlinx.coroutines.launch

@Composable
fun AlertsScreen(
    onOpenReport: (String) -> Unit,
    onOpenMatch: (String) -> Unit,
    onOpenChat: (String) -> Unit,
    standalone: Boolean = false,
    onBack: (() -> Unit)? = null,
    viewModel: MainViewModel = hiltViewModel()
) {
    val notifications by viewModel.notifications.collectAsState()
    val scope = rememberCoroutineScope()
    var feedback by remember { mutableStateOf<String?>(null) }

    @Composable
    fun content(modifier: Modifier) {
        LazyColumn(
            modifier = modifier.fillMaxSize().padding(horizontal = 20.dp),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(top = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (!standalone) {
                        Text("Alerts", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.ExtraBold)
                        Text(
                            "Nearby reports, sightings, matches and messages — all in one place.",
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    SuccessBanner(feedback)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                scope.launch {
                                    viewModel.markAllAlertsRead()
                                    feedback = "All alerts marked as read."
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = OrangePrimary)
                        ) { Text("Mark all read") }
                        OutlinedTextButtonClearRead {
                            scope.launch {
                                viewModel.clearReadAlerts()
                                feedback = "Read alerts cleared."
                            }
                        }
                    }
                }
            }
            if (notifications.isEmpty()) {
                item {
                    EmptyState("No notifications yet. Nearby missing/found reports, matches and sightings will appear here.")
                }
            } else {
                items(notifications, key = { it.id }) { alert ->
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (alert.isRead) MaterialTheme.colorScheme.surface
                            else MaterialTheme.colorScheme.primaryContainer
                        ),
                        modifier = Modifier.fillMaxWidth().clickable {
                            scope.launch { viewModel.markAlertRead(alert.id) }
                            when {
                                !alert.matchId.isNullOrBlank() -> onOpenMatch(alert.matchId)
                                !alert.conversationId.isNullOrBlank() -> onOpenChat(alert.conversationId)
                                alert.reportId.isNotBlank() -> onOpenReport(alert.reportId)
                            }
                        }
                    ) {
                        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.Top) {
                            Box(contentAlignment = Alignment.TopEnd) {
                                Icon(
                                    Icons.Filled.Notifications, contentDescription = null,
                                    tint = OrangePrimary, modifier = Modifier.size(24.dp)
                                )
                                if (!alert.isRead) {
                                    Box(
                                        modifier = Modifier.size(10.dp).clip(CircleShape)
                                            .background(OrangePrimary)
                                    )
                                }
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(alert.title, fontWeight = FontWeight.Bold)
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    alert.message,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 3,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    TimeUtils.timeAgo(alert.createdAt) + if (alert.isRead) " • Read" else " • New",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(
                                onClick = {
                                    scope.launch {
                                        viewModel.deleteAlert(alert.id)
                                        feedback = "Alert deleted."
                                    }
                                },
                                modifier = Modifier.size(38.dp)
                            ) {
                                Icon(
                                    Icons.Filled.Delete, contentDescription = "Delete alert",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (standalone) {
        Scaffold(topBar = { ScreenTopBar("Notification history", onBack = onBack) }) { padding ->
            content(Modifier.padding(padding))
        }
    } else {
        content(Modifier)
    }
}

@Composable
private fun OutlinedTextButtonClearRead(onClick: () -> Unit) {
    androidx.compose.material3.OutlinedButton(onClick = onClick, shape = RoundedCornerShape(12.dp)) {
        Text("Clear read")
    }
}

@Composable
fun ConversationsScreen(
    onBack: (() -> Unit)?,
    onOpenChat: (String) -> Unit,
    viewModel: MainViewModel = hiltViewModel()
) {
    val conversations by viewModel.conversations.collectAsState()
    val scope = rememberCoroutineScope()
    var toDelete by remember { mutableStateOf<String?>(null) }
    var feedback by remember { mutableStateOf<String?>(null) }

    Scaffold(topBar = { ScreenTopBar("Messages", onBack = onBack) }) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 20.dp),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(top = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item { SuccessBanner(feedback) }
            if (conversations.isEmpty()) {
                item {
                    EmptyState("No conversations yet. Message an owner from any pet report to start chatting here.")
                }
            } else {
                items(conversations, key = { it.id }) { convo ->
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier.fillMaxWidth().clickable { onOpenChat(convo.id) }
                    ) {
                        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.Top) {
                            Box(
                                modifier = Modifier.size(48.dp).clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Filled.Message, contentDescription = null, tint = OrangePrimary)
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(convo.reportTitle, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(convo.otherPartyName, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    convo.lastMessage,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    TimeUtils.timeAgo(convo.updatedAt),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = { toDelete = convo.id }, modifier = Modifier.size(38.dp)) {
                                Icon(
                                    Icons.Filled.Delete, contentDescription = "Delete conversation",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    toDelete?.let { convoId ->
        AlertDialog(
            onDismissRequest = { toDelete = null },
            title = { Text("Delete conversation?") },
            text = { Text("This removes the messages in this conversation.") },
            confirmButton = {
                Button(
                    onClick = {
                        scope.launch {
                            viewModel.deleteConversation(convoId)
                            feedback = "Conversation deleted."
                        }
                        toDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { toDelete = null }) { Text("Cancel") } }
        )
    }
}

@Composable
fun ChatScreen(
    conversationId: String,
    onBack: () -> Unit,
    onOpenReport: (String) -> Unit,
    viewModel: MainViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val user by viewModel.currentUser.collectAsState()
    val conversation by viewModel.observeConversation(conversationId).collectAsState(initial = null)
    val messages by viewModel.observeMessages(conversationId).collectAsState(initial = emptyList())
    var draft by remember { mutableStateOf("") }
    var sending by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            ScreenTopBar(
                title = conversation?.let { "${it.otherPartyName}" } ?: "Conversation",
                onBack = onBack,
                actions = {
                    val phone = conversation?.otherPartyPhone
                    if (!phone.isNullOrBlank()) {
                        IconButton(onClick = {
                            context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phone")))
                        }) { Icon(Icons.Filled.Call, contentDescription = "Call $phone") }
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp)
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        conversation?.reportTitle ?: "Pet conversation",
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f)
                    )
                    val reportId = conversation?.reportId
                    if (!reportId.isNullOrBlank()) {
                        Text(
                            "View report",
                            color = OrangePrimary,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.clickable { onOpenReport(reportId) }.padding(6.dp)
                        )
                    }
                }
            }
            if (conversation == null) {
                Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = OrangePrimary)
                }
            } else if (messages.isEmpty()) {
                Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Text(
                        "No messages yet. Say hello — every message helps a pet get home.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    reverseLayout = true
                ) {
                    items(messages.reversed(), key = { it.id }) { message ->
                        val mine = message.senderId == user?.id
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = if (mine) Arrangement.End else Arrangement.Start
                        ) {
                            Surface(
                                shape = RoundedCornerShape(
                                    topStart = 18.dp, topEnd = 18.dp,
                                    bottomStart = if (mine) 18.dp else 4.dp,
                                    bottomEnd = if (mine) 4.dp else 18.dp
                                ),
                                color = if (mine) OrangePrimary else MaterialTheme.colorScheme.surfaceVariant,
                                contentColor = if (mine) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.widthIn(max = 300.dp)
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    if (!mine) {
                                        Text(message.senderName, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                        Spacer(Modifier.height(2.dp))
                                    }
                                    Text(message.text)
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        TimeUtils.timeAgo(message.createdAt),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (mine) Color.White.copy(alpha = 0.8f) else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    placeholder = { Text("Write a message…") },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(24.dp),
                    singleLine = true
                )
                Button(
                    onClick = {
                        val text = draft.trim()
                        if (text.isNotEmpty()) {
                            sending = true
                            scope.launch {
                                viewModel.sendMessage(conversationId, text)
                                draft = ""
                                sending = false
                            }
                        }
                    },
                    enabled = !sending && draft.isNotBlank(),
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = OrangePrimary),
                    modifier = Modifier.size(52.dp),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)
                ) {
                    Icon(Icons.Filled.Send, contentDescription = "Send message")
                }
            }
        }
    }
}

@Composable
fun SightingScreen(
    reportId: String,
    onBack: () -> Unit,
    viewModel: MainViewModel = hiltViewModel()
) {
    val scope = rememberCoroutineScope()
    val report by viewModel.observeReport(reportId).collectAsState(initial = null)
    val user by viewModel.currentUser.collectAsState()

    var locationLabel by remember { mutableStateOf(user?.locationLabel ?: "Central Park Area") }
    var latText by remember { mutableStateOf((user?.latitude ?: 40.785091).toString()) }
    var lonText by remember { mutableStateOf((user?.longitude ?: -73.968285).toString()) }
    var note by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var success by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }

    Scaffold(topBar = { ScreenTopBar("Report a sighting", onBack = onBack) }) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                "Seen ${report?.petName ?: "this pet"}?",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                "Tell the owner where and when. Please do not chase the pet — note the place and time instead.",
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            ErrorBanner(error)
            SuccessBanner(success)
            LocationFields(
                label = locationLabel, onLabelChange = { locationLabel = it },
                latText = latText, onLatChange = { latText = it },
                lonText = lonText, onLonChange = { lonText = it },
                viewModel = viewModel
            )
            LabeledField("What did you see? *", note, { note = it }, "e.g. Walking south toward the fountain, wearing a teal collar", singleLine = false)
            Button(
                onClick = {
                    val lat = latText.toDoubleOrNull()
                    val lon = lonText.toDoubleOrNull()
                    when {
                        locationLabel.isBlank() -> error = "Please enter the sighting location."
                        note.isBlank() -> error = "Please describe what you saw."
                        lat == null || lon == null || !GeoUtils.isValidCoordinate(lat, lon) ->
                            error = "Enter valid latitude/longitude (or pick an area preset)."
                        else -> {
                            busy = true; error = null
                            scope.launch {
                                val result = viewModel.addSighting(reportId, locationLabel, lat, lon, note)
                                busy = false
                                result.fold(
                                    onSuccess = {
                                        success = "Thank you! Your sighting was shared with the owner."
                                        note = ""
                                    },
                                    onFailure = { error = it.message ?: "Could not send sighting." }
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
                else Text("Send sighting", fontWeight = FontWeight.Bold)
            }
            if (success != null) {
                OutlinedButton(onClick = onBack, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
                    Text("Back to pet report")
                }
            }
        }
    }
}
