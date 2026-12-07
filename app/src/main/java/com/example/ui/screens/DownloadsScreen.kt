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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AppLanguage
import com.example.data.Grievance
import com.example.data.Meeting
import com.example.data.MeetingRsvp
import com.example.data.School
import com.example.data.TaskAssignment
import com.example.data.TaskSubmission
import com.example.data.t
import com.example.ui.components.SectionHeaderRow
import com.example.ui.components.StatusPill
import com.example.ui.theme.InfoIndigo
import com.example.ui.theme.InfoIndigoContainer
import com.example.ui.theme.PendingTerracotta
import com.example.ui.theme.PendingTerracottaContainer
import com.example.ui.theme.SuccessJade
import com.example.ui.theme.SuccessJadeContainer
import com.example.util.ExportedFileRecord
import com.example.util.ReportExporter

@Composable
fun DownloadsScreen(
    language: AppLanguage,
    schools: List<School>,
    tasks: List<TaskAssignment>,
    submissions: List<TaskSubmission>,
    grievances: List<Grievance>,
    meetings: List<Meeting>,
    rsvps: List<MeetingRsvp>,
    selectedTaskId: String?,
    recentExports: List<ExportedFileRecord>,
    onSelectTask: (String) -> Unit,
    onExportSubmissions: (TaskAssignment?, List<TaskSubmission>, Boolean) -> ExportedFileRecord,
    onExportPending: (TaskAssignment?, List<School>, Boolean) -> ExportedFileRecord,
    onExportMasterCompliance: (Boolean) -> ExportedFileRecord,
    onExportGrievances: (Boolean) -> ExportedFileRecord,
    onExportMeetings: (Boolean) -> ExportedFileRecord
) {
    val context = LocalContext.current
    val activeTask = remember(tasks, selectedTaskId) {
        tasks.firstOrNull { it.id == selectedTaskId } ?: tasks.firstOrNull()
    }
    val taskSubs = remember(submissions, activeTask) {
        if (activeTask == null) submissions else submissions.filter { it.taskId == activeTask.id }
    }
    val pendingSchools = remember(schools, taskSubs) {
        val submittedCodes = taskSubs.map { it.schoolCode }.toSet()
        schools.filter { it.schoolCode !in submittedCodes }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (tasks.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = language.t("பதிவிறக்கப் பணியைத் தேர்ந்தெடுக்கவும்:", "Select Task for Report Export:"),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(tasks, key = { it.id }) { task ->
                            FilterChip(
                                selected = activeTask?.id == task.id,
                                onClick = { onSelectTask(task.id) },
                                label = { Text(task.title, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                            )
                        }
                    }
                }
            }
        }

        // Export Pack 1: Submitted School Data (XLS & PDF)
        item {
            ExportOptionCard(
                title = language.t("அனுப்பிய பள்ளிகள் அறிக்கை (வரிசைக்கிரமம்)", "Submitted Schools Register (Chronological)"),
                subtitle = language.t(
                    "${activeTask?.title ?: "அனைத்துப் பணிகள்"} • ${taskSubs.size} அறிக்கைகள் XLS வடிவில்",
                    "${activeTask?.title ?: "All Tasks"} • ${taskSubs.size} structured rows ready for Excel/PDF"
                ),
                badgeText = "${taskSubs.size} ${language.t("பதிவுகள்", "rows")}",
                badgeBg = SuccessJadeContainer,
                badgeFg = SuccessJade,
                language = language,
                xlsTag = "download_submissions_xls",
                pdfTag = "download_submissions_pdf",
                onDownloadXls = { onExportSubmissions(activeTask, taskSubs, false) },
                onDownloadPdf = { onExportSubmissions(activeTask, taskSubs, true) }
            )
        }

        // Export Pack 2: Non-Submitted (Pending) Schools List
        item {
            ExportOptionCard(
                title = language.t("அனுப்பாத (நிலுவை) பள்ளிகள் பட்டியல்", "Non-Submitted (Pending) Schools List"),
                subtitle = language.t(
                    "UDISE, குறுவளம், தலைமை ஆசிரியர் விவரங்களுடன் ${pendingSchools.size} அனுப்பாத பள்ளிகள்",
                    "${pendingSchools.size} pending schools with UDISE, Cluster & Headmaster details"
                ),
                badgeText = "${pendingSchools.size} ${language.t("நிலுவை", "pending")}",
                badgeBg = PendingTerracottaContainer,
                badgeFg = PendingTerracotta,
                language = language,
                xlsTag = "download_pending_xls",
                pdfTag = "download_pending_pdf",
                onDownloadXls = { onExportPending(activeTask, pendingSchools, false) },
                onDownloadPdf = { onExportPending(activeTask, pendingSchools, true) }
            )
        }

        // Export Pack 3: 100-School Master Compliance Register
        item {
            ExportOptionCard(
                title = language.t("100 பள்ளிகள் ஒட்டுமொத்த இணக்கப் பதிவேடு", "100-School Master Compliance Sheet"),
                subtitle = language.t(
                    "அனைத்து ${schools.size} பள்ளிகளின் முழுமையான பணி நிறைவு சதவீதம்",
                    "Complete compliance breakdown across all ${schools.size} block schools"
                ),
                badgeText = "${schools.size} ${language.t("பள்ளிகள்", "schools")}",
                badgeBg = InfoIndigoContainer,
                badgeFg = InfoIndigo,
                language = language,
                xlsTag = "download_master_xls",
                pdfTag = "download_master_pdf",
                onDownloadXls = { onExportMasterCompliance(false) },
                onDownloadPdf = { onExportMasterCompliance(true) }
            )
        }

        // Export Pack 4: Grievances Register
        item {
            ExportOptionCard(
                title = language.t("ஆசிரியர் குறைதீர்ப்பு பதிவேடு", "Teacher Grievances Register"),
                subtitle = language.t(
                    "மொத்தம் ${grievances.size} மனுக்கள் மற்றும் BEO தீர்வு நிலைகள்",
                    "${grievances.size} grievances with priority, status & BEO responses"
                ),
                badgeText = "${grievances.size}",
                badgeBg = MaterialTheme.colorScheme.secondaryContainer,
                badgeFg = MaterialTheme.colorScheme.onSecondaryContainer,
                language = language,
                xlsTag = "download_grievances_xls",
                pdfTag = "download_grievances_pdf",
                onDownloadXls = { onExportGrievances(false) },
                onDownloadPdf = { onExportGrievances(true) }
            )
        }

        // Export Pack 5: Meetings Attendance
        item {
            ExportOptionCard(
                title = language.t("கூட்டம் & பயிற்சி வருகைப் பதிவேடு", "Meetings & Training Attendance Sheet"),
                subtitle = language.t(
                    "${meetings.size} நிகழ்வுகள் • ${rsvps.size} பங்கேற்பு பதிவுகள்",
                    "${meetings.size} scheduled events • ${rsvps.size} confirmed attendees"
                ),
                badgeText = "${rsvps.size}",
                badgeBg = InfoIndigoContainer,
                badgeFg = InfoIndigo,
                language = language,
                xlsTag = "download_meetings_xls",
                pdfTag = "download_meetings_pdf",
                onDownloadXls = { onExportMeetings(false) },
                onDownloadPdf = { onExportMeetings(true) }
            )
        }

        // Recent Downloaded Files with 1-tap Share
        if (recentExports.isNotEmpty()) {
            item {
                SectionHeaderRow(
                    title = language.t("சமீபத்திய பதிவிறக்கங்கள்", "Recent Downloads"),
                    trailingText = "Downloads/KalviConnect"
                )
            }
            items(recentExports, key = { "${it.fileName}_${it.timestampLabel}" }) { rec ->
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.DownloadDone,
                                contentDescription = null,
                                tint = SuccessJade
                            )
                            Column {
                                Text(
                                    text = rec.fileName,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${rec.formatLabel} • ${rec.rowCount} rows • ${rec.timestampLabel}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        IconButton(
                            onClick = { ReportExporter.shareExportedFile(context, rec) },
                            modifier = Modifier.testTag("share_export_${rec.fileName}")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Share,
                                contentDescription = language.t("பகிர்", "Share file"),
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ExportOptionCard(
    title: String,
    subtitle: String,
    badgeText: String,
    badgeBg: androidx.compose.ui.graphics.Color,
    badgeFg: androidx.compose.ui.graphics.Color,
    language: AppLanguage,
    xlsTag: String,
    pdfTag: String,
    onDownloadXls: () -> ExportedFileRecord,
    onDownloadPdf: () -> ExportedFileRecord
) {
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
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                StatusPill(text = badgeText, containerColor = badgeBg, contentColor = badgeFg)
            }
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = { onDownloadXls() },
                    colors = ButtonDefaults.buttonColors(containerColor = SuccessJade),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).testTag(xlsTag)
                ) {
                    Icon(Icons.Filled.TableChart, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(language.t("Excel (.xls)", "Download .XLS"))
                }
                OutlinedButton(
                    onClick = { onDownloadPdf() },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).testTag(pdfTag)
                ) {
                    Icon(Icons.Filled.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(language.t("PDF அறிக்கை", "Download PDF"))
                }
            }
        }
    }
}
