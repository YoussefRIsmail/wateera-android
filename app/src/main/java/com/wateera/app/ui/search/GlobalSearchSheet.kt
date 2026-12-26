package com.wateera.app.ui.search

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.wateera.app.core.database.GlobalSearchFtsEntity
import com.wateera.app.core.database.NoteEntity
import com.wateera.app.core.database.TaskEntity

@Composable
fun GlobalSearchAndTrashSheet(
    results: List<GlobalSearchFtsEntity>,
    trashedTasks: List<TaskEntity>,
    trashedNotes: List<NoteEntity>,
    onSearch: (String) -> Unit,
    onRestoreTask: (String) -> Unit,
    onRestoreNote: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var mode by remember { mutableIntStateOf(0) }
    var query by remember { mutableStateOf("") }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
                .padding(bottom = 28.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = mode == 0, onClick = { mode = 0 }, label = { Text("بحث فوري") })
                FilterChip(selected = mode == 1, onClick = { mode = 1 }, label = { Text("سلة المحذوفات (${trashedTasks.size + trashedNotes.size})") })
            }
            Spacer(Modifier.height(10.dp))

            if (mode == 0) {
                OutlinedTextField(
                    value = query,
                    onValueChange = {
                        query = it
                        onSearch(it)
                    },
                    modifier = Modifier.fillMaxWidth(),
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    label = { Text("دوّر في المهام والعادات والدفتر...") },
                    shape = RoundedCornerShape(14.dp),
                    singleLine = true
                )
                Spacer(Modifier.height(10.dp))
                LazyColumn(
                    modifier = Modifier.height(280.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(results, key = { "${it.entityType}_${it.entityId}" }) { item ->
                        Card(shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(12.dp)) {
                                Text(item.title, fontWeight = FontWeight.Bold)
                                Text(item.entityType, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.height(300.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(trashedTasks, key = { "t_${it.id}" }) { t ->
                        Card(shape = RoundedCornerShape(14.dp)) {
                            Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(t.title, fontWeight = FontWeight.SemiBold)
                                    Text("مهمة محذوفة", style = MaterialTheme.typography.labelSmall)
                                }
                                IconButton(onClick = { onRestoreTask(t.id) }) {
                                    Icon(Icons.Default.Restore, contentDescription = "استرجاع")
                                }
                            }
                        }
                    }
                    items(trashedNotes, key = { "n_${it.id}" }) { n ->
                        Card(shape = RoundedCornerShape(14.dp)) {
                            Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(n.title, fontWeight = FontWeight.SemiBold)
                                    Text("ملاحظة محذوفة", style = MaterialTheme.typography.labelSmall)
                                }
                                IconButton(onClick = { onRestoreNote(n.id) }) {
                                    Icon(Icons.Default.Restore, contentDescription = "استرجاع")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
