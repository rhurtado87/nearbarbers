package com.nearbarbers.app.data.barber

import com.nearbarbers.app.domain.barber.Barber
import com.nearbarbers.app.domain.barber.BarberCareOption
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class BarberCareOptionsTest {
    @Test
    fun `mock profiles retain selected options until the data source is recreated`() = runBlocking {
        val source = BarberRemoteDataSource()
        val barber = Barber(
            id = "prototype",
            name = "Test barber",
            email = "test@example.com",
            specialty = "",
            rating = 0.0,
            availableSlots = emptyList(),
            careOptions = setOf(BarberCareOption.AT_SHOP, BarberCareOption.CHILDREN)
        )

        source.updateBarber(barber).getOrThrow()
        val saved = source.getBarbers().getOrThrow().first { it.id == barber.id }
        assertEquals(barber.careOptions, saved.careOptions)

        source.updateBarber(saved.copy(careOptions = setOf(BarberCareOption.AT_SHOP))).getOrThrow()
        assertEquals(
            setOf(BarberCareOption.AT_SHOP),
            source.getBarbers().getOrThrow().first { it.id == barber.id }.careOptions
        )
        assertFalse(BarberRemoteDataSource().getBarbers().getOrThrow().any { it.id == barber.id })
    }
}
