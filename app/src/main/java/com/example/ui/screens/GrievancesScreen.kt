package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.SupportAgent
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
import androidx.compose.material3.Surface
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
import com.example.data.Grievance
import com.example.data.GrievanceCategory
import com.example.data.GrievanceStatus
import com.example.data.PriorityLevel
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

@Composable
fun GrievancesScreen(
    language: AppLanguage,
    isBeoMode: Boolean,
    grievances: List<Grievance>,
    onSubmitGrievance: (GrievanceCategory, String, String, PriorityLevel) -> Unit,
    onRespondGrievance: (String, GrievanceStatus, String) -> Unit
) {
    var statusFilter by remember { mutableStateOf<GrievanceStatus?>(null) }
    var showSubmitDialog by remember { mutableStateOf(false) }
    var respondTarget by remember { mutableStateOf<Grievance?>(null) }

    val filtered = remember(grievances, statusFilter) {
        if (statusFilter == null) grievances
        else grievances.filter { it.status == statusFilter?.name }
    }

    Scaffold(
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showSubmitDialog = true },
                icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                text = { Text(language.t("புதிய குறைதீர்ப்பு மனு", "Submit Grievance")) },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("submit_grievance_fab")
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = statusFilter == null,
                            onClick = { statusFilter = null },
                            label = { Text(language.t("அனைத்தும் (${grievances.size})", "All (${grievances.size})")) }
                        )
                    }
                    items(GrievanceStatus.entries) { st ->
                        FilterChip(
                            selected = statusFilter == st,
                            onClick = { statusFilter = if (statusFilter == st) null else st },
                            label = { Text(language.t(st.tamil, st.english)) }
                        )
                    }
                }
            }

            if (filtered.isEmpty()) {
                item {
                    EmptyStatePanel(
                        icon = Icons.Filled.SupportAgent,
                        title = language.t("குறைதீர்ப்பு மனுக்கள் இல்லை", "No grievances logged"),
                        subtitle = language.t(
                            "ஆசிரியர்கள் அனுப்பும் குறைகள் மற்றும் செய்திகள் உடனடி அறிவிப்புடன் BEO-க்குச் சென்றடையும்.",
                            "Teacher grievances and direct messages immediately notify the BEO and can be tracked here."
                        )
                    )
                }
            } else {
                items(filtered, key = { it.id }) { item ->
                    val statusEnum = GrievanceStatus.fromRaw(item.status)
                    val catEnum = GrievanceCategory.fromRaw(item.category)
                    val prioEnum = PriorityLevel.fromRaw(item.priority)
                    val (stBg, stFg) = when (statusEnum) {
                        GrievanceStatus.OPEN -> PendingTerracottaContainer to PendingTerracotta
                        GrievanceStatus.IN_PROGRESS -> WarningAmberContainer to WarningAmber
                        GrievanceStatus.RESOLVED -> SuccessJadeContainer to SuccessJade
                    }

                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    StatusPill(
                                        text = language.t(statusEnum.tamil, statusEnum.english),
                                        containerColor = stBg,
                                        contentColor = stFg
                                    )
                                    StatusPill(
                                        text = language.t(catEnum.tamil, catEnum.english),
                                        containerColor = InfoIndigoContainer,
                                        contentColor = InfoIndigo
                                    )
                                }
                                Text(
                                    text = language.t(prioEnum.tamil, prioEnum.english),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (prioEnum == PriorityLevel.URGENT) PendingTerracotta else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Text(
                                text = item.subject,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${item.schoolCode} • ${item.schoolName} (${item.teacherName})",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = item.description,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            if (!item.beoResponse.isNullOrBlank()) {
                                Surface(
                                    color = SuccessJadeContainer,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(10.dp)) {
                                        Text(
                                            text = language.t("BEO பதில் / நடவடிக்கை:", "BEO Official Response:"),
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = SuccessJade
                                        )
                                        Text(
                                            text = item.beoResponse,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = formatTimestamp(item.createdAt),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (isBeoMode) {
                                    TextButton(
                                        onClick = { respondTarget = item },
                                        modifier = Modifier.testTag("respond_grievance_${item.id}")
                                    ) {
                                        Text(language.t("பதில் / நிலை மாற்று", "Respond / Update"))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showSubmitDialog) {
        SubmitGrievanceDialog(
            language = language,
            onDismiss = { showSubmitDialog = false },
            onSubmit = { cat, subject, desc, prio ->
                onSubmitGrievance(cat, subject, desc, prio)
                showSubmitDialog = false
            }
        )
    }

    respondTarget?.let { target ->
        RespondGrievanceDialog(
            language = language,
            grievance = target,
            onDismiss = { respondTarget = null },
            onSave = { st, reply ->
                onRespondGrievance(target.id, st, reply)
                respondTarget = null
            }
        )
    }
}

@Composable
private fun SubmitGrievanceDialog(
    language: AppLanguage,
    onDismiss: () -> Unit,
    onSubmit: (GrievanceCategory, String, String, PriorityLevel) -> Unit
) {
    var category by remember { mutableStateOf(GrievanceCategory.INFRASTRUCTURE) }
    var priority by remember { mutableStateOf(PriorityLevel.HIGH) }
    var subject by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(language.t("குறைதீர்ப்பு / BEO-க்கு செய்தி", "Submit Teacher Grievance"), fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(GrievanceCategory.entries) { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(language.t(cat.tamil, cat.english)) }
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    PriorityLevel.entries.forEach { p ->
                        FilterChip(
                            selected = priority == p,
                            onClick = { priority = p },
                            label = { Text(language.t(p.tamil, p.english)) }
                        )
                    }
                }
                OutlinedTextField(
                    value = subject,
                    onValueChange = { subject = it },
                    label = { Text(language.t("பொருள் *", "Subject *")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("grievance_subject_input")
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text(language.t("விரிவான விவரம் *", "Detailed Description *")) },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth().testTag("grievance_desc_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSubmit(category, subject, description, priority) },
                enabled = subject.trim().length >= 2 && description.trim().length >= 2,
                modifier = Modifier.testTag("confirm_submit_grievance_button")
            ) {
                Text(language.t("BEO-க்கு அனுப்பு", "Send to BEO"))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(language.t("ரத்து", "Cancel")) }
        }
    )
}

@Composable
private fun RespondGrievanceDialog(
    language: AppLanguage,
    grievance: Grievance,
    onDismiss: () -> Unit,
    onSave: (GrievanceStatus, String) -> Unit
) {
    var status by remember { mutableStateOf(GrievanceStatus.fromRaw(grievance.status)) }
    var response by remember { mutableStateOf(grievance.beoResponse ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(grievance.subject, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(GrievanceStatus.entries) { st ->
                        FilterChip(
                            selected = status == st,
                            onClick = { status = st },
                            label = { Text(language.t(st.tamil, st.english)) }
                        )
                    }
                }
                OutlinedTextField(
                    value = response,
                    onValueChange = { response = it },
                    label = { Text(language.t("BEO பதில் / தீர்வு குறிப்பு", "BEO Response / Action Taken")) },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(onClick = { onSave(status, response) }) {
                Text(language.t("சேமி", "Save Response"))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(language.t("ரத்து", "Cancel")) }
        }
    )
}
