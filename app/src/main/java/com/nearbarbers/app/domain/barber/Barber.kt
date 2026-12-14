package com.nearbarbers.app.domain.barber

import android.os.Parcelable
import com.nearbarbers.app.domain.booking.Service
import kotlinx.parcelize.Parcelize

enum class BarberCareOption {
    AT_SHOP,
    WALK_INS,
    LIMITED_MOBILITY,
    RECOVERY,
    CHILDREN,
    DISABILITY
}

@Parcelize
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
    val profileImageUrl: String? = null,
    val coverImageUrl: String? = null, // New field for cover photo
    val bio: String = "",
    val email: String = "",
    val isVerified: Boolean = false,
    val licenseNumber: String = "",
    val licenseExpiry: String = "",
    val businessTaxId: String = "",
    val hasLiabilityInsurance: Boolean = false,
    val verificationDocuments: List<String> = emptyList(),
    val isWorkingToday: Boolean = false,
    val isTeachingToday: Boolean = false,
    val careOptions: Set<BarberCareOption> = emptySet()
) : Parcelable
