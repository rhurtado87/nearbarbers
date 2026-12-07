package com.nearbarbers.app.presentation.messages

import androidx.compose.foundation.background
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.nearbarbers.app.core.localization.LocalAppLanguage
import com.nearbarbers.app.domain.language.AppLanguage

data class MessageNavigation(val open: () -> Unit, val hasUnread: Boolean, val inboxError: Boolean)
val LocalMessageNavigation = staticCompositionLocalOf<MessageNavigation?> { null }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MessagesScreen(viewModel: MessagesViewModel, onBack: () -> Unit) {
    val state by viewModel.uiState.collectAsState()
    val spanish = LocalAppLanguage.current == AppLanguage.SPANISH
    var draft by remember(state.openId) { mutableStateOf("") }
    DisposableEffect(Unit) { onDispose { viewModel.close() } }
    BackHandler(enabled = state.openId != null) { viewModel.close() }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (spanish) "Mensajes" else "Messages") },
                navigationIcon = {
                    IconButton(onClick = {
                        if (state.openId != null) viewModel.close() else onBack()
                    }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = if (spanish) "Volver" else "Back") }
                }
            )
        },
        containerColor = Color(0xFF121212)
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            state.error?.let { Text(it, color = Color(0xFFFF8A80)) }
            if (state.inboxError) {
                TextButton(onClick = viewModel::retryInbox) { Text(if (spanish) "Reintentar" else "Retry") }
            }
            if (state.loading) {
                CircularProgressIndicator()
            } else if (state.openId == null) {
                if (state.conversations.isEmpty() && !state.inboxError) {
                    Text(if (spanish) "Aún no hay conversaciones." else "No conversations yet.", color = Color.LightGray)
                }
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(state.conversations, key = { it.id }) { conversation ->
                        Card(onClick = { viewModel.open(conversation.id) }, modifier = Modifier.fillMaxWidth()) {
                            Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(conversation.name, fontWeight = FontWeight.Bold)
                                    Text(conversation.lastMessage, maxLines = 1)
                                }
                                if (conversation.unread) Box(Modifier.size(10.dp).background(Color.Red, CircleShape))
                            }
                        }
                    }
                }
            } else {
                LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(state.messages, key = { it.id }) { message ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = if (message.mine) Arrangement.End else Arrangement.Start) {
                            Surface(color = if (message.mine) Color(0xFF2D5016) else Color(0xFF333333), shape = MaterialTheme.shapes.medium) {
                                Text(message.text, modifier = Modifier.padding(12.dp), color = Color.White)
                            }
                        }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = draft, onValueChange = { draft = it }, modifier = Modifier.weight(1f),
                        label = { Text(if (spanish) "Mensaje" else "Message") },
                        enabled = !state.busy
                    )
                    TextButton(enabled = !state.busy && draft.isNotBlank(), onClick = {
                        val sent = draft
                        viewModel.send(sent) { if (draft == sent) draft = "" }
                    }) { Text(if (spanish) "Enviar" else "Send") }
                }
            }
        }
    }
}
