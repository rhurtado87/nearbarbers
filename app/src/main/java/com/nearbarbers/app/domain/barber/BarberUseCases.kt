package com.nearbarbers.app.domain.barber

class GetBarbersUseCase(
    private val barberRepository: BarberRepository
) {
    suspend operator fun invoke(): Result<List<Barber>> {
        return barberRepository.getBarbers()
    }
}

class GetBarbersFilteredUseCase(
    private val barberRepository: BarberRepository
) {
    suspend operator fun invoke(service: String): Result<List<Barber>> {
        return barberRepository.filterBarbersByService(service)
    }
}
