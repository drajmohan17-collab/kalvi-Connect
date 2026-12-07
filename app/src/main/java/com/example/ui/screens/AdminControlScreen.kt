package com.example.ui.screens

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
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.HowToReg
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SupervisorAccount
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SecondaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AppLanguage
import com.example.data.ApprovalStatus
import com.example.data.BlockZoneConfig
import com.example.data.Grievance
import com.example.data.School
import com.example.data.TaskSubmission
import com.example.data.UserProfile
import com.example.data.UserRole
import com.example.data.t
import com.example.ui.theme.InfoIndigo
import com.example.ui.theme.InfoIndigoContainer
import com.example.ui.theme.PendingTerracotta
import com.example.ui.theme.PendingTerracottaContainer
import com.example.ui.theme.SuccessJade
import com.example.ui.theme.SuccessJadeContainer
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.WarningAmberContainer

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AdminControlScreen(
    language: AppLanguage,
    actualRole: UserRole,
    isBusy: Boolean,
    zoneConfig: BlockZoneConfig,
    managedUsers: List<UserProfile>,
    schools: List<School>,
    submissions: List<TaskSubmission>,
    grievances: List<Grievance>,
    onApproveOrReject: (UserProfile, ApprovalStatus, UserRole?) -> Unit,
    onSaveZoneConfig: (String, String, String, String, String, String) -> Unit,
    onUpdateSchoolPermanentNo: (School, String, String) -> Unit
) {
    val isMainAdmin = actualRole == UserRole.MAIN_ADMIN
    var selectedTab by remember { mutableIntStateOf(0) }
    var approvalFilter by remember { mutableStateOf("PENDING") }
    var schoolSearch by remember { mutableStateOf("") }
    var editingSchool by remember { mutableStateOf<School?>(null) }

    val tabs = if (isMainAdmin) {
        listOf(
            language.t("ஒப்புதல்கள்", "Approvals"),
            language.t("2 BEO கட்டுப்பாடு", "2 BEO Control"),
            language.t("நிரந்தர பள்ளி எண்", "Permanent Nos")
        )
    } else {
        listOf(
            language.t("ஆசிரியர் ஒப்புதல்கள்", "Teacher Approvals"),
            language.t("என் 50 பள்ளிகள்", "My 50 Schools")
        )
    }

    val pendingCount = managedUsers.count { it.approvalStatus == "PENDING" }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        SecondaryTabRow(
            selectedTabIndex = selectedTab.coerceAtMost(tabs.lastIndex),
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            tabs.forEachIndexed { idx, title ->
                val label = if (idx == 0 && pendingCount > 0) "$title ($pendingCount)" else title
                Tab(
                    selected = selectedTab == idx,
                    onClick = { selectedTab = idx },
                    text = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    modifier = Modifier.testTag("admin_control_tab_$idx")
                )
            }
        }

        when {
            selectedTab == 0 -> {
                // APPROVALS QUEUE
                val filteredUsers = managedUsers.filter { user ->
                    user.role != "MAIN_ADMIN" && when (approvalFilter) {
                        "PENDING" -> user.approvalStatus == "PENDING"
                        "APPROVED" -> user.approvalStatus == "APPROVED"
                        "REJECTED" -> user.approvalStatus == "REJECTED"
                        else -> true
                    }
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(
                                "PENDING" to language.t("நிலுவை ($pendingCount)", "Pending ($pendingCount)"),
                                "APPROVED" to language.t("அங்கீகரித்தது", "Approved"),
                                "REJECTED" to language.t("நிராகரித்தது", "Rejected")
                            ).forEach { (key, text) ->
                                FilterChip(
                                    selected = approvalFilter == key,
                                    onClick = { approvalFilter = key },
                                    label = { Text(text) },
                                    modifier = Modifier.testTag("approval_filter_${key.lowercase()}")
                                )
                            }
                        }
                    }

                    if (filteredUsers.isEmpty()) {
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
                                        imageVector = Icons.Filled.HowToReg,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(36.dp)
                                    )
                                    Text(
                                        text = language.t(
                                            "இந்தப் பிரிவில் கோரிக்கைகள் இல்லை",
                                            "No requests in this status"
                                        ),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    } else {
                        items(filteredUsers, key = { it.id.ifBlank { it.userId } }) { user ->
                            UserApprovalCard(
                                language = language,
                                user = user,
                                isMainAdmin = isMainAdmin,
                                isBusy = isBusy,
                                onApproveOrReject = onApproveOrReject
                            )
                        }
                    }
                }
            }

            isMainAdmin && selectedTab == 1 -> {
                // MAIN ADMIN: 2 BEO CONTROL & COMPARISON
                TwoBeoControlTab(
                    language = language,
                    isBusy = isBusy,
                    zoneConfig = zoneConfig,
                    schools = schools,
                    submissions = submissions,
                    grievances = grievances,
                    onSaveZoneConfig = onSaveZoneConfig
                )
            }

            else -> {
                // PERMANENT SCHOOL NUMBERS DIRECTORY (Main Admin: 100 schools, BEO-1/2: their 50 schools)
                val visibleSchools = schools.filter { s ->
                    val inZone = isMainAdmin || s.beoZone == actualRole.assignedZone.name
                    val matchesSearch = schoolSearch.isBlank() ||
                        s.permanentSchoolNo.contains(schoolSearch, ignoreCase = true) ||
                        s.schoolCode.contains(schoolSearch, ignoreCase = true) ||
                        s.schoolName.contains(schoolSearch, ignoreCase = true) ||
                        s.schoolNameTa.contains(schoolSearch, ignoreCase = true)
                    inZone && matchesSearch
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        OutlinedTextField(
                            value = schoolSearch,
                            onValueChange = { schoolSearch = it },
                            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                            label = {
                                Text(
                                    language.t(
                                        "நிரந்தர பள்ளி எண் / பள்ளி பெயர் தேடு",
                                        "Search Permanent School No / Name"
                                    )
                                )
                            },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("permanent_school_search")
                        )
                    }

                    items(visibleSchools, key = { it.id.ifBlank { it.schoolCode } }) { school ->
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (school.beoZone == "BEO_2") InfoIndigoContainer else MaterialTheme.colorScheme.primaryContainer
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.School,
                                        contentDescription = null,
                                        tint = if (school.beoZone == "BEO_2") InfoIndigo else MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = SuccessJadeContainer
                                        ) {
                                            Text(
                                                text = school.permanentSchoolNo.ifBlank { school.schoolCode },
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = SuccessJade,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = if (school.beoZone == "BEO_2") InfoIndigoContainer else WarningAmberContainer
                                        ) {
                                            Text(
                                                text = school.beoZone,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = if (school.beoZone == "BEO_2") InfoIndigo else WarningAmber,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = if (language == AppLanguage.TAMIL) school.schoolNameTa.ifBlank { school.schoolName } else school.schoolName,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${school.schoolCode} • UDISE ${school.udiseCode}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(
                                    onClick = { editingSchool = school },
                                    modifier = Modifier.testTag("edit_school_perm_${school.schoolCode}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Edit,
                                        contentDescription = language.t("திருத்து", "Edit"),
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    editingSchool?.let { school ->
        EditPermanentSchoolDialog(
            language = language,
            school = school,
            isMainAdmin = isMainAdmin,
            onDismiss = { editingSchool = null },
            onSave = { newPerm, newZone ->
                onUpdateSchoolPermanentNo(school, newPerm, newZone)
                editingSchool = null
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun UserApprovalCard(
    language: AppLanguage,
    user: UserProfile,
    isMainAdmin: Boolean,
    isBusy: Boolean,
    onApproveOrReject: (UserProfile, ApprovalStatus, UserRole?) -> Unit
) {
    val badgeBg = when (user.approvalStatus) {
        "APPROVED" -> SuccessJadeContainer
        "REJECTED" -> PendingTerracottaContainer
        else -> WarningAmberContainer
    }
    val badgeFg = when (user.approvalStatus) {
        "APPROVED" -> SuccessJade
        "REJECTED" -> PendingTerracotta
        else -> WarningAmber
    }

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = user.fullName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${user.schoolName} (${user.schoolCode})",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(shape = RoundedCornerShape(8.dp), color = badgeBg) {
                    Text(
                        text = ApprovalStatus.fromRaw(user.approvalStatus).let {
                            if (language == AppLanguage.TAMIL) it.tamil else it.english
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = badgeFg,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.primaryContainer) {
                    Text(
                        text = "${language.t("நிரந்தர எண்", "Perm No")}: ${user.permanentSchoolNo}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                Surface(shape = RoundedCornerShape(8.dp), color = InfoIndigoContainer) {
                    Text(
                        text = "${user.beoZone} • ${language.t("கோரியது", "Req")}: ${user.requestedRole}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = InfoIndigo,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = { onApproveOrReject(user, ApprovalStatus.APPROVED, UserRole.TEACHER) },
                    enabled = !isBusy,
                    colors = ButtonDefaults.buttonColors(containerColor = SuccessJade),
                    modifier = Modifier.testTag("approve_teacher_${user.userId}")
                ) {
                    Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(language.t("ஆசிரியர் ஒப்புதல்", "Approve Teacher"))
                }

                if (isMainAdmin) {
                    FilledTonalButton(
                        onClick = { onApproveOrReject(user, ApprovalStatus.APPROVED, UserRole.BEO_1) },
                        enabled = !isBusy,
                        modifier = Modifier.testTag("approve_beo1_${user.userId}")
                    ) {
                        Text(language.t("BEO-1 ஆக்கு (1–50)", "Make BEO-1"))
                    }
                    FilledTonalButton(
                        onClick = { onApproveOrReject(user, ApprovalStatus.APPROVED, UserRole.BEO_2) },
                        enabled = !isBusy,
                        modifier = Modifier.testTag("approve_beo2_${user.userId}")
                    ) {
                        Text(language.t("BEO-2 ஆக்கு (51–100)", "Make BEO-2"))
                    }
                }

                OutlinedButton(
                    onClick = { onApproveOrReject(user, ApprovalStatus.REJECTED, null) },
                    enabled = !isBusy,
                    modifier = Modifier.testTag("reject_user_${user.userId}")
                ) {
                    Icon(Icons.Filled.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(language.t("நிராகரி", "Reject"))
                }
            }
        }
    }
}

@Composable
private fun TwoBeoControlTab(
    language: AppLanguage,
    isBusy: Boolean,
    zoneConfig: BlockZoneConfig,
    schools: List<School>,
    submissions: List<TaskSubmission>,
    grievances: List<Grievance>,
    onSaveZoneConfig: (String, String, String, String, String, String) -> Unit
) {
    var beo1Name by remember(zoneConfig) { mutableStateOf(zoneConfig.beo1Name) }
    var beo1Email by remember(zoneConfig) { mutableStateOf(zoneConfig.beo1Email) }
    var beo1Label by remember(zoneConfig) { mutableStateOf(zoneConfig.beo1ZoneLabel) }
    var beo2Name by remember(zoneConfig) { mutableStateOf(zoneConfig.beo2Name) }
    var beo2Email by remember(zoneConfig) { mutableStateOf(zoneConfig.beo2Email) }
    var beo2Label by remember(zoneConfig) { mutableStateOf(zoneConfig.beo2ZoneLabel) }

    val zone1Schools = schools.count { it.beoZone == "BEO_1" }
    val zone2Schools = schools.count { it.beoZone == "BEO_2" }
    val zone1Subs = submissions.count { it.beoZone == "BEO_1" }
    val zone2Subs = submissions.count { it.beoZone == "BEO_2" }
    val zone1Grv = grievances.count { it.beoZone == "BEO_1" && it.status != "RESOLVED" }
    val zone2Grv = grievances.count { it.beoZone == "BEO_2" && it.status != "RESOLVED" }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AdminPanelSettings,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = language.t(
                                "முதன்மை நிர்வாகி • 2 BEO ஒப்பீடு",
                                "Main Admin • 2 BEO Live Overview"
                            ),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ZoneSummaryBox(
                            modifier = Modifier.weight(1f),
                            title = "BEO-1 (1–50)",
                            schoolsCount = zone1Schools,
                            submissionsCount = zone1Subs,
                            openGrievances = zone1Grv,
                            accentBg = MaterialTheme.colorScheme.primaryContainer,
                            accentFg = MaterialTheme.colorScheme.primary,
                            language = language
                        )
                        ZoneSummaryBox(
                            modifier = Modifier.weight(1f),
                            title = "BEO-2 (51–100)",
                            schoolsCount = zone2Schools,
                            submissionsCount = zone2Subs,
                            openGrievances = zone2Grv,
                            accentBg = InfoIndigoContainer,
                            accentFg = InfoIndigo,
                            language = language
                        )
                    }
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.SupervisorAccount,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = language.t(
                                "BEO-1 & BEO-2 உள்நுழைவு ஒதுக்கீடு",
                                "Assign BEO-1 & BEO-2 Accounts"
                            ),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Text(
                        text = language.t(
                            "ஒவ்வொரு 50 பள்ளிக்கும் தனித்தனி BEO Gmail முகவரியை உள்ளிட்டுச் சேமிக்கவும். அவர்கள் Google உள்நுழைவு செய்தவுடன் 'ஒப்புதல்கள்' தாவலில் BEO-1 / BEO-2 ஆக அங்கீகரிக்கவும்.",
                            "Enter the Gmail address for each 50-school BEO zone and save. Once they sign in with Google, approve them as BEO-1 or BEO-2 in the Approvals tab."
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Text(
                        text = language.t("BEO-1 (பள்ளிகள் 1–50)", "BEO-1 Officer (Schools 1–50)"),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    OutlinedTextField(
                        value = beo1Name,
                        onValueChange = { beo1Name = it },
                        label = { Text(language.t("BEO-1 பெயர்", "BEO-1 Name")) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = beo1Email,
                        onValueChange = { beo1Email = it },
                        label = { Text(language.t("BEO-1 Gmail முகவரி", "BEO-1 Gmail Address")) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("beo1_email_input")
                    )

                    Spacer(Modifier.height(4.dp))

                    Text(
                        text = language.t("BEO-2 (பள்ளிகள் 51–100)", "BEO-2 Officer (Schools 51–100)"),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = InfoIndigo
                    )
                    OutlinedTextField(
                        value = beo2Name,
                        onValueChange = { beo2Name = it },
                        label = { Text(language.t("BEO-2 பெயர்", "BEO-2 Name")) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = beo2Email,
                        onValueChange = { beo2Email = it },
                        label = { Text(language.t("BEO-2 Gmail முகவரி", "BEO-2 Gmail Address")) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("beo2_email_input")
                    )

                    Button(
                        onClick = {
                            onSaveZoneConfig(beo1Name, beo1Email, beo1Label, beo2Name, beo2Email, beo2Label)
                        },
                        enabled = !isBusy,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("save_two_beo_config_button")
                    ) {
                        Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(language.t("2 BEO ஒதுக்கீட்டை சேமி", "Save 2-BEO Assignments"))
                    }
                }
            }
        }
    }
}

@Composable
private fun ZoneSummaryBox(
    modifier: Modifier,
    title: String,
    schoolsCount: Int,
    submissionsCount: Int,
    openGrievances: Int,
    accentBg: androidx.compose.ui.graphics.Color,
    accentFg: androidx.compose.ui.graphics.Color,
    language: AppLanguage
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = accentBg
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(title, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = accentFg)
            Text(
                text = "${language.t("பள்ளிகள்", "Schools")}: $schoolsCount",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "${language.t("அறிக்கைகள்", "Reports")}: $submissionsCount",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "${language.t("குறைகள்", "Open Issues")}: $openGrievances",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun EditPermanentSchoolDialog(
    language: AppLanguage,
    school: School,
    isMainAdmin: Boolean,
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit
) {
    var permNo by remember(school) { mutableStateOf(school.permanentSchoolNo) }
    var zone by remember(school) { mutableStateOf(school.beoZone.ifBlank { "BEO_1" }) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = language.t("நிரந்தர பள்ளி எண் திருத்தம்", "Edit Permanent School No"),
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "${school.schoolCode} • ${school.schoolName}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = permNo,
                    onValueChange = { permNo = it.uppercase() },
                    label = { Text(language.t("நிரந்தர பள்ளி எண்", "Permanent School Number")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (isMainAdmin) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = zone == "BEO_1",
                            onClick = { zone = "BEO_1" },
                            label = { Text("BEO-1 (1–50)") }
                        )
                        FilterChip(
                            selected = zone == "BEO_2",
                            onClick = { zone = "BEO_2" },
                            label = { Text("BEO-2 (51–100)") }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(permNo.trim().uppercase(), zone) },
                enabled = permNo.trim().length >= 2
            ) {
                Text(language.t("சேமி", "Save"))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(language.t("ரத்து", "Cancel"))
            }
        }
    )
}
