package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.filled.AddBusiness
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.HeadsetMic
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.ReportProblem
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AppLanguage
import com.example.data.BeoZone
import com.example.data.Circular
import com.example.data.Grievance
import com.example.data.Meeting
import com.example.data.School
import com.example.data.SubmissionStatus
import com.example.data.TaskAssignment
import com.example.data.TaskSubmission
import com.example.data.UserProfile
import com.example.data.UserRole
import com.example.data.t
import com.example.ui.components.ComplianceRing
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.MetricStatCard
import com.example.ui.components.SectionHeaderRow
import com.example.ui.components.StatusPill
import com.example.ui.components.formatTimestamp
import com.example.ui.theme.InfoIndigo
import com.example.ui.theme.InfoIndigoContainer
import com.example.ui.theme.PendingTerracotta
import com.example.ui.theme.PendingTerracottaContainer
import com.example.ui.theme.SaffronSecondary
import com.example.ui.theme.SuccessJade
import com.example.ui.theme.SuccessJadeContainer
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.WarningAmberContainer

enum class AppModuleRoute {
    DASHBOARD,
    CIRCULARS,
    TASKS_ASSIGNMENT,
    TASK_STATUS_PENDING,
    MEETINGS,
    GRIEVANCES,
    NOTIFICATIONS,
    DOWNLOADS,
    PROFILE,
    AUDIO_MEET,
    ADMIN_CONTROL
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BeoDashboardScreen(
    language: AppLanguage,
    effectiveRole: UserRole,
    actualRole: UserRole,
    selectedZoneFilter: BeoZone,
    onSelectZoneFilter: (BeoZone) -> Unit,
    isBusy: Boolean,
    profile: UserProfile,
    schools: List<School>,
    allSchoolsCount: Int,
    circulars: List<Circular>,
    tasks: List<TaskAssignment>,
    submissions: List<TaskSubmission>,
    meetings: List<Meeting>,
    grievances: List<Grievance>,
    unreadNotifications: Int,
    pendingApprovalsCount: Int,
    liveAudioMeetsCount: Int,
    onInitialize100Schools: () -> Unit,
    onNavigate: (AppModuleRoute) -> Unit
) {
    val isBeoMode = effectiveRole.isAdmin
    val expectedTarget = when {
        effectiveRole == UserRole.BEO_1 || (effectiveRole == UserRole.MAIN_ADMIN && selectedZoneFilter == BeoZone.BEO_1) -> 50
        effectiveRole == UserRole.BEO_2 || (effectiveRole == UserRole.MAIN_ADMIN && selectedZoneFilter == BeoZone.BEO_2) -> 50
        else -> 100
    }
    val totalSchools = if (schools.isNotEmpty()) schools.size else expectedTarget
    val latestTask = tasks.firstOrNull { it.status == "OPEN" } ?: tasks.firstOrNull()
    val latestTaskSubmissions = if (latestTask != null) {
        submissions.filter { it.taskId == latestTask.id }
    } else {
        submissions
    }
    val submittedSchoolCodes = latestTaskSubmissions.map { it.schoolCode }.toSet()
    val submittedCount = submittedSchoolCodes.size
    val pendingCount = (totalSchools - submittedCount).coerceAtLeast(0)
    val complianceProgress = if (totalSchools > 0) submittedCount.toFloat() / totalSchools.toFloat() else 0f
    val openGrievances = grievances.count { it.status != "RESOLVED" }

    val rolePillText = when (effectiveRole) {
        UserRole.MAIN_ADMIN -> language.t("முதன்மை நிர்வாகி • 2 BEO (100 பள்ளிகள்)", "MAIN ADMIN • 2 BEO (100 SCHOOLS)")
        UserRole.BEO_1 -> language.t("BEO-1 நிர்வாகம் • பள்ளிகள் 1–50", "BEO-1 ADMIN • SCHOOLS 1–50")
        UserRole.BEO_2 -> language.t("BEO-2 நிர்வாகம் • பள்ளிகள் 51–100", "BEO-2 ADMIN • SCHOOLS 51–100")
        UserRole.TEACHER -> language.t("ஆசிரியர் பகுதி • ${profile.permanentSchoolNo}", "TEACHER • ${profile.permanentSchoolNo}")
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Hero Status Banner with Compliance Ring
        item {
            Card(
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier.fillMaxWidth(),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    Image(
                        painter = painterResource(id = R.drawable.img_dashboard_banner_1796573679177),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.matchParentSize()
                    )
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        Color(0xEC084A3B),
                                        Color(0xDE0B5D4B),
                                        Color(0xCC0D4238)
                                    )
                                )
                            )
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            StatusPill(
                                text = rolePillText,
                                containerColor = Color(0x33F4BC62),
                                contentColor = Color(0xFFFFE7B8)
                            )
                            Text(
                                text = profile.fullName.ifBlank {
                                    language.t("வட்டாரக் கல்வி அலுவலர்", "Block Educational Officer")
                                },
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (isBeoMode) {
                                    language.t(
                                        "$totalSchools பள்ளிகள் கட்டுப்பாட்டில் • ${tasks.size} பணிகள்",
                                        "$totalSchools Schools Controlled • ${tasks.size} Tasks"
                                    )
                                } else {
                                    "${profile.schoolName} (${profile.beoZone})"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.88f),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (latestTask != null) {
                                Text(
                                    text = language.t(
                                        "தற்போதைய பணி: ${latestTask.title}",
                                        "Active Task: ${latestTask.title}"
                                    ),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color(0xFFFFD88A),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        ComplianceRing(
                            progress = complianceProgress,
                            centerPrimary = "${(complianceProgress * 100).toInt()}%",
                            centerSecondary = "$submittedCount/$totalSchools",
                            activeColor = Color(0xFFF4BC62),
                            trackColor = Color.White.copy(alpha = 0.22f),
                            size = 90.dp
                        )
                    }
                }
            }
        }

        // 1b. Main Admin Zone Switcher (All 100 | BEO-1 1-50 | BEO-2 51-100)
        if (effectiveRole == UserRole.MAIN_ADMIN) {
            item {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        BeoZone.ALL to language.t("அனைத்து 100", "All 100"),
                        BeoZone.BEO_1 to language.t("BEO-1 (1–50)", "BEO-1 (1–50)"),
                        BeoZone.BEO_2 to language.t("BEO-2 (51–100)", "BEO-2 (51–100)")
                    ).forEach { (zone, label) ->
                        FilterChip(
                            selected = selectedZoneFilter == zone,
                            onClick = { onSelectZoneFilter(zone) },
                            label = { Text(label) },
                            modifier = Modifier.testTag("dashboard_zone_filter_${zone.name.lowercase()}")
                        )
                    }
                }
            }
        }

        // 2. One-Tap 100 Schools (50 BEO-1 + 50 BEO-2) Initializer
        if (actualRole == UserRole.MAIN_ADMIN && allSchoolsCount == 0) {
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = WarningAmberContainer),
                    border = BorderStroke(1.dp, SaffronSecondary.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Filled.AddBusiness, contentDescription = null, tint = WarningAmber)
                            Text(
                                text = language.t(
                                    "100 பள்ளிகள் (50 BEO-1 + 50 BEO-2) அமைக்கவும்",
                                    "Initialize 100 Schools (50 BEO-1 + 50 BEO-2)"
                                ),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF472A00)
                            )
                        }
                        Text(
                            text = language.t(
                                "நிரந்தர பள்ளி எண்களுடன் (TN-B1-001..050, TN-B2-051..100) 100 பள்ளிகளை ஒரே தட்டில் மேகக்கணியில் அமைக்கவும்.",
                                "Seed 100 schools with Permanent School Numbers split across BEO-1 (1–50) and BEO-2 (51–100) in one tap."
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFF5D3A00)
                        )
                        Button(
                            onClick = onInitialize100Schools,
                            enabled = !isBusy,
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("seed_100_schools_button")
                        ) {
                            if (isBusy) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    strokeWidth = 2.dp
                                )
                                Spacer(Modifier.width(8.dp))
                            }
                            Text(language.t("100 பள்ளிகளை இப்போது அமைக்கவும்", "Initialize 100 Schools Now"))
                        }
                    }
                }
            }
        }

        // 3. Key KPI Cards
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MetricStatCard(
                    title = language.t("அனுப்பிய பள்ளிகள்", "Submitted"),
                    value = "$submittedCount",
                    subtitle = language.t("வரிசைக்கிரம அறிக்கைகள்", "Latest active task"),
                    icon = Icons.Filled.CheckCircle,
                    accentColor = SuccessJade,
                    containerColor = SuccessJadeContainer,
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onNavigate(AppModuleRoute.TASKS_ASSIGNMENT) }
                )
                MetricStatCard(
                    title = language.t("அனுப்பாத பள்ளிகள்", "Pending Schools"),
                    value = "$pendingCount",
                    subtitle = language.t("உடனே கண்டறிய தட்டவும்", "Tap to view missing"),
                    icon = Icons.Filled.ReportProblem,
                    accentColor = PendingTerracotta,
                    containerColor = PendingTerracottaContainer,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("pending_schools_kpi_card")
                        .clickable { onNavigate(AppModuleRoute.TASK_STATUS_PENDING) }
                )
            }
        }

        // 4. Featured Action Cards: Free 4-Hour Audio Meet + Approvals / 2 BEO Control
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(
                        1.5.dp,
                        if (liveAudioMeetsCount > 0) SuccessJade else MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("tile_audio_meet")
                        .clickable { onNavigate(AppModuleRoute.AUDIO_MEET) }
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(SuccessJadeContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Filled.HeadsetMic, contentDescription = null, tint = SuccessJade)
                            }
                            if (liveAudioMeetsCount > 0) {
                                StatusPill(
                                    text = "$liveAudioMeetsCount LIVE",
                                    containerColor = SuccessJadeContainer,
                                    contentColor = SuccessJade
                                )
                            }
                        }
                        Text(
                            text = language.t("4 மணி ஆடியோ கூட்டம்", "4-Hr Audio Meet"),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = language.t("இலவச கலந்துரையாடல் + Admin Control", "Free discussion with Admin controls"),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (isBeoMode) {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(
                            1.5.dp,
                            if (pendingApprovalsCount > 0) WarningAmber else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("tile_admin_control")
                            .clickable { onNavigate(AppModuleRoute.ADMIN_CONTROL) }
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(InfoIndigoContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Filled.AdminPanelSettings, contentDescription = null, tint = InfoIndigo)
                                }
                                if (pendingApprovalsCount > 0) {
                                    StatusPill(
                                        text = "$pendingApprovalsCount",
                                        containerColor = WarningAmberContainer,
                                        contentColor = WarningAmber
                                    )
                                }
                            }
                            Text(
                                text = if (effectiveRole == UserRole.MAIN_ADMIN) {
                                    language.t("ஒப்புதல் & 2 BEO கட்டுப்பாடு", "Approvals & 2 BEO")
                                } else {
                                    language.t("ஆசிரியர் ஒப்புதல்கள்", "Teacher Approvals")
                                },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = language.t(
                                    "நிரந்தர பள்ளி எண் & அனுமதி",
                                    "Permanent School No & approvals"
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // 5. All Core Modules Quick Launch Grid
        item {
            SectionHeaderRow(
                title = language.t("முகப்பு • அனைத்து வசதிகள்", "Home • All Modules"),
                trailingText = language.t("மேகக்கணி இணைப்பு", "Cloud Synced")
            )
        }

        item {
            val moduleItems = listOf(
                ModuleTile(
                    title = language.t("BEO சுற்றறிக்கை", "BEO Circulars"),
                    subtitle = "${circulars.size} ${language.t("செய்திகள்", "posts")}",
                    icon = Icons.Filled.Campaign,
                    tint = InfoIndigo,
                    bg = InfoIndigoContainer,
                    route = AppModuleRoute.CIRCULARS,
                    tag = "tile_circulars"
                ),
                ModuleTile(
                    title = language.t("பணி ஒதுக்கீடு", "Task Assign"),
                    subtitle = "${tasks.size} ${language.t("பணிகள்", "tasks")}",
                    icon = Icons.AutoMirrored.Filled.Assignment,
                    tint = MaterialTheme.colorScheme.primary,
                    bg = MaterialTheme.colorScheme.primaryContainer,
                    route = AppModuleRoute.TASKS_ASSIGNMENT,
                    tag = "tile_tasks"
                ),
                ModuleTile(
                    title = language.t("அனுப்பாத பள்ளிகள்", "Pending Status"),
                    subtitle = "$pendingCount ${language.t("நிலுவை", "pending")}",
                    icon = Icons.Filled.FactCheck,
                    tint = PendingTerracotta,
                    bg = PendingTerracottaContainer,
                    route = AppModuleRoute.TASK_STATUS_PENDING,
                    tag = "tile_pending"
                ),
                ModuleTile(
                    title = language.t("PDF / Excel பதிவிறக்கம்", "PDF / Excel"),
                    subtitle = language.t("XLS அறிக்கைகள்", "XLS & PDF"),
                    icon = Icons.Filled.Download,
                    tint = SuccessJade,
                    bg = SuccessJadeContainer,
                    route = AppModuleRoute.DOWNLOADS,
                    tag = "tile_downloads"
                ),
                ModuleTile(
                    title = language.t("கூட்டம் & பயிற்சி", "Meetings"),
                    subtitle = "${meetings.size} ${language.t("நிகழ்வுகள்", "events")}",
                    icon = Icons.Filled.Event,
                    tint = InfoIndigo,
                    bg = InfoIndigoContainer,
                    route = AppModuleRoute.MEETINGS,
                    tag = "tile_meetings"
                ),
                ModuleTile(
                    title = language.t("ஆசிரியர் குறைதீர்ப்பு", "Grievances"),
                    subtitle = "$openGrievances ${language.t("திறந்துள்ளது", "open")}",
                    icon = Icons.Filled.SupportAgent,
                    tint = WarningAmber,
                    bg = WarningAmberContainer,
                    route = AppModuleRoute.GRIEVANCES,
                    tag = "tile_grievances"
                ),
                ModuleTile(
                    title = language.t("உடனடி அறிவிப்புகள்", "Notifications"),
                    subtitle = if (unreadNotifications > 0) "$unreadNotifications ${language.t("புதியவை", "new")}" else language.t("நேரலை", "Live"),
                    icon = Icons.Filled.NotificationsActive,
                    tint = PendingTerracotta,
                    bg = PendingTerracottaContainer,
                    route = AppModuleRoute.NOTIFICATIONS,
                    tag = "tile_notifications"
                ),
                ModuleTile(
                    title = language.t("ஆசிரியர் சுயவிவரம்", "Teacher Profile"),
                    subtitle = profile.permanentSchoolNo.ifBlank { profile.schoolCode },
                    icon = Icons.Filled.Person,
                    tint = MaterialTheme.colorScheme.primary,
                    bg = MaterialTheme.colorScheme.primaryContainer,
                    route = AppModuleRoute.PROFILE,
                    tag = "tile_profile"
                )
            )

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                moduleItems.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        pair.forEach { tile ->
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag(tile.tag)
                                    .clickable { onNavigate(tile.route) }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(tile.bg),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = tile.icon,
                                            contentDescription = tile.title,
                                            tint = tile.tint,
                                            modifier = Modifier.size(21.dp)
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = tile.title,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = tile.subtitle,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 6. Chronological Live Feed of Incoming Reports
        item {
            SectionHeaderRow(
                title = language.t("சமீபத்திய அறிக்கைகள் (வரிசைக்கிரமம்)", "Recent Reports (Chronological)"),
                trailingText = "${submissions.size}"
            )
        }

        if (submissions.isEmpty()) {
            item {
                EmptyStatePanel(
                    icon = Icons.Filled.Dashboard,
                    title = language.t("இன்னும் அறிக்கைகள் பதிவேற்றப்படவில்லை", "No reports uploaded yet"),
                    subtitle = language.t(
                        "பணி ஒதுக்கீடு பகுதியில் புதிய பணியை உருவாக்கவும் அல்லது ஆசிரியர் அறிக்கையைப் பதிவேற்றவும்.",
                        "Create a task in Tasks or submit a school report to see chronological live updates here."
                    )
                )
            }
        } else {
            items(submissions.take(8), key = { it.id }) { sub ->
                val statusEnum = SubmissionStatus.fromRaw(sub.status)
                val (badgeBg, badgeFg) = when (statusEnum) {
                    SubmissionStatus.VERIFIED -> SuccessJadeContainer to SuccessJade
                    SubmissionStatus.NEEDS_REVISION -> PendingTerracottaContainer to PendingTerracotta
                    SubmissionStatus.SUBMITTED -> InfoIndigoContainer to InfoIndigo
                }
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.School,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "${sub.schoolCode} (${sub.beoZone}) • ${sub.schoolName}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            StatusPill(
                                text = language.t(statusEnum.tamil, statusEnum.english),
                                containerColor = badgeBg,
                                contentColor = badgeFg
                            )
                        }
                        Text(
                            text = "${sub.taskTitle} — ${sub.metricLabel}: ${sub.metricValue}" +
                                if (sub.secondaryMetricLabel.isNotBlank()) " | ${sub.secondaryMetricLabel}: ${sub.secondaryMetricValue}" else "",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = sub.teacherName,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = formatTimestamp(sub.updatedAt ?: sub.createdAt),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
            item {
                OutlinedButton(
                    onClick = { onNavigate(AppModuleRoute.DOWNLOADS) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(language.t("அனைத்தையும் Excel (.xls) / PDF ஆக பதிவிறக்கு", "Export All to Excel (.xls) / PDF"))
                }
            }
        }
    }
}

private data class ModuleTile(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val tint: Color,
    val bg: Color,
    val route: AppModuleRoute,
    val tag: String
)
