package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.AppLanguage
import com.example.data.BlockZoneConfig
import com.example.data.School
import com.example.data.UserPrivateInfo
import com.example.data.UserProfile
import com.example.data.t
import com.example.ui.components.GoogleSignInButton
import com.example.ui.theme.PendingTerracotta
import com.example.ui.theme.PendingTerracottaContainer
import com.example.ui.theme.SuccessJade
import com.example.ui.theme.SuccessJadeContainer
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.WarningAmberContainer
import com.google.firebase.Firebase
import com.google.firebase.auth.auth

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ApprovalGateScreen(
    language: AppLanguage,
    isBusy: Boolean,
    profile: UserProfile?,
    privateInfo: UserPrivateInfo?,
    schools: List<School>,
    zoneConfig: BlockZoneConfig,
    onToggleLanguage: () -> Unit,
    onSubmitRegistration: (
        fullName: String,
        permanentSchoolNo: String,
        schoolCode: String,
        schoolName: String,
        udiseCode: String,
        clusterName: String,
        designation: String,
        phone: String,
        emisId: String,
        requestedRole: String,
        beoZone: String
    ) -> Unit,
    onSignOut: () -> Unit
) {
    val authUser = Firebase.auth.currentUser
    var showEditForm by remember(profile?.id) { mutableStateOf(profile == null || profile.approvalStatus == "REJECTED") }

    var permanentNo by remember(profile) { mutableStateOf(profile?.permanentSchoolNo.orEmpty()) }
    var fullName by remember(profile) { mutableStateOf(profile?.fullName?.ifBlank { authUser?.displayName.orEmpty() } ?: authUser?.displayName.orEmpty()) }
    var schoolName by remember(profile) { mutableStateOf(profile?.schoolName.orEmpty()) }
    var schoolCode by remember(profile) { mutableStateOf(profile?.schoolCode.orEmpty()) }
    var udiseCode by remember(profile) { mutableStateOf(profile?.udiseCode.orEmpty()) }
    var clusterName by remember(profile) { mutableStateOf(profile?.clusterName.orEmpty()) }
    var designation by remember(profile) { mutableStateOf(profile?.designation?.ifBlank { "Headmaster / Teacher" } ?: "Headmaster / Teacher") }
    var phone by remember(privateInfo) { mutableStateOf(privateInfo?.phone.orEmpty()) }
    var emisId by remember(privateInfo) { mutableStateOf(privateInfo?.emisId.orEmpty()) }
    var requestedRole by remember(profile) { mutableStateOf(profile?.requestedRole?.ifBlank { "TEACHER" } ?: "TEACHER") }
    var selectedZone by remember(profile) { mutableStateOf(profile?.beoZone?.takeIf { it in listOf("BEO_1", "BEO_2") } ?: "BEO_1") }

    // Auto-match entered Permanent School Number / School Code / UDISE against the 100 schools list
    val matchedSchool = remember(permanentNo, schools) {
        val needle = permanentNo.trim().uppercase()
        if (needle.length < 2) null else schools.firstOrNull {
            it.permanentSchoolNo.equals(needle, ignoreCase = true) ||
                it.schoolCode.equals(needle, ignoreCase = true) ||
                it.udiseCode.equals(needle, ignoreCase = true)
        }
    }

    LaunchedEffect(matchedSchool) {
        if (matchedSchool != null) {
            schoolCode = matchedSchool.schoolCode
            schoolName = matchedSchool.schoolName
            udiseCode = matchedSchool.udiseCode
            clusterName = matchedSchool.clusterName
            selectedZone = matchedSchool.beoZone.ifBlank { "BEO_1" }
        }
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 580.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Header bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.primary),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.School,
                                contentDescription = "Kalvi Connect",
                                tint = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                        Column {
                            Text(
                                text = language.t("கல்வி இணைப்பு", "Kalvi Connect"),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = authUser?.email.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TextButton(
                            onClick = onToggleLanguage,
                            modifier = Modifier.testTag("gate_language_toggle")
                        ) {
                            Icon(Icons.Outlined.Language, contentDescription = "Language", modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (language == AppLanguage.TAMIL) "EN" else "தமிழ்")
                        }
                    }
                }

                // Waiting / Rejected Status Card (when profile already submitted)
                if (profile != null && !showEditForm) {
                    val isRejected = profile.approvalStatus == "REJECTED"
                    Card(
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(
                            1.5.dp,
                            if (isRejected) PendingTerracotta.copy(alpha = 0.45f) else WarningAmber.copy(alpha = 0.45f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(CircleShape)
                                    .background(if (isRejected) PendingTerracottaContainer else WarningAmberContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (isRejected) Icons.Filled.WarningAmber else Icons.Filled.HourglassTop,
                                    contentDescription = null,
                                    tint = if (isRejected) PendingTerracotta else WarningAmber,
                                    modifier = Modifier.size(34.dp)
                                )
                            }

                            Text(
                                text = if (isRejected) {
                                    language.t("ஒப்புதல் நிராகரிக்கப்பட்டது", "Registration Rejected")
                                } else {
                                    language.t("BEO / Main Admin ஒப்புதலுக்குக் காத்திருக்கிறது", "Waiting for BEO / Main Admin Approval")
                                },
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )

                            Text(
                                text = if (isRejected) {
                                    language.t(
                                        "உங்கள் நிரந்தர பள்ளி எண்ணைச் சரிபார்த்து மீண்டும் விவரங்களைத் திருத்தவும்.",
                                        "Please verify your Permanent School Number and update your details for review."
                                    )
                                } else {
                                    language.t(
                                        "உங்கள் நிரந்தர பள்ளி எண் (${profile.permanentSchoolNo}) பதிவு செய்யப்பட்டுவிட்டது. BEO அல்லது Main Admin ஒப்புதல் அளித்தவுடன் உடனடியாக உள்ளே இணையலாம்.",
                                        "Your Permanent School Number (${profile.permanentSchoolNo}) has been registered. As soon as your BEO or Main Admin approves, this screen will unlock automatically."
                                    )
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    InfoLine(
                                        label = language.t("நிரந்தர பள்ளி எண்", "Permanent School No"),
                                        value = profile.permanentSchoolNo
                                    )
                                    InfoLine(
                                        label = language.t("பள்ளி", "School"),
                                        value = "${profile.schoolName} (${profile.schoolCode})"
                                    )
                                    InfoLine(
                                        label = language.t("BEO மண்டலம்", "Assigned BEO Zone"),
                                        value = if (profile.beoZone == "BEO_2") {
                                            zoneConfig.beo2ZoneLabel
                                        } else {
                                            zoneConfig.beo1ZoneLabel
                                        }
                                    )
                                    InfoLine(
                                        label = language.t("கோரிய பதவி", "Requested Role"),
                                        value = profile.requestedRole
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { showEditForm = true },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("gate_edit_details_button")
                                ) {
                                    Text(language.t("விவரங்களைத் திருத்து", "Edit Details"))
                                }
                                OutlinedButton(
                                    onClick = onSignOut,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("gate_sign_out_button")
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(language.t("வெளியேறு", "Sign Out"))
                                }
                            }
                        }
                    }
                } else {
                    // Registration Form with Permanent School Number
                    Card(
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primaryContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Badge,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Column {
                                    Text(
                                        text = language.t("நிரந்தர பள்ளி எண் பதிவு", "Permanent School Number Login"),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = language.t(
                                            "BEO / Main Admin ஒப்புதலுக்குப் பின் இணையலாம்",
                                            "Requires BEO or Main Admin approval to join"
                                        ),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            // Requested Role Chips (Teacher, BEO-1, BEO-2)
                            Text(
                                text = language.t("உங்கள் பதவியைத் தேர்ந்தெடுக்கவும்", "Select Your Role"),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf(
                                    "TEACHER" to language.t("ஆசிரியர்", "Teacher"),
                                    "BEO_1" to language.t("BEO-1 (1–50)", "BEO-1 (1–50)"),
                                    "BEO_2" to language.t("BEO-2 (51–100)", "BEO-2 (51–100)")
                                ).forEach { (roleKey, label) ->
                                    FilterChip(
                                        selected = requestedRole == roleKey,
                                        onClick = {
                                            requestedRole = roleKey
                                            if (roleKey == "BEO_1") {
                                                selectedZone = "BEO_1"
                                                if (permanentNo.isBlank()) permanentNo = "BEO-1-OFFICE"
                                                if (schoolCode.isBlank()) schoolCode = "BEO1"
                                                if (schoolName.isBlank()) schoolName = "BEO-1 Office (Schools 1–50)"
                                                designation = "Block Educational Officer - 1"
                                            } else if (roleKey == "BEO_2") {
                                                selectedZone = "BEO_2"
                                                if (permanentNo.isBlank()) permanentNo = "BEO-2-OFFICE"
                                                if (schoolCode.isBlank()) schoolCode = "BEO2"
                                                if (schoolName.isBlank()) schoolName = "BEO-2 Office (Schools 51–100)"
                                                designation = "Block Educational Officer - 2"
                                            }
                                        },
                                        label = { Text(label) },
                                        modifier = Modifier.testTag("gate_role_${roleKey.lowercase()}")
                                    )
                                }
                            }

                            OutlinedTextField(
                                value = permanentNo,
                                onValueChange = { permanentNo = it.uppercase() },
                                label = {
                                    Text(
                                        language.t(
                                            "நிரந்தர பள்ளி எண் * (எ.கா: TN-B1-001 அல்லது SCH001)",
                                            "Permanent School No * (e.g. TN-B1-001 or SCH001)"
                                        )
                                    )
                                },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("gate_permanent_school_no_input")
                            )

                            if (matchedSchool != null) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = SuccessJadeContainer,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.CheckCircle,
                                            contentDescription = null,
                                            tint = SuccessJade
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = matchedSchool.schoolNameTa.ifBlank { matchedSchool.schoolName },
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold,
                                                color = SuccessJade
                                            )
                                            Text(
                                                text = "${matchedSchool.schoolCode} • ${matchedSchool.beoZone} • UDISE ${matchedSchool.udiseCode}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }

                            // BEO Zone Selector (1-50 vs 51-100)
                            if (requestedRole == "TEACHER") {
                                Text(
                                    text = language.t("பள்ளி BEO மண்டலம்", "School BEO Zone"),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    FilterChip(
                                        selected = selectedZone == "BEO_1",
                                        onClick = { selectedZone = "BEO_1" },
                                        label = { Text(language.t("BEO-1 (1–50)", "BEO-1 (1–50)")) },
                                        modifier = Modifier.testTag("gate_zone_beo1")
                                    )
                                    FilterChip(
                                        selected = selectedZone == "BEO_2",
                                        onClick = { selectedZone = "BEO_2" },
                                        label = { Text(language.t("BEO-2 (51–100)", "BEO-2 (51–100)")) },
                                        modifier = Modifier.testTag("gate_zone_beo2")
                                    )
                                }
                            }

                            OutlinedTextField(
                                value = fullName,
                                onValueChange = { fullName = it },
                                label = { Text(language.t("ஆசிரியர் / அலுவலர் பெயர் *", "Full Name *")) },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("gate_full_name_input")
                            )

                            OutlinedTextField(
                                value = schoolName,
                                onValueChange = { schoolName = it },
                                label = { Text(language.t("பள்ளியின் பெயர் *", "School Name *")) },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("gate_school_name_input")
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedTextField(
                                    value = phone,
                                    onValueChange = { phone = it },
                                    label = { Text(language.t("கைபேசி எண்", "Phone")) },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = emisId,
                                    onValueChange = { emisId = it },
                                    label = { Text(language.t("EMIS எண்", "EMIS ID")) },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            Button(
                                onClick = {
                                    val resolvedCode = schoolCode.ifBlank {
                                        permanentNo.trim().uppercase().replace(Regex("[^A-Z0-9_-]"), "").take(20).ifBlank { "SCH001" }
                                    }
                                    onSubmitRegistration(
                                        fullName.trim(),
                                        permanentNo.trim().uppercase(),
                                        resolvedCode,
                                        schoolName.trim().ifBlank { "School $resolvedCode" },
                                        udiseCode.trim(),
                                        clusterName.trim().ifBlank { "Block Cluster" },
                                        designation.trim().ifBlank { "Headmaster / Teacher" },
                                        phone.trim(),
                                        emisId.trim(),
                                        requestedRole,
                                        selectedZone
                                    )
                                    showEditForm = false
                                },
                                enabled = !isBusy && permanentNo.trim().length >= 2 && fullName.trim().length >= 2,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .testTag("gate_submit_approval_button")
                            ) {
                                if (isBusy) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(20.dp),
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        strokeWidth = 2.dp
                                    )
                                    Spacer(Modifier.width(10.dp))
                                } else {
                                    Icon(Icons.Filled.VerifiedUser, contentDescription = null, modifier = Modifier.size(20.dp))
                                    Spacer(Modifier.width(8.dp))
                                }
                                Text(
                                    text = language.t(
                                        "ஒப்புதலுக்கு சமர்ப்பிக்கவும்",
                                        "Submit for BEO / Admin Approval"
                                    ),
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }

                            GoogleSignInButton(
                                text = language.t(
                                    "வேறு Google கணக்கில் உள்நுழை (Switch Google)",
                                    "Switch Google Account (Login with Google)"
                                ),
                                loadingText = language.t("மாற்றுகிறது...", "Switching..."),
                                isLoading = false,
                                enabled = !isBusy,
                                onClick = onSignOut,
                                modifier = Modifier.testTag("gate_form_sign_out_button")
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InfoLine(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
