package com.nearbarbers.app.domain.booking

interface BookingRepository {
    suspend fun createBooking(booking: Booking): Result<String>
    suspend fun getBookings(): Result<List<Booking>>
    suspend fun cancelBooking(bookingId: String): Result<Unit>
    suspend fun getAvailableServices(): Result<List<Service>>
}
