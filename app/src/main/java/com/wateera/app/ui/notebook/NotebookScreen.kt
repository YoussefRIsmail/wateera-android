package com.wateera.app.ui.notebook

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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.CheckBoxOutlineBlank
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Today
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.wateera.app.core.database.BlockDirection
import com.wateera.app.core.database.NoteBlock
import com.wateera.app.core.database.NoteBlockType
import com.wateera.app.core.database.NoteEntity
import com.wateera.app.core.feature.FeatureFlags
import com.wateera.app.core.feature.WateeraFeature
import com.wateera.app.ui.components.WateeraCard
import kotlinx.coroutines.launch

@Composable
fun NotebookScreen(
    flags: FeatureFlags,
    notes: List<NoteEntity>,
    parseBlocks: (String) -> List<NoteBlock>,
    onSaveNote: (NoteEntity, List<NoteBlock>) -> Unit,
    onDeleteNote: (String) -> Unit,
    onGetOrCreateDailyNote: suspend () -> NoteEntity,
    onExportNote: (android.content.Context, NoteEntity, Boolean) -> Unit,
    onEditingChanged: (Boolean) -> Unit = {}
) {
    var editingNote by remember { mutableStateOf<NoteEntity?>(null) }
    androidx.compose.runtime.LaunchedEffect(editingNote != null) {
        onEditingChanged(editingNote != null)
    }
    androidx.compose.runtime.DisposableEffect(Unit) {
        onDispose { onEditingChanged(false) }
    }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    val active = editingNote
    if (active != null) {
        NoteBlockEditor(
            note = active,
            initialBlocks = remember(active.id) {
                parseBlocks(active.blocksJson).ifEmpty { listOf(NoteBlock(type = NoteBlockType.PARAGRAPH, content = "")) }
            },
            perBlockRtlEnabled = flags.isEnabled(WateeraFeature.PER_BLOCK_RTL_LTR),
            onBack = { editingNote = null },
            onSave = { updatedNote, blocks ->
                onSaveNote(updatedNote, blocks)
                editingNote = null
            },
            onExportMd = { onExportNote(context, active, false) },
            onExportPdf = { onExportNote(context, active, true) }
        )
        return
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 124.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "notebook_header") {
            val newNoteDefault = androidx.compose.ui.res.stringResource(com.wateera.app.R.string.note_new_default)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    androidx.compose.ui.res.stringResource(com.wateera.app.R.string.note_header_title),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (flags.isEnabled(WateeraFeature.DAILY_NOTES_BACKLINKS)) {
                        IconButton(onClick = {
                            scope.launch { editingNote = onGetOrCreateDailyNote() }
                        }) {
                            Icon(
                                Icons.Default.Today,
                                contentDescription = androidx.compose.ui.res.stringResource(com.wateera.app.R.string.note_daily_desc)
                            )
                        }
                    }
                    Button(onClick = {
                        editingNote = NoteEntity(title = newNoteDefault)
                    }) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(
                            androidx.compose.ui.res.stringResource(com.wateera.app.R.string.note_new_btn),
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }

        items(notes, key = { it.id }, contentType = { "note" }) { note ->
            WateeraCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .animateItem()
                    .clickable { editingNote = note }
            ) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.Top) {
                    Column(Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (note.isPinned) {
                                Icon(Icons.Default.PushPin, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.primary)
                                Spacer(Modifier.width(4.dp))
                            }
                            Text(note.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                        if (note.plainPreview.isNotBlank()) {
                            Spacer(Modifier.height(4.dp))
                            Text(note.plainPreview, style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(note.category, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    }
                    IconButton(onClick = { onDeleteNote(note.id) }) {
                        Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun NoteBlockEditor(
    note: NoteEntity,
    initialBlocks: List<NoteBlock>,
    perBlockRtlEnabled: Boolean,
    onBack: () -> Unit,
    onSave: (NoteEntity, List<NoteBlock>) -> Unit,
    onExportMd: () -> Unit,
    onExportPdf: () -> Unit
) {
    var title by remember { mutableStateOf(note.title) }
    var category by remember { mutableStateOf(note.category) }
    val blocks = remember { mutableStateListOf<NoteBlock>().apply { addAll(initialBlocks) } }
    val untitledLabel = androidx.compose.ui.res.stringResource(com.wateera.app.R.string.note_untitled)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(top = 12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = androidx.compose.ui.res.stringResource(com.wateera.app.R.string.onb_back)
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onExportMd) {
                    Icon(
                        Icons.Default.Description,
                        contentDescription = androidx.compose.ui.res.stringResource(com.wateera.app.R.string.note_export_md)
                    )
                }
                IconButton(onClick = onExportPdf) {
                    Icon(
                        Icons.Default.PictureAsPdf,
                        contentDescription = androidx.compose.ui.res.stringResource(com.wateera.app.R.string.note_export_pdf)
                    )
                }
                Button(onClick = {
                    onSave(note.copy(title = title.ifBlank { untitledLabel }, category = category), blocks.toList())
                }) {
                    Text(androidx.compose.ui.res.stringResource(com.wateera.app.R.string.common_save))
                }
            }
        }

        OutlinedTextField(
            value = title,
            onValueChange = { title = it },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            label = { Text(androidx.compose.ui.res.stringResource(com.wateera.app.R.string.note_title_label)) },
            shape = RoundedCornerShape(16.dp),
            singleLine = true
        )
        Spacer(Modifier.height(8.dp))

        // Add Block Toolbar
        val blockOptions = listOf(
            com.wateera.app.R.string.note_block_paragraph to NoteBlockType.PARAGRAPH,
            com.wateera.app.R.string.note_block_heading to NoteBlockType.HEADING_2,
            com.wateera.app.R.string.note_block_checklist to NoteBlockType.CHECKLIST,
            com.wateera.app.R.string.note_block_bullet to NoteBlockType.BULLET,
            com.wateera.app.R.string.note_block_callout to NoteBlockType.CALLOUT,
            com.wateera.app.R.string.note_block_code to NoteBlockType.CODE
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            items(blockOptions, key = { it.second.name }) { (labelRes, type) ->
                AssistChip(
                    onClick = {
                        blocks.add(
                            NoteBlock(
                                type = type,
                                content = "",
                                direction = if (type == NoteBlockType.CODE) BlockDirection.LTR else BlockDirection.AUTO
                            )
                        )
                    },
                    label = { Text("+ ${androidx.compose.ui.res.stringResource(labelRes)}", maxLines = 1, softWrap = false) }
                )
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 124.dp)
        ) {
            items(blocks.indices.toList(), key = { blocks[it].id }) { idx ->
                val block = blocks[idx]
                val effectiveDir = when (block.direction) {
                    BlockDirection.RTL -> LayoutDirection.Rtl
                    BlockDirection.LTR -> LayoutDirection.Ltr
                    BlockDirection.AUTO -> {
                        val firstLetter = block.content.firstOrNull { it.isLetter() }
                        if (firstLetter != null && firstLetter in '\u0000'..'\u007F') LayoutDirection.Ltr else LayoutDirection.Rtl
                    }
                }
                val blockTypeLabel = when (block.type) {
                    NoteBlockType.PARAGRAPH -> androidx.compose.ui.res.stringResource(com.wateera.app.R.string.note_block_paragraph)
                    NoteBlockType.HEADING_1, NoteBlockType.HEADING_2 -> androidx.compose.ui.res.stringResource(com.wateera.app.R.string.note_block_heading)
                    NoteBlockType.CHECKLIST -> androidx.compose.ui.res.stringResource(com.wateera.app.R.string.note_block_checklist)
                    NoteBlockType.BULLET -> androidx.compose.ui.res.stringResource(com.wateera.app.R.string.note_block_bullet)
                    NoteBlockType.CALLOUT -> androidx.compose.ui.res.stringResource(com.wateera.app.R.string.note_block_callout)
                    NoteBlockType.CODE -> androidx.compose.ui.res.stringResource(com.wateera.app.R.string.note_block_code)
                    else -> block.type.name
                }
                val blockDirLabel = when (block.direction) {
                    BlockDirection.AUTO -> androidx.compose.ui.res.stringResource(com.wateera.app.R.string.note_dir_auto)
                    BlockDirection.RTL -> androidx.compose.ui.res.stringResource(com.wateera.app.R.string.note_dir_rtl)
                    BlockDirection.LTR -> androidx.compose.ui.res.stringResource(com.wateera.app.R.string.note_dir_ltr)
                }
                WateeraCard(
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = when (block.type) {
                        NoteBlockType.CALLOUT -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                        NoteBlockType.CODE -> MaterialTheme.colorScheme.surfaceContainerHigh
                        else -> null
                    }
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(blockTypeLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (perBlockRtlEnabled) {
                                    TextButton(onClick = {
                                        val nextDir = when (block.direction) {
                                            BlockDirection.AUTO -> BlockDirection.RTL
                                            BlockDirection.RTL -> BlockDirection.LTR
                                            BlockDirection.LTR -> BlockDirection.AUTO
                                        }
                                        blocks[idx] = block.copy(direction = nextDir)
                                    }) {
                                        Text(blockDirLabel, style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                                IconButton(
                                    onClick = { if (blocks.size > 1) blocks.removeAt(idx) },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
                                }
                            }
                        }

                        CompositionLocalProvider(LocalLayoutDirection provides effectiveDir) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                if (block.type == NoteBlockType.CHECKLIST) {
                                    Checkbox(
                                        checked = block.checked,
                                        onCheckedChange = { blocks[idx] = block.copy(checked = it) }
                                    )
                                }
                                OutlinedTextField(
                                    value = block.content,
                                    onValueChange = { blocks[idx] = block.copy(content = it) },
                                    modifier = Modifier.fillMaxWidth(),
                                    textStyle = if (block.type == NoteBlockType.CODE) {
                                        MaterialTheme.typography.bodyMedium.copy(fontFamily = com.wateera.app.core.theme.WateeraFonts.CodeMonoFamily)
                                    } else if (block.type in listOf(NoteBlockType.HEADING_1, NoteBlockType.HEADING_2)) {
                                        MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                                    } else {
                                        MaterialTheme.typography.bodyLarge
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    minLines = if (block.type == NoteBlockType.CODE) 2 else 1
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
