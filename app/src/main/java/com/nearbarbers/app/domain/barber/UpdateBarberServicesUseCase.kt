package com.nearbarbers.app.domain.barber

import com.nearbarbers.app.domain.booking.Service

class UpdateBarberServicesUseCase(
    private val barberRepository: BarberRepository
) {
    suspend operator fun invoke(barberId: String, services: List<Service>): Result<Unit> {
        return barberRepository.updateServices(barberId, services)
    }
}
