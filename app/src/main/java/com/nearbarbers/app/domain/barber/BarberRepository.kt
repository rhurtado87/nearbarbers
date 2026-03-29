package com.nearbarbers.app.domain.barber

interface BarberRepository {
    suspend fun getBarbers(): Result<List<Barber>>
    suspend fun getBarberById(id: String): Result<Barber>
    suspend fun filterBarbersByService(service: String): Result<List<Barber>>
}
