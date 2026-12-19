package com.horivya.app.ui.ai

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.horivya.app.R
import com.horivya.app.data.db.AiConversationEntity
import androidx.compose.foundation.interaction.MutableInteractionSource
import com.horivya.app.data.repo.AiConversationRepository
import com.horivya.app.ui.common.pressScale
import kotlinx.coroutines.launch

@Composable
internal fun ConversationLibrary(
    repo: AiConversationRepository, onDismiss: () -> Unit, onNew: () -> Unit,
    onSelect: (Long) -> Unit, onRemoved: (Long) -> Unit
) {
    val rows by remember(repo) { repo.library() }.collectAsState(emptyList())
    val scope = rememberCoroutineScope()
    var query by remember { mutableStateOf("") }
    var archived by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<AiConversationEntity?>(null) }
    var deleting by remember { mutableStateOf(false) }
    val row = editing
    if (row != null) {
        var title by remember(row.id) { mutableStateOf(row.title) }
        var memory by remember(row.id) { mutableStateOf(row.summary) }
        AlertDialog(onDismissRequest = { editing = null }, shape = MaterialTheme.shapes.extraLarge, title = { Text(stringResource(if (deleting) R.string.ai_delete_chat else R.string.ai_edit_chat)) },
            text = {
                if (deleting) Text(row.title) else Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(title, { title = it.take(120) }, label = { Text(stringResource(R.string.ai_chat_title)) }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(memory, { memory = it.take(500) }, label = { Text(stringResource(R.string.ai_chat_memory)) }, modifier = Modifier.fillMaxWidth())
                    Text(stringResource(R.string.ai_chat_memory_hint), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    TextButton(onClick = { deleting = true }, modifier = Modifier.heightIn(min = 48.dp), colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)) { Text(stringResource(R.string.ai_delete_chat)) }
                }
            },
            confirmButton = { TextButton(onClick = { scope.launch {
                if (deleting) { repo.delete(row); onRemoved(row.id) }
                else { repo.rename(row.id, title); repo.setMemory(row.id, memory) }
                editing = null
            } }) { Text(stringResource(R.string.ai_confirm)) } },
            dismissButton = { TextButton(onClick = { editing = null }) { Text(stringResource(R.string.action_cancel)) } })
        return
    }
    AlertDialog(onDismissRequest = onDismiss, shape = MaterialTheme.shapes.extraLarge, title = { Text(stringResource(R.string.ai_conversations)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(query, { query = it }, singleLine = true, label = { Text(stringResource(R.string.ai_chat_search)) }, modifier = Modifier.fillMaxWidth())
                val archivedInteraction = remember { MutableInteractionSource() }
                FilterChip(selected = archived, onClick = { archived = !archived }, interactionSource = archivedInteraction, modifier = Modifier.heightIn(min = 48.dp).pressScale(archivedInteraction), label = { Text(stringResource(R.string.ai_archived_chats)) })
                val visible = rows.filter { it.archived == archived && it.title.contains(query, ignoreCase = true) }
                if (visible.isEmpty()) {
                    Text(
                        stringResource(R.string.design103_no_chats),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 16.dp),
                    )
                }
                LazyColumn(Modifier.heightIn(max = 360.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(visible, key = { it.id }) { item ->
                        val rowInteraction = remember { MutableInteractionSource() }
                        Surface(
                            onClick = { scope.launch {
                                if (item.archived) repo.setArchived(item.id, false)
                                onSelect(item.id)
                            } },
                            interactionSource = rowInteraction,
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier.animateItem().fillMaxWidth().pressScale(rowInteraction, pressedScale = 0.99f),
                        ) {
                            Column(Modifier.padding(start = 16.dp, end = 8.dp, top = 10.dp, bottom = 4.dp)) {
                                Text(
                                    item.title.ifBlank { stringResource(R.string.ai_new_conversation) },
                                    style = MaterialTheme.typography.bodyLarge,
                                    maxLines = 2,
                                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                                )
                                Row {
                                    TextButton(onClick = { deleting = false; editing = item }, modifier = Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.ai_edit_chat)) }
                                    TextButton(onClick = { scope.launch {
                                        repo.setArchived(item.id, !item.archived)
                                        if (!item.archived) onRemoved(item.id)
                                    } }, modifier = Modifier.heightIn(min = 48.dp)) { Text(stringResource(if (item.archived) R.string.ai_restore_chat else R.string.ai_archive_chat)) }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onNew) { Text(stringResource(R.string.ai_new_conversation)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } })
}
