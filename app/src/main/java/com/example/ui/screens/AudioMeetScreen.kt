package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.HeadsetMic
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.PanTool
import androidx.compose.material.icons.filled.PersonRemove
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AppLanguage
import com.example.data.AudioMeetParticipant
import com.example.data.AudioMeetRoom
import com.example.data.UserRole
import com.example.data.t
import com.example.ui.theme.ErrorCrimson
import com.example.ui.theme.InfoIndigo
import com.example.ui.theme.InfoIndigoContainer
import com.example.ui.theme.PendingTerracotta
import com.example.ui.theme.PendingTerracottaContainer
import com.example.ui.theme.SuccessJade
import com.example.ui.theme.SuccessJadeContainer
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.WarningAmberContainer
import kotlinx.coroutines.delay

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AudioMeetScreen(
    language: AppLanguage,
    effectiveRole: UserRole,
    actualRole: UserRole,
    currentUserId: String,
    isBusy: Boolean,
    audioMeets: List<AudioMeetRoom>,
    participants: List<AudioMeetParticipant>,
    onCreateAudioMeet: (title: String, agenda: String, beoZone: String, maxMinutes: Long, customUrl: String) -> Unit,
    onUpdateControls: (AudioMeetRoom, Boolean, Boolean, Boolean, String) -> Unit,
    onJoinMeet: (AudioMeetRoom, (String) -> Unit) -> Unit,
    onLeaveMeet: (String) -> Unit,
    onToggleSelfMute: (AudioMeetParticipant, AudioMeetRoom) -> Unit,
    onToggleSelfRaiseHand: (AudioMeetParticipant) -> Unit,
    onAdminControlParticipant: (AudioMeetParticipant, Boolean, Boolean, Boolean) -> Unit
) {
    val context = LocalContext.current
    var showCreateDialog by remember { mutableStateOf(false) }
    var nowEpochSeconds by remember { mutableLongStateOf(System.currentTimeMillis() / 1000L) }

    LaunchedEffect(Unit) {
        while (true) {
            nowEpochSeconds = System.currentTimeMillis() / 1000L
            delay(1000L)
        }
    }

    val liveMeets = audioMeets.filter { it.status == "LIVE" }
    val pastMeets = audioMeets.filter { it.status != "LIVE" }
    val canHost = effectiveRole.isAdmin

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            if (canHost) {
                ExtendedFloatingActionButton(
                    onClick = { showCreateDialog = true },
                    icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                    text = {
                        Text(language.t("புதிய 4 மணி ஆடியோ கூட்டம்", "Start 4-Hr Audio Meet"))
                    },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.testTag("start_audio_meet_fab")
                )
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Free 4-Hour Audio Meet Info Banner
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.HeadsetMic,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = language.t(
                                    "இலவச 4 மணி நேர ஆடியோ கலந்துரையாடல்",
                                    "Free 4-Hour Audio Discussion Room"
                                ),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = language.t(
                                    "Mute All, அறைப் பூட்டு (Lock), கை உயர்த்து (Raise Hand) & Admin கட்டுப்பாடுடன் 100 பள்ளிகளும் இலவசமாக 4 மணி நேரம் பேசலாம்.",
                                    "Includes Mute All, Lock Room, Raise Hand queue, Kick controls & free 240-minute live WebRTC audio bridge."
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            if (liveMeets.isEmpty()) {
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.RecordVoiceOver,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(40.dp)
                            )
                            Text(
                                text = language.t(
                                    "தற்போது நேரலை ஆடியோ கூட்டம் இல்லை",
                                    "No Live Audio Meet Right Now"
                                ),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (canHost) {
                                    language.t(
                                        "கீழே உள்ள '+ புதிய 4 மணி ஆடியோ கூட்டம்' பொத்தானை அழுத்தி உடனடியாகத் தொடங்கவும்.",
                                        "Tap '+ Start 4-Hr Audio Meet' below to launch an instant audio discussion room."
                                    )
                                } else {
                                    language.t(
                                        "BEO அல்லது Main Admin ஆடியோ கூட்டத்தைத் தொடங்கியவுடன் இங்கே நேரலையில் தோன்றும்.",
                                        "When your BEO or Main Admin starts an audio discussion, it will appear live here."
                                    )
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(liveMeets, key = { it.id }) { meet ->
                    val roomParticipants = participants.filter { it.meetId == meet.id && !it.kicked }
                    val myParticipant = participants.firstOrNull { it.meetId == meet.id && it.userId == currentUserId }
                    val isRoomAdmin = actualRole == UserRole.MAIN_ADMIN ||
                        (effectiveRole.isAdmin && meet.hostId == currentUserId)

                    LiveAudioMeetCard(
                        language = language,
                        currentUserId = currentUserId,
                        meet = meet,
                        nowEpochSeconds = nowEpochSeconds,
                        participants = roomParticipants,
                        myParticipant = myParticipant,
                        isRoomAdmin = isRoomAdmin,
                        isBusy = isBusy,
                        onOpenCallUrl = { url ->
                            runCatching {
                                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
                                context.startActivity(intent)
                            }.onFailure {
                                Toast.makeText(context, "Unable to open audio bridge link", Toast.LENGTH_SHORT).show()
                            }
                        },
                        onCopyLink = { url ->
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                            cm?.setPrimaryClip(ClipData.newPlainText("Audio Meet Link", url))
                            Toast.makeText(
                                context,
                                language.t("ஆடியோ இணைப்பு நகலெடுக்கப்பட்டது", "Audio Meet link copied"),
                                Toast.LENGTH_SHORT
                            ).show()
                        },
                        onUpdateControls = onUpdateControls,
                        onJoinMeet = onJoinMeet,
                        onLeaveMeet = onLeaveMeet,
                        onToggleSelfMute = onToggleSelfMute,
                        onToggleSelfRaiseHand = onToggleSelfRaiseHand,
                        onAdminControlParticipant = onAdminControlParticipant
                    )
                }
            }

            if (pastMeets.isNotEmpty()) {
                item {
                    Text(
                        text = language.t("முடிந்த ஆடியோ கூட்டங்கள்", "Completed Audio Meets"),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
                items(pastMeets.take(10), key = { it.id }) { meet ->
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = meet.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.weight(1f)
                                )
                                Surface(shape = RoundedCornerShape(6.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                                    Text(
                                        text = language.t("முடிந்தது", "ENDED"),
                                        style = MaterialTheme.typography.labelSmall,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Text(
                                text = "${meet.hostName} • ${meet.beoZone} • ${meet.maxDurationMinutes / 60}h max",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        CreateAudioMeetDialog(
            language = language,
            effectiveRole = effectiveRole,
            onDismiss = { showCreateDialog = false },
            onCreate = { title, agenda, zone, duration, url ->
                onCreateAudioMeet(title, agenda, zone, duration, url)
                showCreateDialog = false
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LiveAudioMeetCard(
    language: AppLanguage,
    currentUserId: String,
    meet: AudioMeetRoom,
    nowEpochSeconds: Long,
    participants: List<AudioMeetParticipant>,
    myParticipant: AudioMeetParticipant?,
    isRoomAdmin: Boolean,
    isBusy: Boolean,
    onOpenCallUrl: (String) -> Unit,
    onCopyLink: (String) -> Unit,
    onUpdateControls: (AudioMeetRoom, Boolean, Boolean, Boolean, String) -> Unit,
    onJoinMeet: (AudioMeetRoom, (String) -> Unit) -> Unit,
    onLeaveMeet: (String) -> Unit,
    onToggleSelfMute: (AudioMeetParticipant, AudioMeetRoom) -> Unit,
    onToggleSelfRaiseHand: (AudioMeetParticipant) -> Unit,
    onAdminControlParticipant: (AudioMeetParticipant, Boolean, Boolean, Boolean) -> Unit
) {
    val startSeconds = meet.createdAt?.seconds ?: nowEpochSeconds
    val maxSeconds = meet.maxDurationMinutes * 60L
    val remainingSeconds = (maxSeconds - (nowEpochSeconds - startSeconds)).coerceAtLeast(0L)
    val hrs = remainingSeconds / 3600L
    val mins = (remainingSeconds % 3600L) / 60L
    val secs = remainingSeconds % 60L
    val countdownText = "%02d:%02d:%02d".format(hrs, mins, secs)

    val wasKicked = myParticipant?.kicked == true

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.5.dp, SuccessJade.copy(alpha = 0.5f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Top badges: LIVE + Countdown + Zone + Lock
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(shape = RoundedCornerShape(8.dp), color = SuccessJadeContainer) {
                    Text(
                        text = language.t("● நேரலை (LIVE)", "● LIVE"),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = SuccessJade,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                Surface(shape = RoundedCornerShape(8.dp), color = InfoIndigoContainer) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Filled.Schedule, contentDescription = null, tint = InfoIndigo, modifier = Modifier.size(14.dp))
                        Text(
                            text = "$countdownText (${meet.maxDurationMinutes / 60}h)",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = InfoIndigo
                        )
                    }
                }
                Surface(shape = RoundedCornerShape(8.dp), color = WarningAmberContainer) {
                    Text(
                        text = meet.beoZone,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = WarningAmber,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                if (meet.roomLocked) {
                    Surface(shape = RoundedCornerShape(8.dp), color = PendingTerracottaContainer) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Filled.Lock, contentDescription = null, tint = PendingTerracotta, modifier = Modifier.size(13.dp))
                            Text(
                                text = language.t("பூட்டப்பட்டது", "LOCKED"),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = PendingTerracotta
                            )
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = meet.title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = meet.agenda,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "${language.t("நடத்துநர்", "Host")}: ${meet.hostName} (${meet.hostRole}) • ${language.t("அறை எண்", "Room")}: ${meet.roomCode}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Primary Join Audio Call + Copy Link Actions
            if (wasKicked && !isRoomAdmin) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = PendingTerracottaContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = language.t(
                            "நிர்வாகி உங்களை இந்த ஆடியோ கூட்டத்திலிருந்து வெளியேற்றியுள்ளார்.",
                            "You have been removed from this audio room by the Admin."
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = PendingTerracotta,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            onJoinMeet(meet) { url -> onOpenCallUrl(url) }
                        },
                        enabled = !isBusy && (!meet.roomLocked || isRoomAdmin || myParticipant != null),
                        colors = ButtonDefaults.buttonColors(containerColor = SuccessJade),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("join_audio_meet_${meet.id}")
                    ) {
                        Icon(Icons.Filled.HeadsetMic, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (myParticipant != null) {
                                language.t("ஆடியோ அழைப்பைத் திற", "Open Live Audio Call")
                            } else {
                                language.t("ஆடியோ கூட்டத்தில் இணை", "Join Live Audio Meet")
                            }
                        )
                    }
                    OutlinedButton(
                        onClick = { onCopyLink(meet.joinUrl) },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .height(50.dp)
                            .testTag("copy_audio_link_${meet.id}")
                    ) {
                        Icon(Icons.Filled.ContentCopy, contentDescription = "Copy Link", modifier = Modifier.size(18.dp))
                    }
                }
            }

            // Self Live Controls when joined
            if (myParticipant != null && !wasKicked) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    FlowRow(
                        modifier = Modifier.padding(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilledTonalButton(
                            onClick = { onToggleSelfMute(myParticipant, meet) },
                            modifier = Modifier.testTag("self_mute_toggle_${meet.id}")
                        ) {
                            Icon(
                                imageVector = if (myParticipant.muted) Icons.Filled.MicOff else Icons.Filled.Mic,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                if (myParticipant.muted) language.t("Unmute செய்", "Unmute")
                                else language.t("Mute செய்", "Mute")
                            )
                        }
                        FilledTonalButton(
                            onClick = { onToggleSelfRaiseHand(myParticipant) },
                            modifier = Modifier.testTag("self_raise_hand_${meet.id}")
                        ) {
                            Icon(Icons.Filled.PanTool, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                if (myParticipant.handRaised) language.t("கை இறக்கு", "Lower Hand")
                                else language.t("கை உயர்த்து", "Raise Hand")
                            )
                        }
                        OutlinedButton(
                            onClick = { onLeaveMeet(meet.id) },
                            modifier = Modifier.testTag("leave_audio_meet_${meet.id}")
                        ) {
                            Text(language.t("வெளியேறு", "Leave"))
                        }
                    }
                }
            }

            // ADMIN CONTROL CONSOLE (Main Admin or Room Host BEO)
            if (isRoomAdmin) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Filled.Security, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                            Text(
                                text = language.t("நிர்வாகி கட்டுப்பாடுகள் (Admin Controls)", "Live Admin Controls"),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        AdminControlSwitchRow(
                            title = language.t("அனைவரையும் Mute செய் (Mute All)", "Mute All Participants"),
                            checked = meet.allMuted,
                            testTag = "admin_mute_all_${meet.id}",
                            onCheckedChange = { checked ->
                                onUpdateControls(meet, checked, meet.roomLocked, if (checked) false else meet.allowUnmute, meet.status)
                            }
                        )
                        AdminControlSwitchRow(
                            title = language.t("அறையைப் பூட்டு (புதியவர் இணையத் தடை)", "Lock Room (Block New Joins)"),
                            checked = meet.roomLocked,
                            testTag = "admin_lock_room_${meet.id}",
                            onCheckedChange = { checked ->
                                onUpdateControls(meet, meet.allMuted, checked, meet.allowUnmute, meet.status)
                            }
                        )
                        AdminControlSwitchRow(
                            title = language.t("ஆசிரியர் தாமாக Unmute செய்ய அனுமதி", "Allow Teachers to Self-Unmute"),
                            checked = meet.allowUnmute,
                            testTag = "admin_allow_unmute_${meet.id}",
                            onCheckedChange = { checked ->
                                onUpdateControls(meet, meet.allMuted, meet.roomLocked, checked, meet.status)
                            }
                        )

                        Button(
                            onClick = {
                                onUpdateControls(meet, meet.allMuted, true, false, "ENDED")
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = ErrorCrimson),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                                .testTag("admin_end_meet_${meet.id}")
                        ) {
                            Icon(Icons.Filled.CallEnd, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(language.t("அனைவருக்கும் கூட்டத்தை முடி", "End Meeting for All"))
                        }
                    }
                }
            }

            // LIVE PARTICIPANTS ROSTER
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Text(
                text = language.t(
                    "இணைந்துள்ளவர்கள் (${participants.size})",
                    "Live Participants (${participants.size})"
                ),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold
            )

            if (participants.isEmpty()) {
                Text(
                    text = language.t("இன்னும் யாரும் இணையவில்லை", "No participants joined yet"),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    participants.forEach { p ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (p.handRaised) WarningAmberContainer.copy(alpha = 0.6f)
                                    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                )
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = if (p.muted) Icons.Filled.MicOff else Icons.Filled.Mic,
                                contentDescription = null,
                                tint = if (p.muted) PendingTerracotta else SuccessJade,
                                modifier = Modifier.size(18.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = p.fullName,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (p.handRaised) {
                                        Icon(
                                            imageVector = Icons.Filled.PanTool,
                                            contentDescription = "Hand Raised",
                                            tint = WarningAmber,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = "${p.schoolName} (${p.schoolCode}) • ${p.role}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            if (isRoomAdmin && p.userId != currentUserId) {
                                IconButton(
                                    onClick = { onAdminControlParticipant(p, !p.muted, false, false) },
                                    modifier = Modifier.testTag("admin_mute_user_${p.userId}")
                                ) {
                                    Icon(
                                        imageVector = if (p.muted) Icons.Filled.Mic else Icons.Filled.MicOff,
                                        contentDescription = if (p.muted) "Unmute" else "Mute",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                                IconButton(
                                    onClick = { onAdminControlParticipant(p, true, false, true) },
                                    modifier = Modifier.testTag("admin_kick_user_${p.userId}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.PersonRemove,
                                        contentDescription = "Kick",
                                        tint = ErrorCrimson
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminControlSwitchRow(
    title: String,
    checked: Boolean,
    testTag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.weight(1f)
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag)
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CreateAudioMeetDialog(
    language: AppLanguage,
    effectiveRole: UserRole,
    onDismiss: () -> Unit,
    onCreate: (title: String, agenda: String, zone: String, durationMins: Long, customUrl: String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var agenda by remember { mutableStateOf("") }
    var selectedZone by remember {
        mutableStateOf(
            when (effectiveRole) {
                UserRole.BEO_1 -> "BEO_1"
                UserRole.BEO_2 -> "BEO_2"
                else -> "ALL"
            }
        )
    }
    var durationMins by remember { mutableLongStateOf(240L) }
    var customUrl by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = language.t("புதிய 4 மணி ஆடியோ கூட்டம்", "Start Free 4-Hour Audio Meet"),
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(language.t("கூட்டத்தின் தலைப்பு *", "Meeting Title *")) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("audio_meet_title_input")
                )
                OutlinedTextField(
                    value = agenda,
                    onValueChange = { agenda = it },
                    label = { Text(language.t("விவாதக் குறிப்புகள்", "Discussion Agenda")) },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )

                if (effectiveRole == UserRole.MAIN_ADMIN) {
                    Text(
                        text = language.t("பங்கேற்கும் மண்டலம்", "Target Zone"),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(
                            "ALL" to language.t("அனைத்து 100", "All 100"),
                            "BEO_1" to "BEO-1 (1–50)",
                            "BEO_2" to "BEO-2 (51–100)"
                        ).forEach { (z, lbl) ->
                            FilterChip(
                                selected = selectedZone == z,
                                onClick = { selectedZone = z },
                                label = { Text(lbl) }
                            )
                        }
                    }
                }

                Text(
                    text = language.t("கால அளவு (அதிகபட்சம் 4 மணி - இலவசம்)", "Duration (Up to 4 Hours Free)"),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(60L to "1 Hr", 120L to "2 Hrs", 180L to "3 Hrs", 240L to "4 Hrs").forEach { (mins, lbl) ->
                        FilterChip(
                            selected = durationMins == mins,
                            onClick = { durationMins = mins },
                            label = { Text(lbl) }
                        )
                    }
                }

                OutlinedTextField(
                    value = customUrl,
                    onValueChange = { customUrl = it },
                    label = {
                        Text(
                            language.t(
                                "தனிப்பயன் அழைப்பு இணைப்பு (விருப்பம்)",
                                "Custom Call URL (Optional — auto-free WebRTC)"
                            )
                        )
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onCreate(title, agenda, selectedZone, durationMins, customUrl) },
                enabled = title.trim().length >= 2,
                modifier = Modifier.testTag("confirm_create_audio_meet_button")
            ) {
                Text(language.t("தொடங்கு", "Go Live"))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(language.t("ரத்து", "Cancel"))
            }
        }
    )
}
