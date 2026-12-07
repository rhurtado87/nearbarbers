package com.nearbarbers.app.presentation.messages

import android.util.Log
import androidx.lifecycle.ViewModel
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.MetadataChanges
import com.google.firebase.functions.FirebaseFunctions
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update

data class Conversation(val id: String, val name: String, val lastMessage: String, val lastMessageId: String, val unread: Boolean)
data class ChatMessage(val id: String, val text: String, val mine: Boolean)
data class MessagesState(
    val conversations: List<Conversation> = emptyList(),
    val messages: List<ChatMessage> = emptyList(),
    val openId: String? = null,
    val loading: Boolean = true,
    val busy: Boolean = false,
    val inboxError: Boolean = false,
    val error: String? = null
)

@HiltViewModel
class MessagesViewModel @Inject constructor(
    private val auth: FirebaseAuth,
    private val db: FirebaseFirestore
) : ViewModel() {
    private val functions = FirebaseFunctions.getInstance()
    private val state = MutableStateFlow(MessagesState())
    val uiState: StateFlow<MessagesState> = state
    private var profileListener: ListenerRegistration? = null
    private var inboxListener: ListenerRegistration? = null
    private var messageListener: ListenerRegistration? = null
    private var currentUid: String? = null
    private var currentRole: String? = null
    private var conversationVersion = 0
    private var serverMessagesLoaded = false
    private var readPending: String? = null
    private val authListener = FirebaseAuth.AuthStateListener { firebase ->
        val uid = firebase.currentUser?.uid
        if (uid != currentUid || (uid != null && profileListener == null)) {
            currentUid = uid
            currentRole = null
            profileListener?.remove()
            inboxListener?.remove()
            inboxListener = null
            messageListener?.remove()
            messageListener = null
            conversationVersion++
            serverMessagesLoaded = false
            readPending = null
            state.value = MessagesState(loading = uid != null)
            profileListener = if (uid == null) null else listenProfile(uid)
        }
    }

    init { auth.addAuthStateListener(authListener) }

    private fun listenProfile(uid: String): ListenerRegistration =
        db.collection("users").document(uid).addSnapshotListener(MetadataChanges.INCLUDE) { snapshot, error ->
            if (uid != currentUid) return@addSnapshotListener
            if (error != null) {
                Log.e("Messages", "Profile load failed", error)
                currentRole = null
                inboxListener?.remove()
                inboxListener = null
                messageListener?.remove()
                messageListener = null
                conversationVersion++
                state.value = MessagesState(loading = false, inboxError = true, error = "Could not verify your account.")
                return@addSnapshotListener
            }
            if (snapshot == null || snapshot.metadata.isFromCache) return@addSnapshotListener
            val role = snapshot.getString("role")
            if (role != "CLIENT" && role != "BARBER") {
                currentRole = null
                inboxListener?.remove()
                inboxListener = null
                messageListener?.remove()
                messageListener = null
                conversationVersion++
                state.value = MessagesState(loading = false, inboxError = true, error = "A client or barber account is required.")
            } else if (role != currentRole || inboxListener == null) {
                currentRole = role
                inboxListener?.remove()
                messageListener?.remove()
                messageListener = null
                conversationVersion++
                state.value = MessagesState()
                inboxListener = listenInbox(uid, role)
            }
        }

    private fun listenInbox(uid: String, role: String): ListenerRegistration =
        db.collection("directChats").whereEqualTo(if (role == "CLIENT") "clientId" else "barberId", uid)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.e("Messages", "Inbox failed", error)
                    messageListener?.remove()
                    messageListener = null
                    conversationVersion++
                    state.value = MessagesState(loading = false, inboxError = true, error = "Could not load messages. Check your connection.")
                    return@addSnapshotListener
                }
                if (snapshot == null || uid != currentUid) return@addSnapshotListener
                try {
                    val conversations = snapshot.documents.map { doc ->
                        val participants = requireNotNull(doc.get("participants") as? List<*>)
                        val other = participants.filterIsInstance<String>().single { it != uid }
                        val names = requireNotNull(doc.get("names") as? Map<*, *>)
                        val unread = requireNotNull(doc.get("unread") as? Map<*, *>)
                        Conversation(doc.id, requireNotNull(names[other] as? String),
                            requireNotNull(doc.getString("lastMessage")), requireNotNull(doc.getString("lastMessageId")),
                            requireNotNull(unread[uid] as? Boolean))
                    }.sortedByDescending { doc -> snapshot.documents.find { it.id == doc.id }?.getTimestamp("updatedAt")?.toDate()?.time ?: 0L }
                    state.update { it.copy(conversations = conversations, loading = false, inboxError = false) }
                    maybeMarkRead()
                } catch (error: IllegalArgumentException) {
                    Log.e("Messages", "Invalid conversation", error)
                    state.update { it.copy(loading = false, inboxError = true, error = "Invalid conversation data.") }
                } catch (error: NoSuchElementException) {
                    Log.e("Messages", "Invalid participants", error)
                    state.update { it.copy(loading = false, inboxError = true, error = "Invalid conversation data.") }
                }
            }

    fun open(id: String) {
        messageListener?.remove()
        conversationVersion++
        serverMessagesLoaded = false
        state.update { it.copy(openId = id, messages = emptyList(), error = null) }
        val uid = currentUid ?: return
        messageListener = db.collection("directChats").document(id).collection("messages")
            .orderBy("createdAt").addSnapshotListener(MetadataChanges.INCLUDE) { snapshot, error ->
                if (state.value.openId != id || uid != currentUid) return@addSnapshotListener
                if (error != null) {
                    Log.e("Messages", "Messages failed", error)
                    state.update { it.copy(error = "Could not load this conversation.") }
                    return@addSnapshotListener
                }
                if (snapshot == null) return@addSnapshotListener
                try {
                    val messages = snapshot.documents.map {
                        ChatMessage(it.id, requireNotNull(it.getString("text")), requireNotNull(it.getString("senderId")) == uid)
                    }
                    state.update { it.copy(messages = messages) }
                    if (!snapshot.metadata.isFromCache) {
                        serverMessagesLoaded = true
                        maybeMarkRead()
                    }
                } catch (error: IllegalArgumentException) {
                    Log.e("Messages", "Invalid message", error)
                    state.update { it.copy(error = "Invalid message data.") }
                }
            }
    }

    fun close() {
        messageListener?.remove()
        messageListener = null
        conversationVersion++
        serverMessagesLoaded = false
        state.update {
            it.copy(openId = null, messages = emptyList(), error = if (it.inboxError) it.error else null)
        }
    }

    fun retryInbox() {
        val uid = currentUid ?: return
        inboxListener?.remove()
        state.update { it.copy(loading = true, inboxError = false, error = null) }
        val role = currentRole
        if (role == null) {
            profileListener?.remove()
            profileListener = listenProfile(uid)
        } else {
            inboxListener = listenInbox(uid, role)
        }
    }

    fun start(barberId: String, onStarted: () -> Unit) {
        val version = conversationVersion
        call(mapOf("operation" to "start", "barberId" to barberId)) { id ->
            if (version == conversationVersion) {
                open(id)
                onStarted()
            }
        }
    }

    fun send(text: String, onSent: () -> Unit) {
        val id = state.value.openId ?: return
        if (text.isBlank() || text.length > 1000) {
            state.update { it.copy(error = "Enter a message of up to 1000 characters.") }
            return
        }
        call(mapOf("operation" to "send", "id" to id, "text" to text)) {
            if (state.value.openId == id) onSent()
        }
    }

    private fun maybeMarkRead() {
        if (!serverMessagesLoaded || readPending != null) return
        val current = state.value
        val conversation = current.conversations.find { it.id == current.openId && it.unread } ?: return
        if (current.messages.none { it.id == conversation.lastMessageId }) return
        markRead(conversation)
    }

    private fun markRead(conversation: Conversation) {
        readPending = conversation.lastMessageId
        functions.getHttpsCallable("messaging")
            .call(mapOf("operation" to "read", "id" to conversation.id, "lastMessageId" to conversation.lastMessageId))
            .addOnSuccessListener {
                readPending = null
                if (state.value.conversations.any { item ->
                        item.id == state.value.openId && item.unread && item.lastMessageId != conversation.lastMessageId
                    }) maybeMarkRead()
            }
            .addOnFailureListener {
                readPending = null
                Log.e("Messages", "Mark read failed", it)
                state.update { current -> current.copy(error = "Could not mark messages as read.") }
            }
    }

    private fun call(data: Map<String, Any>, onSuccess: (String) -> Unit) {
        if (state.value.busy) return
        val uid = currentUid
        if (uid == null) {
            state.update { it.copy(error = "Sign in to use messages.") }
            return
        }
        state.update { it.copy(busy = true, error = null) }
        functions.getHttpsCallable("messaging").call(data)
            .addOnSuccessListener { result ->
                if (uid != currentUid) return@addOnSuccessListener
                val id = (result.data as? Map<*, *>)?.get("id") as? String
                if (id == null) {
                    state.update { it.copy(busy = false, error = "Invalid server response.") }
                } else {
                    state.update { it.copy(busy = false) }
                    onSuccess(id)
                }
            }
            .addOnFailureListener {
                if (uid != currentUid) return@addOnFailureListener
                Log.e("Messages", "Message operation failed", it)
                state.update { current -> current.copy(busy = false, error = it.localizedMessage ?: "Message operation failed.") }
            }
    }

    override fun onCleared() {
        auth.removeAuthStateListener(authListener)
        profileListener?.remove()
        inboxListener?.remove()
        messageListener?.remove()
    }
}
