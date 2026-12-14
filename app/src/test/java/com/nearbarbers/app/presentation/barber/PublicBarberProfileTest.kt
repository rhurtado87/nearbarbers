package com.nearbarbers.app.presentation.barber

import com.nearbarbers.app.domain.barber.BarberCareOption
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class PublicBarberProfileTest {
    @Test
    fun `public profile includes saved details and care options`() {
        val barber = barberFromData("barber", mapOf(
            "name" to "Alex",
            "bio" to "Expert fades",
            "profileImageUrl" to "https://example.com/profile.jpg",
            "coverImageUrl" to "https://example.com/cover.jpg",
            "portfolioImageUrls" to listOf("https://example.com/work.jpg"),
            "publicServices" to listOf(mapOf("name" to "Cut", "price" to 25.5, "durationMinutes" to 30L)),
            "isAtShop" to true,
            "acceptsWalkIns" to false,
            "inclusiveCareOptions" to listOf("CHILDREN"),
            "isWorkingToday" to true
        ))
        assertEquals("Expert fades", barber.bio)
        assertEquals("https://example.com/cover.jpg", barber.coverImageUrl)
        assertEquals(listOf("https://example.com/work.jpg"), barber.galleryUrls)
        assertEquals("Cut", barber.services.single().name)
        assertEquals(25.5, barber.services.single().price, 0.0)
        assertEquals(setOf(BarberCareOption.AT_SHOP, BarberCareOption.CHILDREN), barber.careOptions)
        assertFalse(barber.isTeachingToday)
    }

    @Test
    fun `legacy booking services are not converted into misleading public prices`() {
        val barber = barberFromData("legacy", mapOf("name" to "Sam", "services" to listOf("Cut")))
        assertEquals(emptyList<Any>(), barber.services)
        assertEquals(emptyList<String>(), barber.galleryUrls)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `editing rejects malformed stored services instead of overwriting them`() {
        barberFromData("barber", mapOf(
            "name" to "Alex",
            "publicServices" to listOf(mapOf("name" to "Cut", "price" to -1, "durationMinutes" to 30))
        ), strictServices = true)
    }
}
