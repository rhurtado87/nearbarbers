package com.nearbarbers.app.presentation.admin

import com.nearbarbers.app.domain.shop.ShopProduct
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class AdminContentTest {
    private val product = mapOf<String, Any>(
        "name" to "Clippers",
        "description" to "Professional clippers",
        "imageUrl" to "https://example.com/image.jpg",
        "priceMinor" to 1234L,
        "currency" to "MXN",
        "published" to true
    )

    @Test
    fun `prices round trip without floating point loss`() {
        listOf("0" to 0L, "12.34" to 1234L, "1000000.00" to 100_000_000L).forEach { (text, minor) ->
            assertEquals(minor, parsePriceMinor(text))
        }
        assertEquals("MXN 12.34", ShopProduct.fromData("1", product).displayPrice)
    }

    @Test
    fun `invalid prices and product data are rejected`() {
        listOf("-1", "1.234", "1000000.01", "1e2", "").forEach { price ->
            assertThrows(IllegalArgumentException::class.java) { parsePriceMinor(price) }
        }
        listOf("http://example.com/image.jpg", "https://", "javascript:alert(1)").forEach { url ->
            assertThrows(IllegalArgumentException::class.java) {
                ShopProduct.fromData("1", product + ("imageUrl" to url))
            }
        }
        assertThrows(IllegalArgumentException::class.java) {
            ShopProduct.fromData("1", product + ("currency" to "EUR"))
        }
        assertEquals("", ShopProduct.fromData("1", product + ("imageUrl" to "")).imageUrl)
    }
}
