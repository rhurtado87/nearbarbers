/**
 * NearBarbers Business - Android Data Models
 * Kotlin data classes for business domain
 */

package com.nearbarbers.app.domain.model

import java.io.Serializable
import java.util.Date

// ==================== USER MODELS ====================

data class User(
    val uid: String,
    val email: String,
    val fullName: String,
    val phone: String,
    val profileImage: String = "",
    val isActive: Boolean = true,
    val emailVerified: Boolean = false,
    val preferredBarbershopId: String? = null,
    val createdAt: Date = Date(),
    val updatedAt: Date = Date(),
    val lastLogin: Date = Date()
) : Serializable

// ==================== BARBERSHOP MODELS ====================

data class Barbershop(
    val id: String,
    val name: String,
    val ownerUserId: String,
    val email: String,
    val phone: String,
    val address: String,
    val city: String,
    val region: String,
    val postalCode: String,
    val countryCode: String,
    val timezone: String,
    val logo: String = "",
    val isActive: Boolean = true,
    val createdAt: Date = Date(),
    val updatedAt: Date = Date()
) : Serializable

// ==================== MEMBERSHIP MODELS ====================

enum class Role {
    OWNER, MANAGER, BARBER, ASSISTANT
}

data class Membership(
    val id: String,
    val userId: String,
    val barbershopId: String,
    val role: Role,
    val permissions: List<String> = emptyList(),
    val isActive: Boolean = true,
    val acceptedAt: Date? = null
) : Serializable

// ==================== INVITATION MODELS ====================

data class Invitation(
    val id: String,
    val barbershopId: String,
    val email: String,
    val role: Role,
    val expiresAt: Date,
    val token: String = ""
) : Serializable

// ==================== API RESPONSE MODELS ====================

data class ApiResponse<T>(
    val success: Boolean,
    val message: String = "",
    val data: T? = null
) : Serializable

data class LoginResponse(
    val authToken: String,
    val user: User,
    val memberships: List<Membership> = emptyList()
) : Serializable

data class BarbershopCreateResponse(
    val barbershop: Barbershop
) : Serializable

data class InvitationResponse(
    val id: String,
    val email: String,
    val role: Role,
    val expiresAt: Date,
    val token: String
) : Serializable
