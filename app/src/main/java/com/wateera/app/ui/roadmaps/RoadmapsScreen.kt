package com.wateera.app.ui.roadmaps

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.outlined.Circle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.wateera.app.core.database.LearningResourceEntity
import com.wateera.app.core.database.MilestoneEntity
import com.wateera.app.core.database.ResourceType
import com.wateera.app.core.database.RoadmapEntity
import com.wateera.app.core.database.RoadmapStatus
import com.wateera.app.core.theme.LocalWateeraSemanticColors
import com.wateera.app.ui.components.WateeraCard

@Composable
fun RoadmapsScreen(
    roadmaps: List<RoadmapEntity>,
    milestones: List<MilestoneEntity>,
    resources: List<LearningResourceEntity>,
    onSaveRoadmap: (RoadmapEntity) -> Unit,
    onDeleteRoadmap: (String) -> Unit,
    onSaveMilestone: (MilestoneEntity) -> Unit,
    onSaveResource: (LearningResourceEntity) -> Unit,
    onDeleteResource: (String) -> Unit,
    onScheduleMilestoneToday: (RoadmapEntity, MilestoneEntity) -> Unit = { _, _ -> }
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var kanbanMode by remember { mutableStateOf(false) }
    var showAddRoadmap by remember { mutableStateOf(false) }
    var showAddResource by remember { mutableStateOf(false) }
    var addingMilestoneFor by remember { mutableStateOf<String?>(null) }
    val context = LocalContext.current
    val semantics = LocalWateeraSemanticColors.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(top = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = selectedTab == 0, onClick = { selectedTab = 0 }, label = { Text("الأهداف") })
                FilterChip(selected = selectedTab == 1, onClick = { selectedTab = 1 }, label = { Text("مصادر التعلم") })
            }
            if (selectedTab == 0) {
                FilterChip(selected = kanbanMode, onClick = { kanbanMode = !kanbanMode }, label = { Text(if (kanbanMode) "كانبان" else "قائمة") })
            }
        }

        if (selectedTab == 0) {
            if (kanbanMode) {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(RoadmapStatus.entries) { status ->
                        val itemsInCol = roadmaps.filter { it.status == status.name }
                        WateeraCard(
                            modifier = Modifier.width(260.dp),
                            containerColor = MaterialTheme.colorScheme.surfaceContainer
                        ) {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("${status.labelArEg} (${itemsInCol.size})", fontWeight = FontWeight.Bold)
                                itemsInCol.forEach { rm ->
                                    WateeraCard(modifier = Modifier.fillMaxWidth()) {
                                        Text(rm.title, modifier = Modifier.padding(16.dp), style = MaterialTheme.typography.bodyMedium)
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 124.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Button(onClick = { showAddRoadmap = true }) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("مسار هدف جديد")
                        }
                    }
                    items(roadmaps, key = { it.id }) { rm ->
                        val ms = milestones.filter { it.roadmapId == rm.id }
                        val done = ms.count { it.isCompleted }
                        val pct = if (ms.isEmpty()) 0f else done.toFloat() / ms.size.toFloat()
                        WateeraCard(modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f)) {
                                        Text(rm.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                        if (rm.description.isNotBlank()) {
                                            Text(rm.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                    IconButton(onClick = { onDeleteRoadmap(rm.id) }) {
                                        Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
                                    }
                                }
                                LinearProgressIndicator(progress = { pct }, modifier = Modifier.fillMaxWidth())
                                Text("التقدم: ${(pct * 100).toInt()}% ($done/${ms.size})", style = MaterialTheme.typography.labelSmall)
                                ms.forEach { m ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { onSaveMilestone(m.copy(isCompleted = !m.isCompleted)) }
                                            .padding(vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            if (m.isCompleted) Icons.Default.CheckCircle else Icons.Outlined.Circle,
                                            contentDescription = null,
                                            tint = if (m.isCompleted) semantics.success else MaterialTheme.colorScheme.outline,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            m.title,
                                            style = MaterialTheme.typography.bodyMedium,
                                            modifier = Modifier.weight(1f)
                                        )
                                        if (!m.isCompleted) {
                                            TextButton(
                                                onClick = { onScheduleMilestoneToday(rm, m) }
                                            ) {
                                                Text(
                                                    androidx.compose.ui.res.stringResource(com.wateera.app.R.string.milestone_add_today),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    maxLines = 1,
                                                    softWrap = false
                                                )
                                            }
                                        }
                                    }
                                }
                                TextButton(onClick = { addingMilestoneFor = rm.id }) { Text("+ إضافة مرحلة") }
                            }
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 124.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Button(onClick = { showAddResource = true }) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("إضافة مصدر تعلّم")
                    }
                }
                items(resources, key = { it.id }) { res ->
                    val pct = if (res.progressTotal <= 0) 0f else (res.progressCurrent.toFloat() / res.progressTotal).coerceIn(0f, 1f)
                    WateeraCard(modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(res.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    val typeLabel = runCatching { ResourceType.valueOf(res.type).labelArEg }.getOrDefault(res.type)
                                    Text("$typeLabel • ${res.progressCurrent}/${res.progressTotal}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                if (res.url.isNotBlank()) {
                                    IconButton(onClick = {
                                        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(res.url))) }
                                    }) {
                                        Icon(Icons.Default.OpenInNew, contentDescription = null)
                                    }
                                }
                                IconButton(onClick = { onDeleteResource(res.id) }) {
                                    Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
                                }
                            }
                            LinearProgressIndicator(progress = { pct }, modifier = Modifier.fillMaxWidth())
                            Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                                TextButton(onClick = {
                                    onSaveResource(res.copy(progressCurrent = (res.progressCurrent + 1).coerceAtMost(res.progressTotal)))
                                }) { Text("+1 تقدّم") }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddRoadmap) {
        var title by remember { mutableStateOf("") }
        var desc by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddRoadmap = false },
            title = { Text("مسار هدف جديد") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("عنوان الهدف") }, singleLine = true)
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("وصف مختصر") })
                }
            },
            confirmButton = {
                Button(enabled = title.isNotBlank(), onClick = {
                    onSaveRoadmap(RoadmapEntity(title = title.trim(), description = desc.trim()))
                    showAddRoadmap = false
                }) { Text("حفظ") }
            },
            dismissButton = { TextButton(onClick = { showAddRoadmap = false }) { Text("إلغاء") } }
        )
    }

    addingMilestoneFor?.let { rmId ->
        var title by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { addingMilestoneFor = null },
            title = { Text("مرحلة جديدة") },
            text = { OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("اسم المرحلة") }, singleLine = true) },
            confirmButton = {
                Button(enabled = title.isNotBlank(), onClick = {
                    onSaveMilestone(MilestoneEntity(roadmapId = rmId, title = title.trim()))
                    addingMilestoneFor = null
                }) { Text("إضافة") }
            },
            dismissButton = { TextButton(onClick = { addingMilestoneFor = null }) { Text("إلغاء") } }
        )
    }

    if (showAddResource) {
        var title by remember { mutableStateOf("") }
        var url by remember { mutableStateOf("") }
        var total by remember { mutableStateOf("10") }
        AlertDialog(
            onDismissRequest = { showAddResource = false },
            title = { Text("إضافة مصدر تعلّم") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("الاسم (كتاب / كورس / مقال)") }, singleLine = true)
                    OutlinedTextField(value = url, onValueChange = { url = it }, label = { Text("الرابط (اختياري)") }, singleLine = true)
                    OutlinedTextField(value = total, onValueChange = { total = it.filter { c -> c.isDigit() } }, label = { Text("عدد الفصول / الصفحات") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(enabled = title.isNotBlank(), onClick = {
                    onSaveResource(LearningResourceEntity(title = title.trim(), url = url.trim(), progressTotal = total.toIntOrNull()?.coerceAtLeast(1) ?: 10))
                    showAddResource = false
                }) { Text("حفظ") }
            },
            dismissButton = { TextButton(onClick = { showAddResource = false }) { Text("إلغاء") } }
        )
    }
}
