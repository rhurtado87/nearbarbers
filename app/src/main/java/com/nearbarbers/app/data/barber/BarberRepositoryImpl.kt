package com.nearbarbers.app.data.barber

import com.nearbarbers.app.domain.barber.Barber
import com.nearbarbers.app.domain.barber.BarberRepository
import com.nearbarbers.app.domain.booking.Service

class BarberRepositoryImpl(
    private val remoteDataSource: BarberRemoteDataSource
) : BarberRepository {

    override suspend fun getBarbers(): Result<List<Barber>> {
        return remoteDataSource.getBarbers()
    }

    override suspend fun getBarberById(id: String): Result<Barber> {
        return remoteDataSource.getBarberById(id)
    }

    override suspend fun filterBarbersByService(service: String): Result<List<Barber>> {
        return remoteDataSource.filterByService(service)
    }

    override suspend fun updateWorkingStatus(barberId: String, isWorking: Boolean): Result<Unit> {
        return remoteDataSource.updateWorkingStatus(barberId, isWorking)
    }

    override suspend fun addGalleryImage(barberId: String, imageUrl: String): Result<Unit> {
        return remoteDataSource.addGalleryImage(barberId, imageUrl)
    }

    override suspend fun updateServices(barberId: String, services: List<Service>): Result<Unit> {
        return remoteDataSource.updateServices(barberId, services)
    }

    override suspend fun updateBarber(barber: Barber): Result<Unit> {
        return remoteDataSource.updateBarber(barber)
    }
}
