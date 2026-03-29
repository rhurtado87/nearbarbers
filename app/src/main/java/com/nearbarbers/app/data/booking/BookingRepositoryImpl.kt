package com.nearbarbers.app.data.booking

import com.nearbarbers.app.domain.booking.Booking
import com.nearbarbers.app.domain.booking.BookingRepository
import com.nearbarbers.app.domain.booking.Service

class BookingRepositoryImpl(
    private val remoteDataSource: BookingRemoteDataSource
) : BookingRepository {

    override suspend fun createBooking(booking: Booking): Result<String> {
        return remoteDataSource.createBooking(booking)
    }

    override suspend fun getBookings(): Result<List<Booking>> {
        return remoteDataSource.getBookings()
    }

    override suspend fun cancelBooking(bookingId: String): Result<Unit> {
        return remoteDataSource.cancelBooking(bookingId)
    }

    override suspend fun getAvailableServices(): Result<List<Service>> {
        return remoteDataSource.getAvailableServices()
    }
}
