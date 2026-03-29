package com.nearbarbers.app.domain.barber

import com.nearbarbers.app.domain.booking.Service

data class Barber(
    val id: String,
    val name: String,
    val specialty: String,
    val rating: Double,
    val availableSlots: List<String>,
    val services: List<Service> = emptyList(),
    val city: String = "",
    val county: String = "",
    val zipCode: String = "",
    val fullAddress: String = "",
    val galleryUrls: List<String> = emptyList(),
    val bio: String = ""
)
