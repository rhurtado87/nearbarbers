package com.nearbarbers.app.data.barber

import com.nearbarbers.app.domain.barber.Barber
import com.nearbarbers.app.domain.booking.Service

// Mock data source - in production, this would fetch from Firestore
class BarberRemoteDataSource {

    suspend fun getBarbers(): Result<List<Barber>> {
        return try {
            val mockBarbers = listOf(
                Barber(
                    id = "1",
                    name = "John Smith",
                    specialty = "Classic Cuts",
                    rating = 4.8,
                    availableSlots = listOf("10:00", "11:00", "14:00", "15:00"),
                    services = listOf(
                        Service("Haircut", 25.0, 30),
                        Service("Beard Trim", 15.0, 20),
                        Service("Haircut + Beard", 35.0, 45)
                    ),
                    city = "New York",
                    county = "New York",
                    zipCode = "10001",
                    fullAddress = "123 Broadway, NY 10001",
                    galleryUrls = listOf(
                        "https://images.unsplash.com/photo-1503951914875-452162b0f3f1",
                        "https://images.unsplash.com/photo-1585747860715-2ba37e788b70",
                        "https://images.unsplash.com/photo-1621605815841-2cd47e06ad2b"
                    ),
                    bio = "Expert in classic cuts and styles."
                ),
                Barber(
                    id = "2",
                    name = "Mike Johnson",
                    specialty = "Modern Styles",
                    rating = 4.6,
                    availableSlots = listOf("10:30", "11:30", "14:30", "15:30"),
                    services = listOf(
                        Service("Haircut", 30.0, 30),
                        Service("Haircut + Beard", 45.0, 50)
                    ),
                    city = "Brooklyn",
                    county = "Kings",
                    zipCode = "11201",
                    fullAddress = "456 Main St, Brooklyn, NY 11201",
                    galleryUrls = listOf(
                        "https://images.unsplash.com/photo-1599351431247-f579338421f0",
                        "https://images.unsplash.com/photo-1512690196252-747446ff3a25"
                    ),
                    bio = "Specializing in the latest trends and modern fades."
                ),
                Barber(
                    id = "3",
                    name = "David Romero",
                    specialty = "Fades & Beards",
                    rating = 4.9,
                    availableSlots = listOf("11:00", "12:00", "15:00", "16:00"),
                    services = listOf(
                        Service("Beard Trim", 20.0, 25),
                        Service("Haircut + Beard", 50.0, 60),
                        Service("Straightening", 40.0, 45)
                    ),
                    city = "Queens",
                    county = "Queens",
                    zipCode = "11101",
                    fullAddress = "789 Queens Blvd, Queens, NY 11101",
                    galleryUrls = listOf(
                        "https://images.unsplash.com/photo-1532710093739-9470acff878f",
                        "https://images.unsplash.com/photo-1605497788044-5a32c7078486",
                        "https://images.unsplash.com/photo-1593702295094-272c6f19d160"
                    ),
                    bio = "Master barber with over 10 years of experience."
                )
            )
            Result.success(mockBarbers)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getBarberById(id: String): Result<Barber> {
        return try {
            val barbers = getBarbers().getOrNull() ?: emptyList()
            val barber = barbers.find { it.id == id } ?: barbers.first()
            Result.success(barber)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun filterByService(serviceName: String): Result<List<Barber>> {
        return try {
            val allBarbers = getBarbers().getOrThrow()
            val filtered = allBarbers.filter { barber -> 
                barber.services.any { service: Service -> service.name.contains(serviceName, ignoreCase = true) }
            }
            Result.success(filtered)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
