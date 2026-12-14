package com.nearbarbers.app.presentation.favorites

import android.util.Log
import androidx.lifecycle.ViewModel
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentChange
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.MetadataChanges
import com.google.firebase.firestore.Source
import com.google.firebase.messaging.FirebaseMessaging
import com.nearbarbers.app.domain.barber.Barber
import com.nearbarbers.app.presentation.barber.barberFromDocument
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update

enum class FavoriteKind { BARBER, TEACHER }

data class Favorite(
    val id: String,
    val providerId: String,
    val kind: FavoriteKind,
    val alertsEnabled: Boolean,
    val barber: Barber? = null,
    val profileError: Boolean = false
)

data class FavoritesState(
    val loaded: Boolean = false,
    val error: Boolean = false,
    val favorites: List<Favorite> = emptyList(),
    val busy: Set<String> = emptySet()
)

sealed interface FavoriteEvent {
    data class Alert(val name: String) : FavoriteEvent
    data object Saved : FavoriteEvent
    data object Error : FavoriteEvent
}

@HiltViewModel
class FavoritesViewModel @Inject constructor(
    private val auth: FirebaseAuth,
    private val db: FirebaseFirestore
) : ViewModel() {
    private val mutableState = MutableStateFlow(FavoritesState())
    val state: StateFlow<FavoritesState> = mutableState
    private val eventChannel = MutableSharedFlow<FavoriteEvent>(extraBufferCapacity = 32)
    val events = eventChannel
    private var uid: String? = null
    private var favoritesListener: ListenerRegistration? = null
    private var alertsListener: ListenerRegistration? = null
    private val profileListeners = mutableMapOf<String, ListenerRegistration>()

    fun activate(isClient: Boolean) {
        val next = if (isClient) auth.currentUser?.uid else null
        if (next == uid && (next == null || favoritesListener != null)) return
        stop()
        uid = next
        if (next == null) return
        val query = db.collection("favorites").whereEqualTo("clientId", next)
        var serverSeen = false
        query.get(Source.SERVER).addOnFailureListener { error ->
            if (uid == next && !serverSeen) {
                Log.e("Favorites", "Could not load favorites", error)
                mutableState.update { it.copy(error = true, loaded = false) }
            }
        }
        favoritesListener = query.addSnapshotListener(MetadataChanges.INCLUDE) { snapshot, error ->
            if (uid != next) return@addSnapshotListener
            if (error != null) {
                Log.e("Favorites", "Could not load favorites", error)
                mutableState.update { it.copy(error = true, loaded = false) }
            } else if (snapshot != null && !snapshot.metadata.isFromCache && !snapshot.metadata.hasPendingWrites()) {
                serverSeen = true
                try {
                    val favorites = snapshot.documents.map { doc ->
                        val provider = requireNotNull(doc.getString("providerId"))
                        val kind = FavoriteKind.valueOf(requireNotNull(doc.getString("kind")))
                        val enabled = requireNotNull(doc.getBoolean("alertsEnabled"))
                        val old = mutableState.value.favorites.find { it.id == doc.id }
                        Favorite(doc.id, provider, kind, enabled, old?.barber, old?.profileError ?: false)
                    }
                    mutableState.update { it.copy(loaded = true, error = false, favorites = favorites) }
                    syncProfiles(next, favorites)
                } catch (error: IllegalArgumentException) {
                    Log.e("Favorites", "Invalid favorite", error)
                    mutableState.update { it.copy(error = true, loaded = false) }
                }
            }
        }
        var initialized = false
        alertsListener = db.collection("users").document(next).collection("favoriteAlerts")
            .orderBy("createdAt", com.google.firebase.firestore.Query.Direction.DESCENDING).limit(30)
            .addSnapshotListener(MetadataChanges.INCLUDE) { snapshot, error ->
                if (uid != next) return@addSnapshotListener
                if (error != null) {
                    Log.e("Favorites", "Could not listen for alerts", error)
                    eventChannel.tryEmit(FavoriteEvent.Error)
                } else if (snapshot != null && !snapshot.metadata.isFromCache) {
                    if (initialized) snapshot.documentChanges.filter { it.type == DocumentChange.Type.ADDED }.forEach { change ->
                        val favoriteId = change.document.getString("favoriteId")
                        val name = change.document.getString("providerName")
                        if (favoriteId != null && !name.isNullOrBlank()) {
                            db.collection("favorites").document(favoriteId).get(Source.SERVER)
                                .addOnSuccessListener { favorite ->
                                    if (uid == next && favorite.getString("clientId") == next &&
                                        favorite.getBoolean("alertsEnabled") == true) {
                                        eventChannel.tryEmit(FavoriteEvent.Alert(name))
                                    }
                                }.addOnFailureListener { failure ->
                                    Log.e("Favorites", "Could not verify alert preference", failure)
                                    if (uid == next) eventChannel.tryEmit(FavoriteEvent.Error)
                                }
                        }
                    }
                    initialized = true
                }
            }
        FirebaseMessaging.getInstance().token.addOnSuccessListener { token ->
            if (uid == next) registerFavoriteDevice(next, token) { error ->
                Log.e("Favorites", "Could not register notification device", error)
                eventChannel.tryEmit(FavoriteEvent.Error)
            }
        }.addOnFailureListener { error ->
            Log.e("Favorites", "Could not obtain notification token", error)
            eventChannel.tryEmit(FavoriteEvent.Error)
        }
    }

    private fun syncProfiles(clientId: String, favorites: List<Favorite>) {
        val ids = favorites.map { it.providerId }.toSet()
        (profileListeners.keys - ids).forEach { profileListeners.remove(it)?.remove() }
        ids.filterNot { it in profileListeners }.forEach { providerId ->
            profileListeners[providerId] = db.collection("barbers").document(providerId).addSnapshotListener(MetadataChanges.INCLUDE) { doc, error ->
                if (uid != clientId) return@addSnapshotListener
                if (error != null) {
                    Log.e("Favorites", "Could not load favorite profile", error)
                    mutableState.update { state ->
                        state.copy(favorites = state.favorites.map {
                            if (it.providerId == providerId) it.copy(profileError = true) else it
                        })
                    }
                } else if (doc != null && !doc.metadata.isFromCache) {
                    try {
                        val barber = if (doc.exists()) barberFromDocument(doc) else null
                        mutableState.update { state ->
                            state.copy(favorites = state.favorites.map {
                                if (it.providerId == providerId) it.copy(barber = barber, profileError = false) else it
                            })
                        }
                    } catch (error: IllegalArgumentException) {
                        Log.e("Favorites", "Invalid favorite profile", error)
                        mutableState.update { state ->
                            state.copy(favorites = state.favorites.map {
                                if (it.providerId == providerId) it.copy(profileError = true) else it
                            })
                        }
                    }
                }
            }
        }
    }

    fun toggle(providerId: String, kind: FavoriteKind) {
        val clientId = uid ?: return
        if (!state.value.loaded) return
        val id = "${clientId}_${kind.name}_$providerId"
        if (id in state.value.busy) return
        val ref = db.collection("favorites").document(id)
        val exists = state.value.favorites.any { it.id == id }
        mutableState.update { it.copy(busy = it.busy + id) }
        val task = if (exists) ref.delete() else ref.set(mapOf(
            "clientId" to clientId, "providerId" to providerId, "kind" to kind.name, "alertsEnabled" to true
        ))
        task.addOnSuccessListener {
            if (uid == clientId && !exists) eventChannel.tryEmit(FavoriteEvent.Saved)
        }.addOnFailureListener { error ->
            Log.e("Favorites", "Could not update favorite", error)
            if (uid == clientId) eventChannel.tryEmit(FavoriteEvent.Error)
        }.addOnCompleteListener {
            if (uid == clientId) mutableState.update { state -> state.copy(busy = state.busy - id) }
        }
    }

    fun isBusy(providerId: String, kind: FavoriteKind): Boolean =
        uid?.let { "${it}_${kind.name}_$providerId" in state.value.busy } == true

    fun setAlerts(favorite: Favorite, enabled: Boolean) {
        val clientId = uid ?: return
        if (favorite.id in state.value.busy) return
        mutableState.update { it.copy(busy = it.busy + favorite.id) }
        db.collection("favorites").document(favorite.id).update("alertsEnabled", enabled)
            .addOnFailureListener { error ->
                Log.e("Favorites", "Could not update alert preference", error)
                if (uid == clientId) eventChannel.tryEmit(FavoriteEvent.Error)
            }.addOnCompleteListener {
                if (uid == clientId) mutableState.update { state -> state.copy(busy = state.busy - favorite.id) }
            }
    }

    fun retry() {
        stop()
        activate(true)
    }

    private fun stop() {
        favoritesListener?.remove()
        alertsListener?.remove()
        profileListeners.values.forEach { it.remove() }
        profileListeners.clear()
        favoritesListener = null
        alertsListener = null
        uid = null
        mutableState.value = FavoritesState()
    }

    override fun onCleared() {
        stop()
    }
}
