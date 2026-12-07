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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.ReportProblem
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SecondaryTabRow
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AppLanguage
import com.example.data.School
import com.example.data.SubmissionStatus
import com.example.data.TaskAssignment
import com.example.data.TaskCategory
import com.example.data.TaskSubmission
import com.example.data.UserProfile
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TasksAndStatusScreen(
    language: AppLanguage,
    isBeoMode: Boolean,
    initialTab: Int,
    profile: UserProfile,
    schools: List<School>,
    tasks: List<TaskAssignment>,
    submissions: List<TaskSubmission>,
    selectedTaskId: String?,
    onSelectTask: (String) -> Unit,
    onCreateTask: (String, String, TaskCategory, String, String, String, Long) -> Unit,
    onToggleTaskStatus: (TaskAssignment) -> Unit,
    onSubmitReport: (TaskAssignment, School?, String, Long, Long) -> Unit,
    onReviewSubmission: (String, SubmissionStatus, String) -> Unit,
    onSendPendingReminder: (TaskAssignment, Int) -> Unit,
    onExportSubmitted: (TaskAssignment?, List<TaskSubmission>, Boolean) -> Unit,
    onExportPending: (TaskAssignment?, List<School>, Boolean) -> Unit
) {
    var activeTab by remember(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 2)) }
    var showCreateTaskDialog by remember { mutableStateOf(false) }
    var uploadTargetTask by remember { mutableStateOf<TaskAssignment?>(null) }
    var reviewTargetSubmission by remember { mutableStateOf<TaskSubmission?>(null) }
    var selectedCluster by remember { mutableStateOf<String?>(null) }
    var pendingSearchQuery by remember { mutableStateOf("") }

    val activeTask = remember(tasks, selectedTaskId) {
        tasks.firstOrNull { it.id == selectedTaskId } ?: tasks.firstOrNull()
    }

    val taskSubmissions = remember(submissions, activeTask) {
        if (activeTask == null) emptyList()
        else submissions
            .filter { it.taskId == activeTask.id }
            .sortedBy { it.createdAt?.seconds ?: 0L } // Chronological order as requested!
    }

    val submittedSchoolCodes = remember(taskSubmissions) {
        taskSubmissions.map { it.schoolCode }.toSet()
    }

    val pendingSchoolsAll = remember(schools, submittedSchoolCodes) {
        schools.filter { it.schoolCode !in submittedSchoolCodes }
    }

    val filteredPendingSchools = remember(pendingSchoolsAll, selectedCluster, pendingSearchQuery) {
        pendingSchoolsAll.filter { sc ->
            val matchesCluster = selectedCluster == null || sc.clusterName == selectedCluster
            val q = pendingSearchQuery.trim()
            val matchesQuery = q.isEmpty() ||
                sc.schoolName.contains(q, ignoreCase = true) ||
                sc.schoolNameTa.contains(q, ignoreCase = true) ||
                sc.schoolCode.contains(q, ignoreCase = true) ||
                sc.udiseCode.contains(q, ignoreCase = true)
            matchesCluster && matchesQuery
        }
    }

    val clusters = remember(schools) { schools.map { it.clusterName }.distinct().sorted() }

    Scaffold(
        floatingActionButton = {
            if (isBeoMode && activeTab == 0) {
                ExtendedFloatingActionButton(
                    onClick = { showCreateTaskDialog = true },
                    icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                    text = { Text(language.t("புதிய பணி ஒதுக்கீடு", "Assign New Task")) },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.testTag("create_task_fab")
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            SecondaryTabRow(selectedTabIndex = activeTab) {
                Tab(
                    selected = activeTab == 0,
                    onClick = { activeTab = 0 },
                    text = { Text(language.t("பணிகள் (${tasks.size})", "Tasks (${tasks.size})"), maxLines = 1) },
                    modifier = Modifier.testTag("tab_tasks")
                )
                Tab(
                    selected = activeTab == 1,
                    onClick = { activeTab = 1 },
                    text = { Text(language.t("அனுப்பியவை (${taskSubmissions.size})", "Submitted (${taskSubmissions.size})"), maxLines = 1) },
                    modifier = Modifier.testTag("tab_submitted")
                )
                Tab(
                    selected = activeTab == 2,
                    onClick = { activeTab = 2 },
                    text = { Text(language.t("அனுப்பாதவை (${pendingSchoolsAll.size})", "Pending (${pendingSchoolsAll.size})"), maxLines = 1) },
                    modifier = Modifier.testTag("tab_pending")
                )
            }

            // Task selector strip on Submitted & Pending tabs
            if (activeTab != 0 && tasks.isNotEmpty()) {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(tasks, key = { it.id }) { task ->
                        FilterChip(
                            selected = activeTask?.id == task.id,
                            onClick = { onSelectTask(task.id) },
                            label = {
                                Text(
                                    text = task.title,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        )
                    }
                }
            }

            when (activeTab) {
                0 -> TasksListTab(
                    language = language,
                    isBeoMode = isBeoMode,
                    totalSchools = schools.size.coerceAtLeast(100),
                    tasks = tasks,
                    submissions = submissions,
                    profile = profile,
                    onSelectTaskForPending = { task ->
                        onSelectTask(task.id)
                        activeTab = 2
                    },
                    onSelectTaskForSubmitted = { task ->
                        onSelectTask(task.id)
                        activeTab = 1
                    },
                    onUploadClicked = { task -> uploadTargetTask = task },
                    onToggleTaskStatus = onToggleTaskStatus
                )
                1 -> SubmittedReportsTab(
                    language = language,
                    isBeoMode = isBeoMode,
                    activeTask = activeTask,
                    submissions = taskSubmissions,
                    onReviewClicked = { reviewTargetSubmission = it },
                    onExportXls = { onExportSubmitted(activeTask, taskSubmissions, false) },
                    onExportPdf = { onExportSubmitted(activeTask, taskSubmissions, true) }
                )
                else -> PendingSchoolsTab(
                    language = language,
                    isBeoMode = isBeoMode,
                    activeTask = activeTask,
                    totalSchools = schools.size,
                    submittedCount = submittedSchoolCodes.size,
                    pendingSchools = filteredPendingSchools,
                    allPendingCount = pendingSchoolsAll.size,
                    clusters = clusters,
                    selectedCluster = selectedCluster,
                    searchQuery = pendingSearchQuery,
                    onClusterSelected = { selectedCluster = it },
                    onSearchChanged = { pendingSearchQuery = it },
                    onSendReminder = {
                        activeTask?.let { onSendPendingReminder(it, pendingSchoolsAll.size) }
                    },
                    onExportPendingXls = { onExportPending(activeTask, filteredPendingSchools, false) },
                    onExportPendingPdf = { onExportPending(activeTask, filteredPendingSchools, true) }
                )
            }
        }
    }

    if (showCreateTaskDialog) {
        CreateTaskDialog(
            language = language,
            defaultTargetCount = schools.size.coerceAtLeast(100).toLong(),
            onDismiss = { showCreateTaskDialog = false },
            onCreate = { title, desc, cat, due, m1, m2, count ->
                onCreateTask(title, desc, cat, due, m1, m2, count)
                showCreateTaskDialog = false
            }
        )
    }

    uploadTargetTask?.let { task ->
        UploadReportDialog(
            language = language,
            task = task,
            profile = profile,
            schools = schools,
            onDismiss = { uploadTargetTask = null },
            onSubmit = { school, summary, v1, v2 ->
                onSubmitReport(task, school, summary, v1, v2)
                uploadTargetTask = null
            }
        )
    }

    reviewTargetSubmission?.let { sub ->
        ReviewSubmissionDialog(
            language = language,
            submission = sub,
            onDismiss = { reviewTargetSubmission = null },
            onSaveReview = { status, remarks ->
                onReviewSubmission(sub.id, status, remarks)
                reviewTargetSubmission = null
            }
        )
    }
}

@Composable
private fun TasksListTab(
    language: AppLanguage,
    isBeoMode: Boolean,
    totalSchools: Int,
    tasks: List<TaskAssignment>,
    submissions: List<TaskSubmission>,
    profile: UserProfile,
    onSelectTaskForPending: (TaskAssignment) -> Unit,
    onSelectTaskForSubmitted: (TaskAssignment) -> Unit,
    onUploadClicked: (TaskAssignment) -> Unit,
    onToggleTaskStatus: (TaskAssignment) -> Unit
) {
    val subsByTask = remember(submissions) { submissions.groupBy { it.taskId } }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 92.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (tasks.isEmpty()) {
            item {
                EmptyStatePanel(
                    icon = Icons.AutoMirrored.Filled.Assignment,
                    title = language.t("பணிகள் எதுவும் ஒதுக்கப்படவில்லை", "No tasks assigned yet"),
                    subtitle = language.t(
                        "BEO புதிய அறிக்கை பணியை ஒதுக்கியவுடன் அனைத்து 100 பள்ளிகளும் உடனடியாக தரவைப் பதிவேற்றலாம்.",
                        "Once the BEO assigns a reporting task, all 100 schools can upload structured XLS reports concurrently."
                    )
                )
            }
        } else {
            items(tasks, key = { it.id }) { task ->
                val taskSubs = subsByTask[task.id].orEmpty()
                val submittedSchools = taskSubs.map { it.schoolCode }.distinct().size
                val targetCount = task.targetSchoolCount.toInt().coerceAtLeast(1)
                val progress = (submittedSchools.toFloat() / targetCount.toFloat()).coerceIn(0f, 1f)
                val pending = (totalSchools - submittedSchools).coerceAtLeast(0)
                val cat = TaskCategory.fromRaw(task.category)
                val mySubmitted = taskSubs.any { it.schoolCode == profile.schoolCode }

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
                                    text = language.t(cat.tamil, cat.english),
                                    containerColor = InfoIndigoContainer,
                                    contentColor = InfoIndigo
                                )
                                StatusPill(
                                    text = if (task.status == "OPEN") {
                                        language.t("திறந்துள்ளது", "OPEN")
                                    } else {
                                        language.t("முடிந்தது", "CLOSED")
                                    },
                                    containerColor = if (task.status == "OPEN") SuccessJadeContainer else MaterialTheme.colorScheme.surfaceVariant,
                                    contentColor = if (task.status == "OPEN") SuccessJade else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = "${language.t("கடைசி தேதி", "Due")}: ${task.dueDate}",
                                style = MaterialTheme.typography.labelSmall,
                                color = PendingTerracotta,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        Text(
                            text = task.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = task.description,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = language.t(
                                        "அனுப்பியவை: $submittedSchools / $targetCount",
                                        "Submitted: $submittedSchools / $targetCount schools"
                                    ),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = SuccessJade,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = language.t(
                                        "அனுப்பாதவை: $pending",
                                        "Pending: $pending"
                                    ),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = PendingTerracotta,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            LinearProgressIndicator(
                                progress = { progress },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp),
                                color = MaterialTheme.colorScheme.primary,
                                trackColor = MaterialTheme.colorScheme.surfaceVariant
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (task.status == "OPEN") {
                                Button(
                                    onClick = { onUploadClicked(task) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("upload_report_${task.id}"),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(Icons.Filled.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = if (mySubmitted) {
                                            language.t("திருத்தி பதிவேற்று", "Update Report")
                                        } else {
                                            language.t("அறிக்கை பதிவேற்று", "Upload Report")
                                        },
                                        maxLines = 1
                                    )
                                }
                            }

                            if (isBeoMode) {
                                OutlinedButton(
                                    onClick = { onSelectTaskForPending(task) },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        text = language.t("அனுப்பாதவை ($pending)", "Pending ($pending)"),
                                        maxLines = 1
                                    )
                                }
                            }
                        }

                        if (isBeoMode) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                TextButton(onClick = { onSelectTaskForSubmitted(task) }) {
                                    Text(language.t("வரிசைக்கிரம அறிக்கைகள் →", "View Chronological List →"))
                                }
                                TextButton(onClick = { onToggleTaskStatus(task) }) {
                                    Text(
                                        if (task.status == "OPEN") language.t("பணியை மூடு", "Close Task")
                                        else language.t("மீண்டும் திற", "Reopen")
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
private fun SubmittedReportsTab(
    language: AppLanguage,
    isBeoMode: Boolean,
    activeTask: TaskAssignment?,
    submissions: List<TaskSubmission>,
    onReviewClicked: (TaskSubmission) -> Unit,
    onExportXls: () -> Unit,
    onExportPdf: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Export bar
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onExportXls,
                    enabled = submissions.isNotEmpty(),
                    colors = ButtonDefaults.buttonColors(containerColor = SuccessJade),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).testTag("export_submitted_xls")
                ) {
                    Icon(Icons.Filled.TableChart, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(language.t("Excel (.xls)", "Export .XLS"))
                }
                OutlinedButton(
                    onClick = onExportPdf,
                    enabled = submissions.isNotEmpty(),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).testTag("export_submitted_pdf")
                ) {
                    Icon(Icons.Filled.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(language.t("PDF பதிவிறக்கம்", "Export PDF"))
                }
            }
        }

        if (submissions.isEmpty()) {
            item {
                EmptyStatePanel(
                    icon = Icons.Filled.UploadFile,
                    title = language.t("இந்தப் பணிக்கு அறிக்கைகள் இல்லை", "No submissions for this task yet"),
                    subtitle = language.t(
                        "ஆசிரியர்கள் பதிவேற்றும் அறிக்கைகள் இங்கு நேர வரிசைப்படி (1, 2, 3...) தோன்றும்.",
                        "Teacher submissions will appear here in chronological order as they arrive."
                    )
                )
            }
        } else {
            items(submissions.indices.toList(), key = { idx -> submissions[idx].id }) { idx ->
                val sub = submissions[idx]
                val statusEnum = SubmissionStatus.fromRaw(sub.status)
                val (bg, fg) = when (statusEnum) {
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
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "#${idx + 1}  ${sub.schoolCode} • ${sub.schoolName}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            StatusPill(
                                text = language.t(statusEnum.tamil, statusEnum.english),
                                containerColor = bg,
                                contentColor = fg
                            )
                        }

                        Text(
                            text = "UDISE: ${sub.udiseCode} • ${sub.clusterName} • ${sub.teacherName}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            StatusPill(
                                text = "${sub.metricLabel}: ${sub.metricValue}",
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            if (sub.secondaryMetricLabel.isNotBlank()) {
                                StatusPill(
                                    text = "${sub.secondaryMetricLabel}: ${sub.secondaryMetricValue}",
                                    containerColor = WarningAmberContainer,
                                    contentColor = WarningAmber
                                )
                            }
                        }

                        Text(
                            text = sub.reportSummary,
                            style = MaterialTheme.typography.bodyMedium
                        )

                        if (!sub.beoRemarks.isNullOrBlank()) {
                            Text(
                                text = "${language.t("BEO குறிப்பு", "BEO Remarks")}: ${sub.beoRemarks}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Medium
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = formatTimestamp(sub.updatedAt ?: sub.createdAt),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (isBeoMode) {
                                TextButton(onClick = { onReviewClicked(sub) }) {
                                    Text(language.t("சரிபார் / குறிப்பு", "Verify / Review"))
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
private fun PendingSchoolsTab(
    language: AppLanguage,
    isBeoMode: Boolean,
    activeTask: TaskAssignment?,
    totalSchools: Int,
    submittedCount: Int,
    pendingSchools: List<School>,
    allPendingCount: Int,
    clusters: List<String>,
    selectedCluster: String?,
    searchQuery: String,
    onClusterSelected: (String?) -> Unit,
    onSearchChanged: (String) -> Unit,
    onSendReminder: () -> Unit,
    onExportPendingXls: () -> Unit,
    onExportPendingPdf: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Pending Summary Banner + Actions
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = PendingTerracottaContainer),
                border = BorderStroke(1.dp, PendingTerracotta.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = language.t(
                                    "அனுப்பாத பள்ளிகள்: $allPendingCount / $totalSchools",
                                    "Non-Submitted Schools: $allPendingCount / $totalSchools"
                                ),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = PendingTerracotta
                            )
                            Text(
                                text = activeTask?.title ?: language.t("பணியைத் தேர்ந்தெடுக்கவும்", "Select a task"),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        StatusPill(
                            text = "${language.t("அனுப்பியது", "Done")}: $submittedCount",
                            containerColor = SuccessJadeContainer,
                            contentColor = SuccessJade
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (isBeoMode && activeTask != null && allPendingCount > 0) {
                            Button(
                                onClick = onSendReminder,
                                colors = ButtonDefaults.buttonColors(containerColor = PendingTerracotta),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f).testTag("send_pending_reminder_button")
                            ) {
                                Icon(Icons.Filled.NotificationsActive, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(language.t("நினைவூட்டல் அனுப்பு", "Remind Pending"), maxLines = 1)
                            }
                        }
                        OutlinedButton(
                            onClick = onExportPendingXls,
                            enabled = pendingSchools.isNotEmpty(),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).testTag("export_pending_xls")
                        ) {
                            Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(language.t("XLS பட்டியல்", "Pending XLS"), maxLines = 1)
                        }
                    }

                    if (pendingSchools.isNotEmpty()) {
                        TextButton(
                            onClick = onExportPendingPdf,
                            modifier = Modifier.align(Alignment.End)
                        ) {
                            Icon(Icons.Filled.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(language.t("PDF ஆக பதிவிறக்கு", "Download Pending PDF"))
                        }
                    }
                }
            }
        }

        // Search & Cluster Filter
        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchChanged,
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                placeholder = { Text(language.t("பள்ளி பெயர் / குறியீடு / UDISE தேடு...", "Search school name / code / UDISE...")) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().testTag("pending_schools_search")
            )
        }

        if (clusters.isNotEmpty()) {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = selectedCluster == null,
                            onClick = { onClusterSelected(null) },
                            label = { Text(language.t("அனைத்து குறுவளங்கள்", "All Clusters")) }
                        )
                    }
                    items(clusters) { cl ->
                        FilterChip(
                            selected = selectedCluster == cl,
                            onClick = { onClusterSelected(if (selectedCluster == cl) null else cl) },
                            label = { Text(cl) }
                        )
                    }
                }
            }
        }

        if (totalSchools == 0) {
            item {
                EmptyStatePanel(
                    icon = Icons.Filled.ReportProblem,
                    title = language.t("பள்ளிகள் பட்டியல் இன்னும் அமைக்கப்படவில்லை", "100 Schools list not initialized yet"),
                    subtitle = language.t(
                        "முகப்புத் திரையில் '100 பள்ளிகளை அமைக்கவும்' என்பதை அழுத்தி பள்ளிப் பட்டியலைச் சேர்க்கவும்.",
                        "Use 'Initialize 100 Schools Now' on the Home Dashboard to populate your 100 block schools."
                    )
                )
            }
        } else if (pendingSchools.isEmpty()) {
            item {
                EmptyStatePanel(
                    icon = Icons.Filled.CheckCircle,
                    title = language.t("அனைத்துப் பள்ளிகளும் அனுப்பிவிட்டன!", "All matching schools have submitted!"),
                    subtitle = language.t(
                        "இந்தத் தேடலில் அனுப்பாத பள்ளிகள் எதுவும் இல்லை.",
                        "Zero non-submitted schools match the current filter."
                    )
                )
            }
        } else {
            items(pendingSchools, key = { it.schoolCode }) { school ->
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                text = "${school.schoolCode} • ${if (language == AppLanguage.TAMIL) school.schoolNameTa else school.schoolName}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "UDISE: ${school.udiseCode} • ${school.clusterName} • HM: ${school.headmasterName}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        StatusPill(
                            text = language.t("அனுப்பவில்லை", "PENDING"),
                            containerColor = PendingTerracottaContainer,
                            contentColor = PendingTerracotta
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CreateTaskDialog(
    language: AppLanguage,
    defaultTargetCount: Long,
    onDismiss: () -> Unit,
    onCreate: (String, String, TaskCategory, String, String, String, Long) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(TaskCategory.ATTENDANCE) }
    var dueDate by remember { mutableStateOf("2026-12-15") }
    var metric1 by remember { mutableStateOf(language.t("வருகை மாணவர்கள்", "Present Students")) }
    var metric2 by remember { mutableStateOf(language.t("மொத்த மாணவர்கள்", "Total Enrolled")) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(language.t("புதிய அறிக்கை பணி ஒதுக்கீடு", "Assign New Reporting Task"), fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(language.t("பணி தலைப்பு *", "Task Title *")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("task_title_input")
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text(language.t("விவரம் & வழிமுறைகள் *", "Instructions *")) },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth().testTag("task_desc_input")
                )
                OutlinedTextField(
                    value = dueDate,
                    onValueChange = { dueDate = it },
                    label = { Text(language.t("கடைசி தேதி", "Due Date (YYYY-MM-DD)")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = metric1,
                    onValueChange = { metric1 = it },
                    label = { Text(language.t("XLS நெடுவரிசை 1 (எண் தரவு)", "XLS Column 1 Label")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = metric2,
                    onValueChange = { metric2 = it },
                    label = { Text(language.t("XLS நெடுவரிசை 2 (விருப்பம்)", "XLS Column 2 Label")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(TaskCategory.entries) { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(language.t(cat.tamil, cat.english)) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onCreate(title, description, category, dueDate, metric1, metric2, defaultTargetCount) },
                enabled = title.trim().length >= 2,
                modifier = Modifier.testTag("confirm_create_task_button")
            ) {
                Text(language.t("பணி ஒதுக்கு", "Assign Task"))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(language.t("ரத்து", "Cancel")) }
        }
    )
}

@Composable
private fun UploadReportDialog(
    language: AppLanguage,
    task: TaskAssignment,
    profile: UserProfile,
    schools: List<School>,
    onDismiss: () -> Unit,
    onSubmit: (School?, String, Long, Long) -> Unit
) {
    val defaultSchool = remember(schools, profile) {
        schools.firstOrNull { it.schoolCode == profile.schoolCode } ?: schools.firstOrNull()
    }
    var selectedSchool by remember { mutableStateOf(defaultSchool) }
    var schoolSearch by remember { mutableStateOf("") }
    var val1 by remember { mutableStateOf("") }
    var val2 by remember { mutableStateOf("") }
    var summary by remember { mutableStateOf("") }

    val matchingSchools = remember(schools, schoolSearch) {
        val q = schoolSearch.trim()
        if (q.isEmpty()) schools.take(6)
        else schools.filter {
            it.schoolCode.contains(q, ignoreCase = true) ||
                it.schoolName.contains(q, ignoreCase = true) ||
                it.schoolNameTa.contains(q, ignoreCase = true)
        }.take(6)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = language.t("உடனடி அறிக்கை பதிவேற்றம் (XLS)", "Instant Report Upload (XLS)"),
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = task.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary
                )

                if (schools.isNotEmpty()) {
                    OutlinedTextField(
                        value = schoolSearch,
                        onValueChange = { schoolSearch = it },
                        label = {
                            Text(
                                selectedSchool?.let { "${it.schoolCode} • ${it.schoolName}" }
                                    ?: language.t("பள்ளியைத் தேடு", "Search School")
                            )
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(matchingSchools, key = { it.schoolCode }) { sc ->
                            FilterChip(
                                selected = selectedSchool?.schoolCode == sc.schoolCode,
                                onClick = { selectedSchool = sc },
                                label = { Text("${sc.schoolCode} ${sc.schoolType}") }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = val1,
                    onValueChange = { val1 = it.filter { ch -> ch.isDigit() } },
                    label = { Text("${task.metricLabel.ifBlank { "Value 1" }} *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("report_metric1_input")
                )

                if (task.secondaryMetricLabel.isNotBlank()) {
                    OutlinedTextField(
                        value = val2,
                        onValueChange = { val2 = it.filter { ch -> ch.isDigit() } },
                        label = { Text(task.secondaryMetricLabel) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("report_metric2_input")
                    )
                }

                OutlinedTextField(
                    value = summary,
                    onValueChange = { summary = it },
                    label = { Text(language.t("அறிக்கை குறிப்பு *", "Report Summary / Remarks *")) },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth().testTag("report_summary_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSubmit(
                        selectedSchool,
                        summary,
                        val1.toLongOrNull() ?: 0L,
                        val2.toLongOrNull() ?: 0L
                    )
                },
                enabled = summary.trim().isNotEmpty(),
                modifier = Modifier.testTag("confirm_upload_report_button")
            ) {
                Text(language.t("பதிவேற்று", "Upload Now"))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(language.t("ரத்து", "Cancel")) }
        }
    )
}

@Composable
private fun ReviewSubmissionDialog(
    language: AppLanguage,
    submission: TaskSubmission,
    onDismiss: () -> Unit,
    onSaveReview: (SubmissionStatus, String) -> Unit
) {
    var selectedStatus by remember { mutableStateOf(SubmissionStatus.VERIFIED) }
    var remarks by remember { mutableStateOf(submission.beoRemarks ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("${submission.schoolCode} • ${submission.schoolName}", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(SubmissionStatus.VERIFIED, SubmissionStatus.NEEDS_REVISION).forEach { st ->
                        FilterChip(
                            selected = selectedStatus == st,
                            onClick = { selectedStatus = st },
                            label = { Text(language.t(st.tamil, st.english)) }
                        )
                    }
                }
                OutlinedTextField(
                    value = remarks,
                    onValueChange = { remarks = it },
                    label = { Text(language.t("BEO குறிப்பு", "BEO Remarks")) },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(onClick = { onSaveReview(selectedStatus, remarks) }) {
                Text(language.t("சேமி", "Save"))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(language.t("ரத்து", "Cancel")) }
        }
    )
}
