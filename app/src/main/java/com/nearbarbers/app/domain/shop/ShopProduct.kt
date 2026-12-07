package com.nearbarbers.app.domain.shop

import java.math.BigDecimal
import java.net.URI
import java.net.URISyntaxException

data class ShopProduct(
    val id: String,
    val name: String,
    val description: String,
    val imageUrl: String,
    val priceMinor: Long,
    val currency: String,
    val published: Boolean
) {
    val displayPrice: String
        get() = "$currency ${BigDecimal.valueOf(priceMinor, 2).toPlainString()}"

    companion object {
        fun fromData(id: String, data: Map<String, Any>): ShopProduct {
            fun string(key: String) = requireNotNull(data[key] as? String) { "Invalid product field: $key" }
            val name = string("name")
            val currency = string("currency")
            val imageUrl = string("imageUrl")
            val price = requireNotNull(data["priceMinor"] as? Long) { "Invalid product price" }
            require(name.isNotBlank() && currency in setOf("USD", "MXN") && price in 0..100_000_000L)
            if (imageUrl.isNotEmpty()) {
                val uri = try {
                    URI(imageUrl)
                } catch (error: URISyntaxException) {
                    throw IllegalArgumentException("Invalid product image URL", error)
                }
                require(uri.scheme.equals("https", ignoreCase = true) && !uri.host.isNullOrBlank()) {
                    "Product image must use HTTPS"
                }
            }
            return ShopProduct(
                id = id,
                name = name,
                description = string("description"),
                imageUrl = imageUrl,
                priceMinor = price,
                currency = currency,
                published = requireNotNull(data["published"] as? Boolean) { "Invalid product publication status" }
            )
        }
    }
}
