package com.project.saaya.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.project.saaya.data.repository.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun IncidentChatScreen(id: String, userId: String, repository: IncidentChatRepository, onBack: () -> Unit,
                       onEvidence: () -> Unit = {}, onReports: () -> Unit = {}) {
    var messages by remember(id, userId) { mutableStateOf(emptyList<IncidentMessage>()) }
    var draft by remember(id, userId) { mutableStateOf("") }
    var connected by remember(id, userId) { mutableStateOf(false) }
    var readOnly by remember(id, userId) { mutableStateOf(false) }
    var sending by remember(id, userId) { mutableStateOf(false) }
    var denied by remember(id, userId) { mutableStateOf(false) }
    var status by remember(id, userId) { mutableStateOf("Loading chat…") }
    var error by remember(id, userId) { mutableStateOf<String?>(null) }
    var olderLoading by remember(id, userId) { mutableStateOf(false) }
    var hasOlder by remember(id, userId) { mutableStateOf(true) }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val scope = rememberCoroutineScope()
    LaunchedEffect(id, userId, repository, lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (!denied) {
                try {
                    repository.connect(id, messages.lastOrNull()?.id).collect { frame ->
                        when (frame.type) {
                            "denied" -> { denied = true; messages = emptyList(); draft = ""; status = "Chat is unavailable for this account." }
                            "history", "messages" -> {
                                connected = true; readOnly = frame.readOnly
                                status = if (readOnly) "Incident ended · Read-only" else "Connected"
                                messages = mergeChatMessages(messages, frame.messages.orEmpty(), id)
                                if (frame.type == "history") hasOlder = frame.messages.orEmpty().size == 100
                            }
                            "sent" -> { sending = false; draft = ""; error = null }
                            "error" -> { sending = false; error = frame.detail; if (frame.readOnly) readOnly = true }
                        }
                    }
                } catch (cancelled: CancellationException) { throw cancelled }
                catch (_: Exception) { error = "Could not connect to chat." }
                finally { connected = false; if (sending) error = "Delivery uncertain. Check history before sending again."; sending = false }
                if (!denied) { status = "Connection lost · Reconnecting…"; delay(3000) }
            }
        }
    }
    Column(Modifier.fillMaxSize().imePadding().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        TextButton(onClick = onBack) { Text("Back") }
        Text("Incident chat", style = MaterialTheme.typography.headlineSmall)
        TextButton(onClick = onEvidence) { Text("Emergency evidence") }
        TextButton(onClick = onReports) { Text("Incident Reports") }
        Text(status)
        error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        if (!connected && !denied) LinearProgressIndicator(Modifier.fillMaxWidth())
        if (messages.isEmpty() && connected) Text("No messages yet.")
        if (messages.isNotEmpty() && hasOlder && !denied) TextButton(enabled = !olderLoading, onClick = {
            olderLoading = true
            scope.launch {
                try {
                    val page = repository.older(id, messages.first().id)
                    messages = mergeChatMessages(messages, page.messages, id)
                    hasOlder = page.nextBefore != null
                } catch (cancelled: CancellationException) { throw cancelled }
                catch (_: Exception) { error = "Could not load older messages." }
                finally { olderLoading = false }
            }
        }) { Text(if (olderLoading) "Loading…" else "Load older messages") }
        val list = androidx.compose.foundation.lazy.rememberLazyListState()
        LaunchedEffect(messages.lastOrNull()?.id) { if (messages.isNotEmpty()) list.animateScrollToItem(messages.lastIndex) }
        LazyColumn(Modifier.weight(1f), state = list, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            items(messages, key = { it.id }) { message ->
                Card(Modifier.fillMaxWidth()) { Column(Modifier.padding(12.dp)) {
                    Text(if (message.senderId == userId) "You" else "Trusted participant", style = MaterialTheme.typography.labelMedium)
                    Text(message.text)
                    Text(message.createdAt, style = MaterialTheme.typography.labelSmall)
                } }
            }
        }
        if (readOnly) Text("This incident has ended. You can view its chat history.")
        if (!readOnly && !denied) {
            OutlinedTextField(value = draft, onValueChange = { if (it.length <= 2000) draft = it },
                enabled = !sending, label = { Text("Message") }, modifier = Modifier.fillMaxWidth(), maxLines = 4)
            Button(enabled = connected && !sending && draft.isNotBlank(), onClick = {
                sending = repository.send(draft)
                if (!sending) error = "Disconnected. Please wait for reconnection."
            }, modifier = Modifier.fillMaxWidth()) { Text(if (sending) "Sending…" else "Send") }
        }
    }
}

