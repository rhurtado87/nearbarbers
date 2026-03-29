package com.nearbarbers.app.data.booking

import com.nearbarbers.app.domain.booking.Booking
import com.nearbarbers.app.domain.booking.Service

class BookingRemoteDataSource {

    suspend fun createBooking(booking: Booking): Result<String> {
        return try {
            // Mock implementation - would save to Firestore in production
            val bookingId = "BOOKING_${System.currentTimeMillis()}"
            Result.success(bookingId)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getBookings(): Result<List<Booking>> {
        return try {
            Result.success(emptyList())
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun cancelBooking(bookingId: String): Result<Unit> {
        return try {
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getAvailableServices(): Result<List<Service>> {
        return try {
            val services = listOf(
                Service("Haircut", 20.0, 30),
                Service("Beard Trim", 10.0, 15),
                Service("Haircut + Beard", 25.0, 45),
                Service("Straightening", 35.0, 60),
                Service("Hair Color", 40.0, 90)
            )
            Result.success(services)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
