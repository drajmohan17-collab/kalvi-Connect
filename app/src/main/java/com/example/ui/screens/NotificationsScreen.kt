package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.filled.AddAlert
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.AppLanguage
import com.example.data.NotificationItem
import com.example.data.t
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.StatusPill
import com.example.ui.components.formatTimestamp
import com.example.ui.theme.InfoIndigo
import com.example.ui.theme.InfoIndigoContainer
import com.example.ui.theme.PendingTerracotta
import com.example.ui.theme.PendingTerracottaContainer
import com.example.ui.theme.SuccessJade
import com.example.ui.theme.SuccessJadeContainer
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.WarningAmberContainer
import com.example.util.PushNotificationHelper

@Composable
fun NotificationsScreen(
    language: AppLanguage,
    isBeoMode: Boolean,
    notifications: List<NotificationItem>,
    onMarkAllRead: () -> Unit,
    onSendQuickBroadcast: (String, String) -> Unit
) {
    val context = LocalContext.current
    var hasPermission by remember { mutableStateOf(PushNotificationHelper.hasNotificationPermission(context)) }
    var showBroadcastDialog by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasPermission = granted
    }

    LaunchedEffect(notifications.size) {
        onMarkAllRead()
    }

    Scaffold(
        floatingActionButton = {
            if (isBeoMode) {
                ExtendedFloatingActionButton(
                    onClick = { showBroadcastDialog = true },
                    icon = { Icon(Icons.Filled.AddAlert, contentDescription = null) },
                    text = { Text(language.t("உடனடி அறிவிப்பு அனுப்பு", "Broadcast Alert")) },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.testTag("broadcast_notification_fab")
                )
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (!hasPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = WarningAmberContainer),
                        border = BorderStroke(1.dp, WarningAmber.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = language.t("உடனடி அறிவிப்பு அனுமதி", "Enable Instant Push Alerts"),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = language.t(
                                        "ஆசிரியர் செய்திகள் மற்றும் BEO சுற்றறிக்கைகள் உடனே திரையில் தோன்ற அனுமதி வழங்கவும்.",
                                        "Allow notifications so incoming teacher reports and BEO circulars alert you immediately."
                                    ),
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                            Spacer(Modifier.width(10.dp))
                            Button(
                                onClick = { permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
                                modifier = Modifier.testTag("enable_notifications_button")
                            ) {
                                Text(language.t("அனுமதி", "Allow"))
                            }
                        }
                    }
                }
            }

            if (notifications.isEmpty()) {
                item {
                    EmptyStatePanel(
                        icon = Icons.Filled.NotificationsActive,
                        title = language.t("அறிவிப்புகள் எதுவும் இல்லை", "No notifications yet"),
                        subtitle = language.t(
                            "புதிய சுற்றறிக்கைகள், அறிக்கை பதிவேற்றங்கள், மற்றும் குறைதீர்ப்பு செய்திகள் இங்கு உடனுக்குடன் தோன்றும்.",
                            "Real-time alerts for new circulars, teacher report uploads, and grievances will appear here instantly."
                        )
                    )
                }
            } else {
                items(notifications, key = { it.id }) { item ->
                    val (icon, bg, fg) = when (item.type) {
                        "CIRCULAR" -> Triple(Icons.Filled.Campaign, InfoIndigoContainer, InfoIndigo)
                        "TASK" -> Triple(Icons.AutoMirrored.Filled.Assignment, MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.primary)
                        "SUBMISSION" -> Triple(Icons.Filled.UploadFile, SuccessJadeContainer, SuccessJade)
                        "GRIEVANCE" -> Triple(Icons.Filled.SupportAgent, PendingTerracottaContainer, PendingTerracotta)
                        "MEETING" -> Triple(Icons.Filled.Event, InfoIndigoContainer, InfoIndigo)
                        else -> Triple(Icons.Filled.NotificationsActive, WarningAmberContainer, WarningAmber)
                    }

                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(bg),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(icon, contentDescription = item.type, tint = fg, modifier = Modifier.size(20.dp))
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    StatusPill(text = item.type, containerColor = bg, contentColor = fg)
                                    Text(
                                        text = formatTimestamp(item.createdAt),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = item.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = item.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "${item.senderName}" + if (!item.schoolName.isNullOrBlank()) " • ${item.schoolName}" else "",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showBroadcastDialog) {
        var title by remember { mutableStateOf("") }
        var message by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showBroadcastDialog = false },
            title = { Text(language.t("100 பள்ளிகளுக்கும் உடனடி அறிவிப்பு", "Instant Broadcast to All Schools"), fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text(language.t("அறிவிப்பு தலைப்பு *", "Alert Title *")) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = message,
                        onValueChange = { message = it },
                        label = { Text(language.t("செய்தி *", "Message *")) },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSendQuickBroadcast(title, message)
                        showBroadcastDialog = false
                    },
                    enabled = title.trim().isNotEmpty() && message.trim().isNotEmpty()
                ) {
                    Text(language.t("அனுப்பு", "Send Alert"))
                }
            },
            dismissButton = {
                TextButton(onClick = { showBroadcastDialog = false }) {
                    Text(language.t("ரத்து", "Cancel"))
                }
            }
        )
    }
}
