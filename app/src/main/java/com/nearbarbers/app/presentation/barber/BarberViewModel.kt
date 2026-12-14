package com.nearbarbers.app.presentation.barber

import android.util.Log
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.MetadataChanges
import com.google.firebase.firestore.Source
import com.nearbarbers.app.core.base.BaseViewModel
import com.nearbarbers.app.domain.barber.Barber
import com.nearbarbers.app.domain.barber.BarberCareOption
import com.nearbarbers.app.domain.booking.Service
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update

data class BarberListUiState(
    val barbers: List<Barber> = emptyList(),
    val filteredBarbers: List<Barber> = emptyList(),
    val selectedBarber: Barber? = null,
    val searchQuery: String = ""
)

internal fun barberFromDocument(doc: DocumentSnapshot, strictServices: Boolean = false): Barber {
    return barberFromData(doc.id, requireNotNull(doc.data), strictServices)
}

internal fun barberFromData(id: String, data: Map<String, Any>, strictServices: Boolean = false): Barber {
    val name = requireNotNull(data["name"] as? String)
    require(name.isNotBlank())
    val rawServices = data["publicServices"]
    if (rawServices != null && rawServices !is List<*>) {
        if (strictServices) throw IllegalArgumentException("Invalid public services")
        Log.e("BarberProfile", "Invalid public services in profile $id")
    }
    val services = (rawServices as? List<*>)?.mapNotNull { value ->
        try {
            val service = requireNotNull(value as? Map<*, *>)
            val serviceName = requireNotNull(service["name"] as? String)
            val price = requireNotNull(service["price"] as? Number).toDouble()
            val duration = requireNotNull(service["durationMinutes"] as? Number).toInt()
            require(serviceName.isNotBlank() && serviceName.length <= 80 && price.isFinite() &&
                price in 0.0..100000.0 && duration in 1..1440)
            Service(serviceName, price, duration, service["imageUrl"] as? String)
        } catch (error: IllegalArgumentException) {
            if (strictServices) throw error
            Log.e("BarberProfile", "Invalid public service in profile $id", error)
            null
        }
    } ?: emptyList()
    val careOptions = (data["inclusiveCareOptions"] as? List<*>)?.mapNotNull { value ->
        BarberCareOption.entries.find { it.name == value && it !in setOf(BarberCareOption.AT_SHOP, BarberCareOption.WALK_INS) }
    }?.toMutableSet() ?: mutableSetOf()
    if (data["isAtShop"] == true) careOptions.add(BarberCareOption.AT_SHOP)
    if (data["acceptsWalkIns"] == true) careOptions.add(BarberCareOption.WALK_INS)
    return Barber(
        id = id,
        name = name,
        specialty = (data["specialties"] as? List<*>)?.filterIsInstance<String>()?.joinToString(", ") ?: "",
        rating = (data["rating"] as? Number)?.toDouble() ?: 0.0,
        availableSlots = emptyList(),
        services = services,
        city = data["shopCity"] as? String ?: "",
        county = data["shopRegion"] as? String ?: "",
        zipCode = data["shopPostalCode"] as? String ?: "",
        fullAddress = data["shopAddress"] as? String ?: "",
        galleryUrls = (data["portfolioImageUrls"] as? List<*>)?.filterIsInstance<String>() ?: emptyList(),
        profileImageUrl = data["profileImageUrl"] as? String,
        coverImageUrl = data["coverImageUrl"] as? String,
        bio = data["bio"] as? String ?: "",
        isWorkingToday = data["isWorkingToday"] as? Boolean ?: false,
        isTeachingToday = data["isTeachingToday"] as? Boolean ?: false,
        careOptions = careOptions
    )
}

internal fun filterWorkingBarbers(barbers: List<Barber>, query: String): List<Barber> {
    val search = query.trim()
    return barbers.filter { barber ->
        barber.isWorkingToday && (search.isEmpty() ||
            listOf(barber.name, barber.specialty, barber.city, barber.county, barber.zipCode, barber.fullAddress)
                .any { it.contains(search, ignoreCase = true) })
    }.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.name })
}

@HiltViewModel
class BarberViewModel @Inject constructor(
    private val firestore: FirebaseFirestore
) : BaseViewModel() {

    private val _uiState = MutableStateFlow(BarberListUiState())
    val uiState: StateFlow<BarberListUiState> = _uiState
    private var listener: com.google.firebase.firestore.ListenerRegistration? = null

    init {
        loadBarbers()
    }

    fun loadBarbers() {
        setLoading(true)
        clearError()
        listener?.remove()
        listener = null
        val query = firestore.collection("barbers").whereEqualTo("isWorkingToday", true)
        query.get(Source.SERVER)
            .addOnSuccessListener { result ->
                if (!updateBarbers(result.documents)) return@addOnSuccessListener
                var serverSnapshotSeen = false
                listener = query.addSnapshotListener(MetadataChanges.INCLUDE) { snapshot, error ->
                    if (error != null) {
                        Log.e("BarberList", "Could not listen for working barbers", error)
                        setError("Could not update barbers. Check your connection and retry.")
                    } else if (snapshot != null) {
                        if (snapshot.metadata.isFromCache) {
                            if (serverSnapshotSeen) setError("Connection lost. Refresh to see working barbers.")
                        } else if (!snapshot.metadata.hasPendingWrites()) {
                            serverSnapshotSeen = true
                            if (updateBarbers(snapshot.documents)) clearError()
                        }
                    }
                }
            }
            .addOnFailureListener { error ->
                Log.e("BarberList", "Failed to load working barbers", error)
                setLoading(false)
                setError("Could not load working barbers. Check your connection and retry.")
            }
    }

    private fun updateBarbers(documents: List<DocumentSnapshot>): Boolean {
        return try {
            val barbers = documents.map(::barberFromDocument)
            _uiState.update { current ->
                current.copy(barbers = barbers, filteredBarbers = filterWorkingBarbers(barbers, current.searchQuery))
            }
            setLoading(false)
            true
        } catch (error: IllegalArgumentException) {
            Log.e("BarberList", "Invalid public barber profile", error)
            setError("Could not read barber profiles.")
            setLoading(false)
            false
        }
    }

    fun selectBarber(barber: Barber) {
        _uiState.update { it.copy(selectedBarber = barber) }
    }

    fun retryLoadBarbers() {
        loadBarbers()
    }

    fun onSearchQueryChange(query: String) {
        _uiState.update { current ->
            current.copy(
                searchQuery = query,
                filteredBarbers = filterWorkingBarbers(current.barbers, query)
            )
        }
    }

    override fun onCleared() {
        listener?.remove()
        super.onCleared()
    }
}