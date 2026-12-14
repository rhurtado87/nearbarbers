package com.nearbarbers.app.presentation.booking

import android.util.Log
import androidx.lifecycle.ViewModel
import com.google.firebase.functions.FirebaseFunctions
import com.nearbarbers.app.domain.booking.Service
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import java.time.LocalDate
import java.time.ZoneId

data class BookingState(
    val loading: Boolean = false,
    val error: String? = null,
    val name: String = "",
    val zone: String? = null,
    val services: List<Service> = emptyList(),
    val selectedService: Int? = null,
    val date: LocalDate? = null,
    val slots: List<Long> = emptyList(),
    val selectedSlot: Long? = null,
    val requested: Boolean = false
)

@HiltViewModel
class BookingViewModel @Inject constructor() : ViewModel() {
    private val mutableState = MutableStateFlow(BookingState())
    val state: StateFlow<BookingState> = mutableState
    private val callable = FirebaseFunctions.getInstance().getHttpsCallable("booking")
    private var barberId = ""
    private var version = 0

    fun load(id: String) {
        barberId = id
        val current = ++version
        mutableState.value = BookingState(loading = true)
        callable.call(mapOf("operation" to "getOptions", "barberId" to id))
            .addOnSuccessListener { result ->
                if (current != version) return@addOnSuccessListener
                try {
                    val data = requireNotNull(result.data as? Map<*, *>)
                    val schedule = data["schedule"] as? Map<*, *>
                    val zone = schedule?.get("timeZone") as? String
                    if (zone != null) ZoneId.of(zone)
                    val services = requireNotNull(data["services"] as? List<*>).map { entry ->
                        val service = requireNotNull(entry as? Map<*, *>)
                        Service(
                            name = requireNotNull(service["name"] as? String),
                            price = requireNotNull(service["price"] as? Number).toDouble(),
                            durationMinutes = requireNotNull(service["durationMinutes"] as? Number).toInt()
                        )
                    }
                    mutableState.update { it.copy(loading = false, name = requireNotNull(data["name"] as? String), zone = zone, services = services) }
                } catch (error: IllegalArgumentException) {
                    Log.e("Booking", "Invalid booking options", error)
                    mutableState.update { it.copy(loading = false, error = "Invalid booking information.") }
                } catch (error: java.time.DateTimeException) {
                    Log.e("Booking", "Invalid booking time zone", error)
                    mutableState.update { it.copy(loading = false, error = "Invalid booking time zone.") }
                }
            }
            .addOnFailureListener { if (current == version) fail(it) }
    }

    fun selectService(index: Int) {
        mutableState.update { it.copy(selectedService = index, date = null, slots = emptyList(), selectedSlot = null, error = null) }
        version++
    }

    fun selectDate(date: LocalDate) {
        val duration = mutableState.value.selectedService?.let { mutableState.value.services.getOrNull(it)?.durationMinutes } ?: return
        val current = ++version
        mutableState.update { it.copy(date = date, slots = emptyList(), selectedSlot = null, loading = true, error = null) }
        callable.call(mapOf("operation" to "getSlots", "barberId" to barberId, "date" to date.toString(), "durationMinutes" to duration))
            .addOnSuccessListener { result ->
                if (current != version) return@addOnSuccessListener
                try {
                    val data = requireNotNull(result.data as? Map<*, *>)
                    val slots = requireNotNull(data["slots"] as? List<*>).map { requireNotNull(it as? Number).toLong() }
                    mutableState.update { it.copy(loading = false, slots = slots) }
                } catch (error: IllegalArgumentException) {
                    Log.e("Booking", "Invalid available times", error)
                    mutableState.update { it.copy(loading = false, error = "Invalid available times.") }
                }
            }
            .addOnFailureListener { if (current == version) fail(it) }
    }

    fun selectSlot(slot: Long) { mutableState.update { it.copy(selectedSlot = slot) } }

    fun request() {
        val currentState = mutableState.value
        val index = currentState.selectedService ?: return
        val service = currentState.services.getOrNull(index) ?: return
        val slot = currentState.selectedSlot ?: return
        if (currentState.loading) return
        mutableState.update { it.copy(loading = true, error = null) }
        callable.call(mapOf(
            "operation" to "request", "barberId" to barberId, "serviceIndex" to index,
            "startsAt" to slot, "service" to mapOf("name" to service.name, "price" to service.price, "durationMinutes" to service.durationMinutes)
        )).addOnSuccessListener { mutableState.update { it.copy(loading = false, requested = true) } }
            .addOnFailureListener { fail(it) }
    }

    private fun fail(error: Exception) {
        Log.e("Booking", "Booking operation failed", error)
        mutableState.update { it.copy(loading = false, error = error.localizedMessage ?: "Booking failed. Please try again.") }
    }
}
