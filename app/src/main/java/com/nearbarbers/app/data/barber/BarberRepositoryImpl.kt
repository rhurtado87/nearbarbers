package com.nearbarbers.app.data.barber

import com.nearbarbers.app.domain.barber.Barber
import com.nearbarbers.app.domain.barber.BarberRepository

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
}
