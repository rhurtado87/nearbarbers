package com.nearbarbers.app.domain.barber

import com.nearbarbers.app.domain.booking.Service

interface BarberRepository {
    suspend fun getBarbers(): Result<List<Barber>>
    suspend fun getBarberById(id: String): Result<Barber>
    suspend fun filterBarbersByService(service: String): Result<List<Barber>>
    suspend fun updateWorkingStatus(barberId: String, isWorking: Boolean): Result<Unit>
    suspend fun addGalleryImage(barberId: String, imageUrl: String): Result<Unit>
    suspend fun updateServices(barberId: String, services: List<Service>): Result<Unit>
    suspend fun updateBarber(barber: Barber): Result<Unit>
}
