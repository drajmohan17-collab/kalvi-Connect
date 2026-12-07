package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.AppLanguage
import com.example.data.Meeting
import com.example.data.MeetingRsvp
import com.example.data.MeetingType
import com.example.data.t
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.StatusPill
import com.example.ui.theme.InfoIndigo
import com.example.ui.theme.InfoIndigoContainer
import com.example.ui.theme.SuccessJade
import com.example.ui.theme.SuccessJadeContainer
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.WarningAmberContainer

@Composable
fun MeetingsScreen(
    language: AppLanguage,
    isBeoMode: Boolean,
    currentUserId: String,
    totalSchools: Int,
    meetings: List<Meeting>,
    rsvps: List<MeetingRsvp>,
    onScheduleMeeting: (String, String, MeetingType, String, String, String) -> Unit,
    onConfirmRsvp: (String) -> Unit
) {
    var showScheduleDialog by remember { mutableStateOf(false) }
    val rsvpsByMeeting = remember(rsvps) { rsvps.groupBy { it.meetingId } }

    Scaffold(
        floatingActionButton = {
            if (isBeoMode) {
                ExtendedFloatingActionButton(
                    onClick = { showScheduleDialog = true },
                    icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                    text = { Text(language.t("கூட்டம் / பயிற்சி அறிவி", "Schedule Event")) },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.testTag("schedule_meeting_fab")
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
            if (meetings.isEmpty()) {
                item {
                    EmptyStatePanel(
                        icon = Icons.Filled.Event,
                        title = language.t("கூட்டம் மற்றும் பயிற்சி விவரங்கள் இல்லை", "No meetings or trainings scheduled"),
                        subtitle = language.t(
                            "தலைமை ஆசிரியர் கூட்டங்கள் மற்றும் ஆசிரியர் பயிற்சி அட்டவணைகள் இங்கே அறிவிக்கப்படும்.",
                            "HM review meetings and teacher training schedules will appear here."
                        )
                    )
                }
            } else {
                items(meetings, key = { it.id }) { meeting ->
                    val type = MeetingType.fromRaw(meeting.meetingType)
                    val mRsvps = rsvpsByMeeting[meeting.id].orEmpty()
                    val userConfirmed = mRsvps.any { it.userId == currentUserId }
                    val (badgeBg, badgeFg) = when (type) {
                        MeetingType.TRAINING -> SuccessJadeContainer to SuccessJade
                        MeetingType.REVIEW -> WarningAmberContainer to WarningAmber
                        MeetingType.MEETING -> InfoIndigoContainer to InfoIndigo
                    }

                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                StatusPill(
                                    text = language.t(type.tamil, type.english),
                                    containerColor = badgeBg,
                                    contentColor = badgeFg
                                )
                                StatusPill(
                                    text = meeting.status,
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Text(
                                text = meeting.title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )

                            Text(
                                text = meeting.agenda,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Icon(Icons.Filled.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                                    Text(meeting.dateText, style = MaterialTheme.typography.labelMedium)
                                }
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Icon(Icons.Filled.Schedule, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                                    Text(meeting.timeText, style = MaterialTheme.typography.labelMedium)
                                }
                            }

                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Icon(Icons.Filled.LocationOn, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.secondary)
                                Text(meeting.venue, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (isBeoMode) {
                                    Text(
                                        text = language.t(
                                            "உறுதிசெய்த பள்ளிகள்: ${mRsvps.size} / $totalSchools",
                                            "Confirmed: ${mRsvps.size} / $totalSchools schools"
                                        ),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = SuccessJade,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                } else {
                                    Text(
                                        text = meeting.authorName,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                if (userConfirmed) {
                                    StatusPill(
                                        text = language.t("பங்கேற்பு உறுதி ✓", "Confirmed ✓"),
                                        containerColor = SuccessJadeContainer,
                                        contentColor = SuccessJade
                                    )
                                } else {
                                    Button(
                                        onClick = { onConfirmRsvp(meeting.id) },
                                        shape = RoundedCornerShape(12.dp),
                                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                        modifier = Modifier.testTag("rsvp_meeting_${meeting.id}")
                                    ) {
                                        Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(language.t("பங்கேற்பேன்", "Confirm RSVP"))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showScheduleDialog) {
        ScheduleMeetingDialog(
            language = language,
            onDismiss = { showScheduleDialog = false },
            onSave = { title, agenda, type, date, time, venue ->
                onScheduleMeeting(title, agenda, type, date, time, venue)
                showScheduleDialog = false
            }
        )
    }
}

@Composable
private fun ScheduleMeetingDialog(
    language: AppLanguage,
    onDismiss: () -> Unit,
    onSave: (String, String, MeetingType, String, String, String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var agenda by remember { mutableStateOf("") }
    var type by remember { mutableStateOf(MeetingType.MEETING) }
    var dateText by remember { mutableStateOf("2026-12-14") }
    var timeText by remember { mutableStateOf("10:30 AM") }
    var venue by remember { mutableStateOf("BRC Hall, Block Education Office") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(language.t("புதிய கூட்டம் / பயிற்சி", "Schedule Meeting / Training"), fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    MeetingType.entries.forEach { t ->
                        FilterChip(
                            selected = type == t,
                            onClick = { type = t },
                            label = { Text(language.t(t.tamil, t.english)) }
                        )
                    }
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(language.t("தலைப்பு *", "Title *")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("meeting_title_input")
                )
                OutlinedTextField(
                    value = agenda,
                    onValueChange = { agenda = it },
                    label = { Text(language.t("நிகழ்ச்சி நிரல் *", "Agenda *")) },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = dateText,
                        onValueChange = { dateText = it },
                        label = { Text(language.t("தேதி", "Date")) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = timeText,
                        onValueChange = { timeText = it },
                        label = { Text(language.t("நேரம்", "Time")) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = venue,
                    onValueChange = { venue = it },
                    label = { Text(language.t("இடம் *", "Venue *")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(title, agenda, type, dateText, timeText, venue) },
                enabled = title.trim().length >= 2 && venue.trim().length >= 2,
                modifier = Modifier.testTag("confirm_schedule_meeting_button")
            ) {
                Text(language.t("அறிவிப்பு அனுப்பு", "Schedule & Notify"))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(language.t("ரத்து", "Cancel")) }
        }
    )
}
