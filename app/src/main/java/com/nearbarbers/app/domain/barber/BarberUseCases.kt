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

class UpdateWorkingStatusUseCase(
    private val barberRepository: BarberRepository
) {
    suspend operator fun invoke(barberId: String, isWorking: Boolean): Result<Unit> {
        return barberRepository.updateWorkingStatus(barberId, isWorking)
    }
}

class AddGalleryImageUseCase(
    private val barberRepository: BarberRepository
) {
    suspend operator fun invoke(barberId: String, imageUrl: String): Result<Unit> {
        return barberRepository.addGalleryImage(barberId, imageUrl)
    }
}
