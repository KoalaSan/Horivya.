package com.horivya.app.ui.ai

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Unarchive
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.horivya.app.R
import com.horivya.app.data.db.AiConversationEntity
import com.horivya.app.data.repo.AiConversationRepository
import com.horivya.app.ui.common.IconMedallion
import com.horivya.app.ui.common.currentLocale
import com.horivya.app.ui.common.pressScale
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import kotlinx.coroutines.launch

/**
 * Conversation picker (1.0.9 redesign): a compact tonal dialog
 * (surfaceContainerHigh) with search and the archived filter on one calm
 * header, then rows with a tonal medallion, readable title, last-updated date
 * and edit/archive as icon buttons instead of loose text actions.
 */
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
        AlertDialog(
            onDismissRequest = { editing = null },
            shape = MaterialTheme.shapes.extraLarge,
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            titleContentColor = MaterialTheme.colorScheme.onSurface,
            textContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            title = { Text(stringResource(if (deleting) R.string.ai_delete_chat else R.string.ai_edit_chat)) },
            text = {
                if (deleting) Text(row.title, color = MaterialTheme.colorScheme.onSurface) else Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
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
            dismissButton = { TextButton(onClick = { editing = null }) { Text(stringResource(R.string.action_cancel)) } },
        )
        return
    }
    val visible = rows.filter { it.archived == archived && it.title.contains(query, ignoreCase = true) }
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = MaterialTheme.shapes.extraLarge,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        titleContentColor = MaterialTheme.colorScheme.onSurface,
        textContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        title = { Text(stringResource(R.string.ai_conversations)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        query, { query = it },
                        singleLine = true,
                        placeholder = { Text(stringResource(R.string.ai_chat_search)) },
                        leadingIcon = {
                            Icon(
                                Icons.Filled.Search, contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp),
                            )
                        },
                        shape = MaterialTheme.shapes.large,
                        modifier = Modifier.weight(1f),
                    )
                    val archivedInteraction = remember { MutableInteractionSource() }
                    FilterChip(
                        selected = archived,
                        onClick = { archived = !archived },
                        interactionSource = archivedInteraction,
                        modifier = Modifier.heightIn(min = 48.dp).pressScale(archivedInteraction),
                        label = { Text(stringResource(R.string.ai_archived_chats)) },
                    )
                }
                if (visible.isEmpty()) {
                    Text(
                        stringResource(R.string.design103_no_chats),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 12.dp),
                    )
                }
                LazyColumn(Modifier.heightIn(max = 320.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    itemsIndexed(visible, key = { _, item -> item.id }) { index, item ->
                        val rowInteraction = remember { MutableInteractionSource() }
                        Surface(
                            onClick = { scope.launch {
                                if (item.archived) repo.setArchived(item.id, false)
                                onSelect(item.id)
                            } },
                            interactionSource = rowInteraction,
                            shape = MaterialTheme.shapes.large,
                            color = MaterialTheme.colorScheme.surfaceContainerHighest,
                            modifier = Modifier.animateItem().fillMaxWidth().pressScale(rowInteraction, pressedScale = 0.99f),
                        ) {
                            Row(
                                Modifier.padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                IconMedallion(
                                    Icons.AutoMirrored.Filled.Chat,
                                    toneIndex = index,
                                    size = 40.dp,
                                    iconSize = 20.dp,
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        item.title.ifBlank { stringResource(R.string.ai_new_conversation) },
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    if (item.updatedAt > 0) {
                                        Text(
                                            DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)
                                                .withLocale(currentLocale())
                                                .format(Instant.ofEpochMilli(item.updatedAt).atZone(ZoneId.systemDefault())),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = { deleting = false; editing = item },
                                    modifier = Modifier.size(44.dp),
                                ) {
                                    Icon(
                                        Icons.Filled.Edit,
                                        contentDescription = stringResource(R.string.ai_edit_chat),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                                IconButton(
                                    onClick = { scope.launch {
                                        repo.setArchived(item.id, !item.archived)
                                        if (!item.archived) onRemoved(item.id)
                                    } },
                                    modifier = Modifier.size(44.dp),
                                ) {
                                    Icon(
                                        if (item.archived) Icons.Filled.Unarchive else Icons.Filled.Archive,
                                        contentDescription = stringResource(
                                            if (item.archived) R.string.ai_restore_chat else R.string.ai_archive_chat,
                                        ),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onNew) { Text(stringResource(R.string.ai_new_conversation)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } },
    )
}
