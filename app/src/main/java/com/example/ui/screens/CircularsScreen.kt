package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DoneAll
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
import com.example.data.Circular
import com.example.data.CircularAck
import com.example.data.CircularCategory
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
fun CircularsScreen(
    language: AppLanguage,
    isBeoMode: Boolean,
    currentUserId: String,
    totalSchools: Int,
    circulars: List<Circular>,
    acks: List<CircularAck>,
    onPublishCircular: (refNo: String, title: String, body: String, category: CircularCategory, priority: PriorityLevel) -> Unit,
    onAcknowledge: (circularId: String) -> Unit
) {
    var selectedCategory by remember { mutableStateOf<CircularCategory?>(null) }
    var showCreateDialog by remember { mutableStateOf(false) }

    val filtered = remember(circulars, selectedCategory) {
        if (selectedCategory == null) circulars
        else circulars.filter { it.category == selectedCategory?.name }
    }

    val acksByCircular = remember(acks) { acks.groupBy { it.circularId } }

    Scaffold(
        floatingActionButton = {
            if (isBeoMode) {
                ExtendedFloatingActionButton(
                    onClick = { showCreateDialog = true },
                    icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                    text = { Text(language.t("புதிய சுற்றறிக்கை", "New Circular")) },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.testTag("publish_circular_fab")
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
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = selectedCategory == null,
                            onClick = { selectedCategory = null },
                            label = { Text(language.t("அனைத்தும் (${circulars.size})", "All (${circulars.size})")) }
                        )
                    }
                    items(CircularCategory.entries) { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = if (selectedCategory == cat) null else cat },
                            label = { Text(language.t(cat.tamil, cat.english)) }
                        )
                    }
                }
            }

            if (filtered.isEmpty()) {
                item {
                    EmptyStatePanel(
                        icon = Icons.Filled.Campaign,
                        title = language.t("சுற்றறிக்கைகள் எதுவும் இல்லை", "No circulars published yet"),
                        subtitle = language.t(
                            "வட்டாரக் கல்வி அலுவலர் வெளியிடும் சுற்றறிக்கைகள் உடனடியாக 100 பள்ளிகளுக்கும் இங்கே தோன்றும்.",
                            "Circulars published by the BEO instantly reach all 100 schools here."
                        )
                    )
                }
            } else {
                items(filtered, key = { it.id }) { circular ->
                    val cat = CircularCategory.fromRaw(circular.category)
                    val prio = PriorityLevel.fromRaw(circular.priority)
                    val circularAcks = acksByCircular[circular.id].orEmpty()
                    val userHasAcked = circularAcks.any { it.userId == currentUserId }
                    val (prioBg, prioFg) = when (prio) {
                        PriorityLevel.URGENT -> PendingTerracottaContainer to PendingTerracotta
                        PriorityLevel.HIGH -> WarningAmberContainer to WarningAmber
                        PriorityLevel.NORMAL -> InfoIndigoContainer to InfoIndigo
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
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    StatusPill(
                                        text = language.t(prio.tamil, prio.english),
                                        containerColor = prioBg,
                                        contentColor = prioFg
                                    )
                                    StatusPill(
                                        text = language.t(cat.tamil, cat.english),
                                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = circular.referenceNo,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }

                            Text(
                                text = circular.title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )

                            Text(
                                text = circular.body,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "${circular.authorName} • ${formatTimestamp(circular.createdAt)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (isBeoMode) {
                                        val ackCount = circularAcks.map { it.schoolCode }.distinct().size
                                        Text(
                                            text = language.t(
                                                "படித்த பள்ளிகள்: $ackCount / $totalSchools",
                                                "Acknowledged: $ackCount / $totalSchools schools"
                                            ),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = SuccessJade,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }

                                if (userHasAcked) {
                                    StatusPill(
                                        text = language.t("படிக்கப்பட்டது ✓", "Read ✓"),
                                        containerColor = SuccessJadeContainer,
                                        contentColor = SuccessJade
                                    )
                                } else {
                                    Button(
                                        onClick = { onAcknowledge(circular.id) },
                                        shape = RoundedCornerShape(12.dp),
                                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                        modifier = Modifier.testTag("ack_circular_${circular.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.DoneAll,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = language.t("படித்தேன்", "Acknowledge"),
                                            style = MaterialTheme.typography.labelMedium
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

    if (showCreateDialog) {
        PublishCircularDialog(
            language = language,
            onDismiss = { showCreateDialog = false },
            onPublish = { ref, title, body, cat, prio ->
                onPublishCircular(ref, title, body, cat, prio)
                showCreateDialog = false
            }
        )
    }
}

@Composable
private fun PublishCircularDialog(
    language: AppLanguage,
    onDismiss: () -> Unit,
    onPublish: (String, String, String, CircularCategory, PriorityLevel) -> Unit
) {
    var refNo by remember { mutableStateOf("Na.Ka.${(100..999).random()}/2026") }
    var title by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(CircularCategory.GENERAL) }
    var priority by remember { mutableStateOf(PriorityLevel.HIGH) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = language.t("100 பள்ளிகளுக்கும் சுற்றறிக்கை அனுப்பு", "Broadcast Circular to All 100 Schools"),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = refNo,
                    onValueChange = { refNo = it },
                    label = { Text(language.t("ந.க. எண் / குறிப்பு எண்", "Reference Number")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(language.t("தலைப்பு *", "Title *")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("circular_title_input")
                )
                OutlinedTextField(
                    value = body,
                    onValueChange = { body = it },
                    label = { Text(language.t("சுற்றறிக்கை விவரம் *", "Circular Details *")) },
                    minLines = 3,
                    maxLines = 5,
                    modifier = Modifier.fillMaxWidth().testTag("circular_body_input")
                )
                Text(
                    text = language.t("வகை", "Category"),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(CircularCategory.entries) { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(language.t(cat.tamil, cat.english)) }
                        )
                    }
                }
                Text(
                    text = language.t("முன்னுரிமை", "Priority"),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    PriorityLevel.entries.forEach { p ->
                        FilterChip(
                            selected = priority == p,
                            onClick = { priority = p },
                            label = { Text(language.t(p.tamil, p.english)) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onPublish(refNo, title, body, category, priority) },
                enabled = title.trim().length >= 2 && body.trim().length >= 2,
                modifier = Modifier.testTag("confirm_publish_circular_button")
            ) {
                Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(language.t("அனைவருக்கும் அனுப்பு", "Broadcast Now"))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(language.t("ரத்து செய்", "Cancel"))
            }
        }
    )
}
