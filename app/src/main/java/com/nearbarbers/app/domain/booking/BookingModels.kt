package com.nearbarbers.app.domain.booking

import android.os.Parcelable
import kotlinx.parcelize.Parcelize
import java.time.LocalDate
import java.time.LocalTime

data class Booking(
    val id: String = "",
    val barberId: String,
    val date: LocalDate,
    val time: LocalTime,
    val service: String,
    val price: Double,
    val tipAmount: Double,
    val totalAmount: Double,
    val status: BookingStatus = BookingStatus.PENDING
)

enum class BookingStatus {
    PENDING, CONFIRMED, COMPLETED, CANCELLED
}

@Parcelize
data class Service(
    val name: String,
    val price: Double,
    val durationMinutes: Int,
    val imageUrl: String? = null
) : Parcelable
