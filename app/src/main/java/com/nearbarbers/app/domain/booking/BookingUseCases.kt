package com.nearbarbers.app.domain.booking

class CreateBookingUseCase(
    private val bookingRepository: BookingRepository
) {
    suspend operator fun invoke(booking: Booking): Result<String> {
        if (booking.barberId.isBlank()) {
            return Result.failure(IllegalArgumentException("Barber ID cannot be empty"))
        }
        if (booking.service.isBlank()) {
            return Result.failure(IllegalArgumentException("Service cannot be empty"))
        }
        return bookingRepository.createBooking(booking)
    }
}

class GetAvailableServicesUseCase(
    private val bookingRepository: BookingRepository
) {
    suspend operator fun invoke(): Result<List<Service>> {
        return bookingRepository.getAvailableServices()
    }
}
