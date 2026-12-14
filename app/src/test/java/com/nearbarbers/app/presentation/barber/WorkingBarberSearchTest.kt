package com.nearbarbers.app.presentation.barber

import com.nearbarbers.app.domain.barber.Barber
import org.junit.Assert.assertEquals
import org.junit.Test

class WorkingBarberSearchTest {
    private fun barber(id: String, name: String, city: String, specialty: String, working: Boolean) =
        Barber(id = id, name = name, city = city, specialty = specialty, isWorkingToday = working,
            rating = 0.0, availableSlots = emptyList())

    @Test
    fun `search returns only working barbers sorted by name`() {
        val zoe = barber("z", "Zoe", "Tijuana", "Fades", true)
        val ana = barber("a", "Alice", "San Diego", "Fades", true)
        val off = barber("b", "Ben", "Tijuana", "Fades", false)
        val barbers = listOf(zoe, off, ana)

        assertEquals(listOf(ana, zoe), filterWorkingBarbers(barbers, "  fade "))
        assertEquals(listOf(zoe), filterWorkingBarbers(barbers, "TIJUANA"))
        assertEquals(listOf(ana), filterWorkingBarbers(barbers, "alIce"))
        assertEquals(emptyList<Barber>(), filterWorkingBarbers(barbers, "Ben"))
        assertEquals(listOf(ana, zoe), filterWorkingBarbers(barbers, ""))
    }
}
