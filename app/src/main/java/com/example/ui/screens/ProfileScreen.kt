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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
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
import com.example.data.ApprovalStatus
import com.example.data.School
import com.example.data.UserPrivateInfo
import com.example.data.UserProfile
import com.example.data.UserRole
import com.example.data.t
import com.example.ui.components.GoogleSignInButton
import com.example.ui.components.StatusPill
import com.example.ui.theme.InfoIndigo
import com.example.ui.theme.InfoIndigoContainer
import com.example.ui.theme.SuccessJade
import com.example.ui.theme.SuccessJadeContainer
import com.google.firebase.Firebase
import com.google.firebase.auth.auth

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileScreen(
    language: AppLanguage,
    actualRole: UserRole,
    effectiveRole: UserRole,
    isBusy: Boolean,
    profile: UserProfile?,
    privateInfo: UserPrivateInfo?,
    schools: List<School>,
    onSelectPreviewRole: (UserRole?) -> Unit,
    onSaveProfile: (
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
    var fullName by remember { mutableStateOf(profile?.fullName ?: authUser?.displayName ?: "") }
    var permanentSchoolNo by remember {
        mutableStateOf(
            profile?.permanentSchoolNo ?: if (actualRole == UserRole.MAIN_ADMIN) "MAIN-ADMIN" else "TN-B1-001"
        )
    }
    var schoolCode by remember { mutableStateOf(profile?.schoolCode ?: if (actualRole == UserRole.MAIN_ADMIN) "MAIN00" else "SCH001") }
    var schoolName by remember { mutableStateOf(profile?.schoolName ?: if (actualRole == UserRole.MAIN_ADMIN) "Main Admin Office" else "") }
    var udiseCode by remember { mutableStateOf(profile?.udiseCode ?: "") }
    var clusterName by remember { mutableStateOf(profile?.clusterName ?: "North Cluster") }
    var beoZone by remember { mutableStateOf(profile?.beoZone ?: actualRole.assignedZone.name) }
    var designation by remember {
        mutableStateOf(
            profile?.designation ?: if (actualRole.isAdmin) actualRole.english else "Headmaster / Teacher"
        )
    }
    var phone by remember { mutableStateOf(privateInfo?.phone ?: "") }
    var emisId by remember { mutableStateOf(privateInfo?.emisId ?: "") }
    var schoolSearch by remember { mutableStateOf("") }

    LaunchedEffect(profile, privateInfo) {
        profile?.let {
            if (it.fullName.isNotBlank()) fullName = it.fullName
            if (it.permanentSchoolNo.isNotBlank()) permanentSchoolNo = it.permanentSchoolNo
            if (it.schoolCode.isNotBlank()) schoolCode = it.schoolCode
            if (it.schoolName.isNotBlank()) schoolName = it.schoolName
            if (it.udiseCode.isNotBlank()) udiseCode = it.udiseCode
            if (it.clusterName.isNotBlank()) clusterName = it.clusterName
            if (it.beoZone.isNotBlank()) beoZone = it.beoZone
            if (it.designation.isNotBlank()) designation = it.designation
        }
        privateInfo?.let {
            if (it.phone.isNotBlank()) phone = it.phone
            if (it.emisId.isNotBlank()) emisId = it.emisId
        }
    }

    val matchingSchools = remember(schools, schoolSearch) {
        val q = schoolSearch.trim()
        if (q.isEmpty()) schools.take(8)
        else schools.filter {
            it.permanentSchoolNo.contains(q, ignoreCase = true) ||
                it.schoolCode.contains(q, ignoreCase = true) ||
                it.schoolName.contains(q, ignoreCase = true) ||
                it.schoolNameTa.contains(q, ignoreCase = true) ||
                it.udiseCode.contains(q, ignoreCase = true)
        }.take(8)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header Identity Card
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (actualRole.isAdmin) Icons.Filled.AdminPanelSettings else Icons.Filled.Person,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = fullName.ifBlank { authUser?.displayName ?: "Kalvi User" },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = authUser?.email ?: "",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            StatusPill(
                                text = if (language == AppLanguage.TAMIL) actualRole.tamil else actualRole.english,
                                containerColor = if (actualRole.isAdmin) SuccessJadeContainer else InfoIndigoContainer,
                                contentColor = if (actualRole.isAdmin) SuccessJade else InfoIndigo
                            )
                            val approvalEnum = ApprovalStatus.fromRaw(profile?.approvalStatus ?: if (actualRole.isAdmin) "APPROVED" else "PENDING")
                            StatusPill(
                                text = if (language == AppLanguage.TAMIL) approvalEnum.tamil else approvalEnum.english,
                                containerColor = SuccessJadeContainer,
                                contentColor = SuccessJade
                            )
                        }
                    }
                }
            }
        }

        // Main Admin 4-Way Preview Mode Switcher
        if (actualRole == UserRole.MAIN_ADMIN) {
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = language.t(
                                "முதன்மை நிர்வாகி • பார்வை மாற்றம் (Role Preview)",
                                "Main Admin • Role Preview Switcher"
                            ),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = language.t(
                                "ஒரே கைபேசியில் Main Admin (100), BEO-1 (1–50), BEO-2 (51–100), மற்றும் ஆசிரியர் பார்வைகளைச் சோதிக்கலாம்.",
                                "Switch views instantly to inspect Main Admin (100), BEO-1 (1–50), BEO-2 (51–100), and Teacher screens."
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(
                                UserRole.MAIN_ADMIN to language.t("Main Admin", "Main Admin"),
                                UserRole.BEO_1 to "BEO-1 (1–50)",
                                UserRole.BEO_2 to "BEO-2 (51–100)",
                                UserRole.TEACHER to language.t("ஆசிரியர்", "Teacher")
                            ).forEach { (roleOption, label) ->
                                FilterChip(
                                    selected = effectiveRole == roleOption,
                                    onClick = { onSelectPreviewRole(roleOption) },
                                    label = { Text(label) },
                                    modifier = Modifier.testTag("preview_role_${roleOption.name.lowercase()}")
                                )
                            }
                        }
                    }
                }
            }
        }

        // Searchable 100-School Picker
        if (schools.isNotEmpty()) {
            item {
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
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Filled.School, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text(
                                text = language.t("பள்ளி & நிரந்தர எண் தேர்ந்தெடு", "Select School & Permanent Number"),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        OutlinedTextField(
                            value = schoolSearch,
                            onValueChange = { schoolSearch = it },
                            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                            placeholder = { Text(language.t("TN-B1-001 / SCH001 / பள்ளி பெயர்...", "Search TN-B1-001 / SCH001...")) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(matchingSchools, key = { it.schoolCode }) { sc ->
                                FilterChip(
                                    selected = schoolCode == sc.schoolCode,
                                    onClick = {
                                        permanentSchoolNo = sc.permanentSchoolNo.ifBlank { sc.schoolCode }
                                        schoolCode = sc.schoolCode
                                        schoolName = sc.schoolName
                                        udiseCode = sc.udiseCode
                                        clusterName = sc.clusterName
                                        beoZone = sc.beoZone.ifBlank { "BEO_1" }
                                    },
                                    label = { Text("${sc.permanentSchoolNo.ifBlank { sc.schoolCode }} (${sc.beoZone})") }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Teacher / Officer Profile & Isolated PII Form
        item {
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
                    Text(
                        text = language.t("ஆசிரியர் / அலுவலர் சுயவிவரம்", "Teacher / Officer Profile Details"),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    OutlinedTextField(
                        value = fullName,
                        onValueChange = { fullName = it },
                        label = { Text(language.t("முழுப் பெயர் *", "Full Name *")) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("profile_name_input")
                    )
                    OutlinedTextField(
                        value = permanentSchoolNo,
                        onValueChange = { permanentSchoolNo = it.uppercase() },
                        label = { Text(language.t("நிரந்தர பள்ளி எண் *", "Permanent School Number *")) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("profile_permanent_no_input")
                    )
                    OutlinedTextField(
                        value = designation,
                        onValueChange = { designation = it },
                        label = { Text(language.t("பதவி (HM / BEO / BT / SG)", "Designation")) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = schoolCode,
                            onValueChange = { schoolCode = it },
                            label = { Text(language.t("பள்ளி குறியீடு", "School Code")) },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = udiseCode,
                            onValueChange = { udiseCode = it },
                            label = { Text("UDISE Code") },
                            singleLine = true,
                            modifier = Modifier.weight(1.3f)
                        )
                    }
                    OutlinedTextField(
                        value = schoolName,
                        onValueChange = { schoolName = it },
                        label = { Text(language.t("பள்ளி பெயர்", "School Name")) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = clusterName,
                        onValueChange = { clusterName = it },
                        label = { Text(language.t("குறுவளம் (Cluster)", "Cluster Name")) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it },
                        label = { Text(language.t("தொலைபேசி எண் (தனிப்பட்ட தகவல்)", "Mobile Number (Private)")) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = emisId,
                        onValueChange = { emisId = it },
                        label = { Text(language.t("EMIS ஆசிரியர் எண் (தனிப்பட்ட தகவல்)", "EMIS Teacher ID (Private)")) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(Modifier.height(4.dp))
                    Button(
                        onClick = {
                            onSaveProfile(
                                fullName,
                                permanentSchoolNo,
                                schoolCode,
                                schoolName,
                                udiseCode,
                                clusterName,
                                designation,
                                phone,
                                emisId,
                                profile?.requestedRole?.ifBlank { "TEACHER" } ?: "TEACHER",
                                beoZone
                            )
                        },
                        enabled = !isBusy && fullName.trim().isNotEmpty(),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("save_profile_button")
                    ) {
                        Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(language.t("சுயவிவரத்தை மேகக்கணியில் சேமி", "Save Profile to Cloud"))
                    }
                }
            }
        }

        // Switch Google Account / Sign Out
        item {
            GoogleSignInButton(
                text = language.t(
                    "வேறு Google கணக்கில் உள்நுழை (Switch Google)",
                    "Switch Google Account (Login with Google)"
                ),
                loadingText = language.t("மாற்றுகிறது...", "Switching..."),
                isLoading = false,
                enabled = !isBusy,
                onClick = onSignOut,
                modifier = Modifier.testTag("switch_google_account_button")
            )
        }

        item {
            OutlinedButton(
                onClick = onSignOut,
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("sign_out_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(language.t("வெளியேறு (Sign Out)", "Sign Out"))
            }
        }
    }
}
