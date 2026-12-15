package com.example.model

import androidx.annotation.DrawableRes
import com.example.R
import java.text.NumberFormat
import java.util.Locale

enum class FulfillmentType(val label: String, val firestoreValue: String) {
    DELIVERY("Delivery", "DELIVERY"),
    COLLECTION("Collection", "COLLECTION");

    companion object {
        fun fromRaw(raw: String?): FulfillmentType =
            entries.firstOrNull { it.firestoreValue == raw || it.name == raw } ?: DELIVERY
    }
}

enum class PaymentMethod(val label: String, val subtitle: String, val firestoreValue: String) {
    CARD_ON_DELIVERY("Card on Delivery / Collection", "Tap or swipe with our driver or counter Yoco", "CARD_ON_DELIVERY"),
    INSTANT_EFT("Instant EFT", "Fast South African bank transfer reference", "INSTANT_EFT"),
    CASH("Cash", "Pay with ZAR cash on arrival", "CASH");

    companion object {
        fun fromRaw(raw: String?): PaymentMethod =
            entries.firstOrNull { it.firestoreValue == raw || it.name == raw } ?: CARD_ON_DELIVERY
    }
}

enum class OrderStatus(val label: String, val firestoreValue: String, val stepIndex: Int) {
    RECEIVED("Order Received", "RECEIVED", 0),
    PREPARING("Preparing in the Coop", "PREPARING", 1),
    QUALITY_CHECK("Quality Check & Packing", "QUALITY_CHECK", 2),
    OUT_FOR_DELIVERY("Out for Delivery", "OUT_FOR_DELIVERY", 3),
    READY_FOR_COLLECTION("Ready for Collection", "READY_FOR_COLLECTION", 3),
    COMPLETED("Completed", "COMPLETED", 4),
    CANCELLED("Cancelled", "CANCELLED", -1);

    val isTerminal: Boolean get() = this == COMPLETED || this == CANCELLED

    companion object {
        fun fromRaw(raw: String?): OrderStatus =
            entries.firstOrNull { it.firestoreValue == raw || it.name == raw } ?: RECEIVED
    }
}

data class MenuCategory(
    val id: String,
    val name: String,
    val subtitle: String,
    val sortOrder: Int,
    val enabled: Boolean = true
)

data class ProductSize(
    val id: String,
    val name: String,
    val priceDeltaCents: Int
)

data class ProductExtra(
    val id: String,
    val name: String,
    val priceCents: Int
)

data class MenuProduct(
    val id: String,
    val categoryId: String,
    val name: String,
    val description: String,
    val basePriceCents: Int,
    @DrawableRes val imageRes: Int,
    val available: Boolean = true,
    val featured: Boolean = false,
    val popular: Boolean = false,
    val specialOfferTag: String? = null,
    val prepMinutes: Int = 20,
    val rating: Double = 4.8,
    val sizes: List<ProductSize> = emptyList(),
    val extras: List<ProductExtra> = emptyList(),
    val isDemo: Boolean = true
)

data class CartItem(
    val cartRowId: Long = 0L,
    val product: MenuProduct,
    val selectedSize: ProductSize,
    val selectedExtras: List<ProductExtra>,
    val quantity: Int,
    val specialInstructions: String,
    val unitPriceCents: Int,
    val lineTotalCents: Int
)

data class OrderPricingQuote(
    val subtotalCents: Int,
    val deliveryFeeCents: Int,
    val totalCents: Int,
    val freeDeliveryThresholdCents: Int = 35000
)

data class OrderLineItem(
    val productId: String,
    val productName: String,
    val sizeId: String,
    val sizeName: String,
    val extraIds: List<String>,
    val extrasSummary: String,
    val quantity: Int,
    val unitPriceCents: Int,
    val lineTotalCents: Int,
    val specialInstructions: String
)

data class OrderRecord(
    val id: String,
    val orderNumber: String,
    val customerName: String,
    val phone: String,
    val email: String,
    val fulfillmentType: FulfillmentType,
    val deliveryAddress: String,
    val suburb: String,
    val deliveryInstructions: String,
    val paymentMethod: PaymentMethod,
    val orderNotes: String,
    val items: List<OrderLineItem>,
    val subtotalCents: Int,
    val deliveryFeeCents: Int,
    val totalCents: Int,
    val status: OrderStatus,
    val estimatedMinutes: Int,
    val createdAtEpochMs: Long,
    val isCloudSynced: Boolean
)

data class CustomerProfile(
    val fullName: String = "",
    val phone: String = "",
    val email: String = "",
    val defaultSuburb: String = "",
    val defaultAddress: String = "",
    val dietaryNote: String = ""
)

fun formatZar(cents: Int): String {
    val rands = cents / 100.0
    val format = NumberFormat.getNumberInstance(Locale("en", "ZA")).apply {
        minimumFractionDigits = 2
        maximumFractionDigits = 2
    }
    return "R${format.format(rands)}"
}
