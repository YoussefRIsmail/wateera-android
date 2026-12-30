package com.wateera.app.ui.search

import androidx.compose.foundation.clickable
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.wateera.app.R
import com.wateera.app.core.database.GlobalSearchFtsEntity
import com.wateera.app.core.database.NoteEntity
import com.wateera.app.core.database.TaskEntity
import com.wateera.app.ui.components.WateeraCard

@Composable
fun GlobalSearchAndTrashSheet(
    results: List<GlobalSearchFtsEntity>,
    trashedTasks: List<TaskEntity>,
    trashedNotes: List<NoteEntity>,
    onSearch: (String) -> Unit,
    onRestoreTask: (String) -> Unit,
    onRestoreNote: (String) -> Unit,
    onSelectResult: (GlobalSearchFtsEntity) -> Unit = {},
    onDismiss: () -> Unit
) {
    var mode by remember { mutableIntStateOf(0) }
    var query by remember { mutableStateOf("") }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 28.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = mode == 0, onClick = { mode = 0 }, label = { Text(stringResource(R.string.search_tab_instant)) })
                FilterChip(selected = mode == 1, onClick = { mode = 1 }, label = { Text(stringResource(R.string.search_tab_trash, trashedTasks.size + trashedNotes.size)) })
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
                    label = { Text(stringResource(R.string.search_placeholder)) },
                    shape = RoundedCornerShape(16.dp),
                    singleLine = true
                )
                Spacer(Modifier.height(10.dp))
                LazyColumn(
                    modifier = Modifier.height(280.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(
                        items = results,
                        key = { "${it.entityType}_${it.entityId}" },
                        contentType = { it.entityType }
                    ) { item ->
                        WateeraCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelectResult(item) }
                        ) {
                            Column(Modifier.padding(16.dp)) {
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
                    items(
                        items = trashedTasks,
                        key = { "t_${it.id}" },
                        contentType = { "trashed_task" }
                    ) { t ->
                        WateeraCard(modifier = Modifier.fillMaxWidth()) {
                            Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(t.title, fontWeight = FontWeight.SemiBold)
                                    Text(stringResource(R.string.search_deleted_task), style = MaterialTheme.typography.labelSmall)
                                }
                                IconButton(onClick = { onRestoreTask(t.id) }) {
                                    Icon(Icons.Default.Restore, contentDescription = stringResource(R.string.studio_backup_restore))
                                }
                            }
                        }
                    }
                    items(
                        items = trashedNotes,
                        key = { "n_${it.id}" },
                        contentType = { "trashed_note" }
                    ) { n ->
                        WateeraCard(modifier = Modifier.fillMaxWidth()) {
                            Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(n.title, fontWeight = FontWeight.SemiBold)
                                    Text(stringResource(R.string.search_deleted_note), style = MaterialTheme.typography.labelSmall)
                                }
                                IconButton(onClick = { onRestoreNote(n.id) }) {
                                    Icon(Icons.Default.Restore, contentDescription = stringResource(R.string.studio_backup_restore))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
