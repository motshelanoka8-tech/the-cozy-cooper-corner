package com.example.data.repository

import com.example.data.local.CartDao
import com.example.data.local.CartItemEntity
import com.example.data.local.GuestOrderDao
import com.example.data.local.GuestOrderEntity
import com.example.data.local.GuestProfileEntity
import com.example.data.local.LocalCategoryDao
import com.example.data.local.LocalCategoryEntity
import com.example.data.remote.FirestoreRepository
import com.example.model.CartItem
import com.example.model.CustomerProfile
import com.example.model.DemoMenuCatalog
import com.example.model.FulfillmentType
import com.example.model.MenuCategory
import com.example.model.MenuProduct
import com.example.model.OrderLineItem
import com.example.model.OrderPricingEngine
import com.example.model.OrderRecord
import com.example.model.OrderStatus
import com.example.model.PaymentMethod
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

class CoopRepository(
    private val cartDao: CartDao,
    private val localCategoryDao: LocalCategoryDao,
    private val guestOrderDao: GuestOrderDao,
    private val firestoreRepository: FirestoreRepository?,
    private val currentUserId: String?
) {

    val isAuthenticated: Boolean get() = !currentUserId.isNullOrBlank() && firestoreRepository != null

    fun observeCart(): Flow<List<CartItem>> =
        cartDao.observeCartItems().map { entities ->
            entities.mapNotNull { entity ->
                val product = DemoMenuCatalog.findProduct(entity.productId) ?: return@mapNotNull null
                val size = product.sizes.firstOrNull { it.id == entity.sizeId }
                    ?: product.sizes.firstOrNull()
                    ?: return@mapNotNull null
                val extraIds = entity.extraIdsCsv
                    .split(",")
                    .map { it.trim() }
                    .filter { it.isNotEmpty() }
                val selectedExtras = product.extras.filter { it.id in extraIds }
                val unitPrice = OrderPricingEngine.calculateItemUnitCents(
                    productId = product.id,
                    sizeId = size.id,
                    extraIds = selectedExtras.map { it.id }
                )
                val qty = entity.quantity.coerceAtLeast(1)
                CartItem(
                    cartRowId = entity.rowId,
                    product = product,
                    selectedSize = size,
                    selectedExtras = selectedExtras,
                    quantity = qty,
                    specialInstructions = entity.specialInstructions,
                    unitPriceCents = unitPrice,
                    lineTotalCents = unitPrice * qty
                )
            }
        }

    suspend fun addToCart(
        product: MenuProduct,
        sizeId: String,
        extraIds: List<String>,
        quantity: Int,
        specialInstructions: String
    ) {
        if (!product.available) return
        val normalizedExtras = extraIds.distinct().sorted().joinToString(",")
        val trimmedNotes = specialInstructions.trim().take(180)
        val existing = cartDao.findMatchingItem(
            productId = product.id,
            sizeId = sizeId,
            extraIdsCsv = normalizedExtras,
            specialInstructions = trimmedNotes
        )
        if (existing != null) {
            cartDao.updateQuantity(existing.rowId, (existing.quantity + quantity).coerceAtMost(25))
        } else {
            cartDao.upsertCartItem(
                CartItemEntity(
                    productId = product.id,
                    sizeId = sizeId,
                    extraIdsCsv = normalizedExtras,
                    quantity = quantity.coerceIn(1, 25),
                    specialInstructions = trimmedNotes
                )
            )
        }
    }

    suspend fun updateCartQuantity(rowId: Long, newQty: Int) {
        if (newQty <= 0) {
            cartDao.deleteCartItem(rowId)
        } else {
            cartDao.updateQuantity(rowId, newQty.coerceAtMost(25))
        }
    }

    suspend fun removeCartItem(rowId: Long) {
        cartDao.deleteCartItem(rowId)
    }

    suspend fun clearCart() {
        cartDao.clearCart()
    }

    suspend fun ensureCategoriesSeeded() {
        if (localCategoryDao.countCategories() == 0) {
            localCategoryDao.upsertAll(
                DemoMenuCatalog.defaultCategories.map {
                    LocalCategoryEntity(
                        id = it.id,
                        name = it.name,
                        subtitle = it.subtitle,
                        sortOrder = it.sortOrder,
                        enabled = it.enabled
                    )
                }
            )
        }
        val uid = currentUserId
        if (!uid.isNullOrBlank() && firestoreRepository != null) {
            firestoreRepository.seedCategoriesIfEmpty(uid, DemoMenuCatalog.defaultCategories)
        }
    }

    fun observeCategories(): Flow<List<MenuCategory>> {
        val uid = currentUserId
        return if (!uid.isNullOrBlank() && firestoreRepository != null) {
            firestoreRepository.observeCategories(uid).map { remote ->
                if (remote.isEmpty()) DemoMenuCatalog.defaultCategories else remote
            }
        } else {
            localCategoryDao.observeCategories().map { local ->
                if (local.isEmpty()) DemoMenuCatalog.defaultCategories
                else local.map {
                    MenuCategory(
                        id = it.id,
                        name = it.name,
                        subtitle = it.subtitle,
                        sortOrder = it.sortOrder,
                        enabled = it.enabled
                    )
                }
            }
        }
    }

    suspend fun saveCategory(category: MenuCategory): Result<Unit> {
        val cleanName = category.name.trim().take(40)
        require(cleanName.length >= 2) { "Category name must be at least 2 characters" }
        val cleanCategory = category.copy(
            id = category.id.ifBlank { "cat_${UUID.randomUUID().toString().take(8)}" },
            name = cleanName,
            subtitle = category.subtitle.trim().take(100)
        )
        localCategoryDao.upsertCategory(
            LocalCategoryEntity(
                id = cleanCategory.id,
                name = cleanCategory.name,
                subtitle = cleanCategory.subtitle,
                sortOrder = cleanCategory.sortOrder,
                enabled = cleanCategory.enabled
            )
        )
        val uid = currentUserId
        return if (!uid.isNullOrBlank() && firestoreRepository != null) {
            firestoreRepository.upsertCategory(uid, cleanCategory)
        } else {
            Result.success(Unit)
        }
    }

    suspend fun deleteCategory(categoryId: String): Result<Unit> {
        localCategoryDao.deleteCategory(categoryId)
        val uid = currentUserId
        return if (!uid.isNullOrBlank() && firestoreRepository != null) {
            firestoreRepository.deleteCategory(uid, categoryId)
        } else {
            Result.success(Unit)
        }
    }

    fun observeProfile(defaultName: String = "", defaultEmail: String = ""): Flow<CustomerProfile> {
        val uid = currentUserId
        return if (!uid.isNullOrBlank() && firestoreRepository != null) {
            firestoreRepository.observeProfile(uid).map { remote ->
                remote ?: CustomerProfile(
                    fullName = defaultName,
                    email = defaultEmail
                )
            }
        } else {
            guestOrderDao.observeGuestProfile().map { entity ->
                if (entity == null) {
                    CustomerProfile()
                } else {
                    CustomerProfile(
                        fullName = entity.fullName,
                        phone = entity.phone,
                        email = entity.email,
                        defaultSuburb = entity.defaultSuburb,
                        defaultAddress = entity.defaultAddress,
                        dietaryNote = entity.dietaryNote
                    )
                }
            }
        }
    }

    suspend fun saveProfile(profile: CustomerProfile): Result<Unit> {
        val uid = currentUserId
        return if (!uid.isNullOrBlank() && firestoreRepository != null) {
            firestoreRepository.saveProfile(uid, profile)
        } else {
            guestOrderDao.saveGuestProfile(
                GuestProfileEntity(
                    fullName = profile.fullName.trim().take(80),
                    phone = profile.phone.trim().take(25),
                    email = profile.email.trim().take(120),
                    defaultSuburb = profile.defaultSuburb.trim().take(80),
                    defaultAddress = profile.defaultAddress.trim().take(200),
                    dietaryNote = profile.dietaryNote.trim().take(200)
                )
            )
            Result.success(Unit)
        }
    }

    fun observeOrders(): Flow<List<OrderRecord>> {
        val uid = currentUserId
        return if (!uid.isNullOrBlank() && firestoreRepository != null) {
            firestoreRepository.observeOrders(uid)
        } else {
            guestOrderDao.observeGuestOrders().map { list ->
                list.map { it.toOrderRecord() }
            }
        }
    }

    fun observeOrder(orderId: String): Flow<OrderRecord?> {
        val uid = currentUserId
        return if (!uid.isNullOrBlank() && firestoreRepository != null) {
            firestoreRepository.observeOrder(uid, orderId)
        } else {
            guestOrderDao.observeGuestOrder(orderId).map { it?.toOrderRecord() }
        }
    }

    suspend fun placeOrder(
        cartItems: List<CartItem>,
        customerName: String,
        phone: String,
        email: String,
        fulfillmentType: FulfillmentType,
        deliveryAddress: String,
        suburb: String,
        deliveryInstructions: String,
        paymentMethod: PaymentMethod,
        orderNotes: String
    ): Result<OrderRecord> {
        if (cartItems.isEmpty()) {
            return Result.failure(IllegalStateException("Your cart is empty."))
        }
        val authoritativeQuote = OrderPricingEngine.calculateQuote(cartItems, fulfillmentType)
        val lineItems = cartItems.take(25).map { item ->
            val unitCents = OrderPricingEngine.calculateItemUnitCents(
                productId = item.product.id,
                sizeId = item.selectedSize.id,
                extraIds = item.selectedExtras.map { it.id }
            )
            val qty = item.quantity.coerceIn(1, 25)
            OrderLineItem(
                productId = item.product.id,
                productName = item.product.name,
                sizeId = item.selectedSize.id,
                sizeName = item.selectedSize.name,
                extraIds = item.selectedExtras.map { it.id },
                extrasSummary = item.selectedExtras.joinToString(", ") { it.name },
                quantity = qty,
                unitPriceCents = unitCents,
                lineTotalCents = unitCents * qty,
                specialInstructions = item.specialInstructions
            )
        }

        val maxPrep = cartItems.maxOfOrNull { it.product.prepMinutes } ?: 20
        val estimatedMins = if (fulfillmentType == FulfillmentType.DELIVERY) maxPrep + 15 else maxPrep
        val orderId = "ord_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val shortCode = (1000..9999).random()
        val orderNumber = "COOP-$shortCode"

        val order = OrderRecord(
            id = orderId,
            orderNumber = orderNumber,
            customerName = customerName.trim(),
            phone = phone.trim(),
            email = email.trim(),
            fulfillmentType = fulfillmentType,
            deliveryAddress = if (fulfillmentType == FulfillmentType.DELIVERY) deliveryAddress.trim() else "",
            suburb = if (fulfillmentType == FulfillmentType.DELIVERY) suburb.trim() else "",
            deliveryInstructions = deliveryInstructions.trim(),
            paymentMethod = paymentMethod,
            orderNotes = orderNotes.trim(),
            items = lineItems,
            subtotalCents = authoritativeQuote.subtotalCents,
            deliveryFeeCents = authoritativeQuote.deliveryFeeCents,
            totalCents = authoritativeQuote.totalCents,
            status = OrderStatus.RECEIVED,
            estimatedMinutes = estimatedMins.coerceIn(10, 90),
            createdAtEpochMs = System.currentTimeMillis(),
            isCloudSynced = isAuthenticated
        )

        val uid = currentUserId
        val result: Result<Unit> = if (!uid.isNullOrBlank() && firestoreRepository != null) {
            firestoreRepository.createOrder(uid, order).map { Unit }
        } else {
            guestOrderDao.upsertGuestOrder(order.toGuestEntity())
            Result.success(Unit)
        }

        return result.map {
            cartDao.clearCart()
            order
        }
    }

    suspend fun advanceOrderStage(order: OrderRecord): Result<Unit> {
        if (order.status.isTerminal) return Result.success(Unit)
        val (nextStatus, nextEta) = when (order.status) {
            OrderStatus.RECEIVED -> OrderStatus.PREPARING to 25
            OrderStatus.PREPARING -> OrderStatus.QUALITY_CHECK to 15
            OrderStatus.QUALITY_CHECK -> {
                if (order.fulfillmentType == FulfillmentType.DELIVERY) {
                    OrderStatus.OUT_FOR_DELIVERY to 10
                } else {
                    OrderStatus.READY_FOR_COLLECTION to 5
                }
            }
            OrderStatus.OUT_FOR_DELIVERY,
            OrderStatus.READY_FOR_COLLECTION -> OrderStatus.COMPLETED to 0
            OrderStatus.COMPLETED,
            OrderStatus.CANCELLED -> return Result.success(Unit)
        }

        val uid = currentUserId
        return if (!uid.isNullOrBlank() && firestoreRepository != null && order.isCloudSynced) {
            firestoreRepository.updateOrderStatus(uid, order.id, nextStatus, nextEta)
        } else {
            guestOrderDao.updateGuestOrderStatus(order.id, nextStatus.firestoreValue, nextEta)
            Result.success(Unit)
        }
    }

    suspend fun cancelOrder(order: OrderRecord): Result<Unit> {
        if (order.status != OrderStatus.RECEIVED) {
            return Result.failure(IllegalStateException("Only newly received orders can be cancelled."))
        }
        val uid = currentUserId
        return if (!uid.isNullOrBlank() && firestoreRepository != null && order.isCloudSynced) {
            firestoreRepository.updateOrderStatus(uid, order.id, OrderStatus.CANCELLED, 0)
        } else {
            guestOrderDao.updateGuestOrderStatus(order.id, OrderStatus.CANCELLED.firestoreValue, 0)
            Result.success(Unit)
        }
    }

    suspend fun reorderItems(order: OrderRecord) {
        order.items.forEach { item ->
            val product = DemoMenuCatalog.findProduct(item.productId) ?: return@forEach
            if (product.available) {
                addToCart(
                    product = product,
                    sizeId = item.sizeId.ifBlank { product.sizes.firstOrNull()?.id ?: "" },
                    extraIds = item.extraIds,
                    quantity = item.quantity,
                    specialInstructions = item.specialInstructions
                )
            }
        }
    }

    private fun OrderRecord.toGuestEntity(): GuestOrderEntity {
        val jsonArray = JSONArray()
        items.forEach { line ->
            jsonArray.put(
                JSONObject().apply {
                    put("productId", line.productId)
                    put("productName", line.productName)
                    put("sizeId", line.sizeId)
                    put("sizeName", line.sizeName)
                    put("extraIds", JSONArray(line.extraIds))
                    put("extrasSummary", line.extrasSummary)
                    put("quantity", line.quantity)
                    put("unitPriceCents", line.unitPriceCents)
                    put("lineTotalCents", line.lineTotalCents)
                    put("specialInstructions", line.specialInstructions)
                }
            )
        }
        return GuestOrderEntity(
            id = id,
            orderNumber = orderNumber,
            customerName = customerName,
            phone = phone,
            email = email,
            fulfillmentType = fulfillmentType.firestoreValue,
            deliveryAddress = deliveryAddress,
            suburb = suburb,
            deliveryInstructions = deliveryInstructions,
            paymentMethod = paymentMethod.firestoreValue,
            orderNotes = orderNotes,
            itemsEncoded = jsonArray.toString(),
            subtotalCents = subtotalCents,
            deliveryFeeCents = deliveryFeeCents,
            totalCents = totalCents,
            status = status.firestoreValue,
            estimatedMinutes = estimatedMinutes,
            createdAtEpochMs = createdAtEpochMs
        )
    }

    private fun GuestOrderEntity.toOrderRecord(): OrderRecord {
        val parsedItems = mutableListOf<OrderLineItem>()
        val array = JSONArray(itemsEncoded)
        for (i in 0 until array.length()) {
            val obj = array.getJSONObject(i)
            val extrasJson = obj.optJSONArray("extraIds") ?: JSONArray()
            val extraIdsList = (0 until extrasJson.length()).map { extrasJson.getString(it) }
            parsedItems.add(
                OrderLineItem(
                    productId = obj.optString("productId"),
                    productName = obj.optString("productName"),
                    sizeId = obj.optString("sizeId"),
                    sizeName = obj.optString("sizeName"),
                    extraIds = extraIdsList,
                    extrasSummary = obj.optString("extrasSummary"),
                    quantity = obj.optInt("quantity", 1),
                    unitPriceCents = obj.optInt("unitPriceCents", 0),
                    lineTotalCents = obj.optInt("lineTotalCents", 0),
                    specialInstructions = obj.optString("specialInstructions")
                )
            )
        }
        return OrderRecord(
            id = id,
            orderNumber = orderNumber,
            customerName = customerName,
            phone = phone,
            email = email,
            fulfillmentType = FulfillmentType.fromRaw(fulfillmentType),
            deliveryAddress = deliveryAddress,
            suburb = suburb,
            deliveryInstructions = deliveryInstructions,
            paymentMethod = PaymentMethod.fromRaw(paymentMethod),
            orderNotes = orderNotes,
            items = parsedItems,
            subtotalCents = subtotalCents,
            deliveryFeeCents = deliveryFeeCents,
            totalCents = totalCents,
            status = OrderStatus.fromRaw(status),
            estimatedMinutes = estimatedMinutes,
            createdAtEpochMs = createdAtEpochMs,
            isCloudSynced = false
        )
    }
}
