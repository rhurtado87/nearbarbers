package com.nearbarbers.app.presentation.academy

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertNull
import org.junit.Test

class AcademyItemTest {
    private fun itemData(): Map<String, Any> = mapOf(
        "type" to "COURSE",
        "title" to "Barber training",
        "description" to "Training details",
        "providerName" to "Training provider",
        "imageUrl" to "https://example.com/image.jpg",
        "location" to "",
        "dateLabel" to "",
        "actionUrl" to "https://example.com/course",
        "order" to 2L
    )

    @Test
    fun `reads published academy item fields`() {
        val item = AcademyItem.fromData("course-1", itemData())

        assertEquals("course-1", item.id)
        assertEquals("Barber training", item.title)
        assertEquals("https://example.com/course", item.actionUrl)
        assertEquals("https://example.com/image.jpg", item.imageUrl)
        assertEquals(2L, item.order)
    }

    @Test
    fun `allows items without an external link`() {
        val item = AcademyItem.fromData("course-1", itemData() + mapOf("actionUrl" to "", "imageUrl" to ""))
        assertEquals("", item.actionUrl)
        assertEquals("", item.imageUrl)
    }

    @Test
    fun `teacher identity is optional but must identify one profile`() {
        assertNull(AcademyItem.fromData("legacy", itemData()).teacherId)
        assertEquals("teacher-1", AcademyItem.fromData("course", itemData() + ("teacherId" to "teacher-1")).teacherId)
        listOf("", " ", "teacher/other", 123).forEach { invalid ->
            assertThrows(IllegalArgumentException::class.java) {
                AcademyItem.fromData("course", itemData() + ("teacherId" to invalid))
            }
        }
    }

    @Test
    fun `rejects invalid external links and malformed content`() {
        listOf("http://example.com", "https://", "javascript:alert(1)").forEach { url ->
            assertThrows(IllegalArgumentException::class.java) {
                AcademyItem.fromData("course-1", itemData() + ("actionUrl" to url))
            }
        }
        assertThrows(IllegalArgumentException::class.java) {
            AcademyItem.fromData("course-1", itemData() + ("type" to "UNKNOWN"))
        }
        assertThrows(IllegalArgumentException::class.java) {
            AcademyItem.fromData("course-1", itemData() + ("imageUrl" to "http://example.com/image.jpg"))
        }
    }

    @Test
    fun `search and category filters work together`() {
        val course = AcademyItem.fromData("course", itemData())
        val school = AcademyItem.fromData(
            "school",
            itemData() + mapOf("type" to "SCHOOL", "title" to "City school", "location" to "Tijuana")
        )

        assertEquals(listOf(school), filterAcademyItems(listOf(course, school), "SCHOOL", " tijUANA "))
        assertEquals(emptyList<AcademyItem>(), filterAcademyItems(listOf(course, school), "COURSE", "Tijuana"))
        assertEquals(listOf(course, school), filterAcademyItems(listOf(course, school), "ALL", " "))
    }
}
