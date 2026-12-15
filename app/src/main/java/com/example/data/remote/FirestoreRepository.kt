package com.example.data.remote

import android.content.Context
import com.example.R
import com.example.model.CustomerProfile
import com.example.model.FulfillmentType
import com.example.model.MenuCategory
import com.example.model.OrderLineItem
import com.example.model.OrderRecord
import com.example.model.OrderStatus
import com.example.model.PaymentMethod
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class FirestoreRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    fun observeProfile(userId: String): Flow<CustomerProfile?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch" }
        val docRef = db.collection("users").document(uid)
        emitAll(
            docRef.snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) null
                    else {
                        val dto = snapshot.toObject(
                            FirestoreCustomerProfile::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                        dto?.let {
                            CustomerProfile(
                                fullName = it.fullName,
                                phone = it.phone,
                                email = it.email,
                                defaultSuburb = it.defaultSuburb,
                                defaultAddress = it.defaultAddress,
                                dietaryNote = it.dietaryNote
                            )
                        }
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.GET, docRef.path)
                    }
                    throw error
                }
        )
    }

    suspend fun saveProfile(userId: String, profile: CustomerProfile): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            val docRef = db.collection("users").document(uid)
            val existing = docRef.get().await()
            val safeName = profile.fullName.trim().ifBlank {
                auth.currentUser?.displayName ?: "Cozy Guest"
            }.take(80)
            val safePhone = profile.phone.trim().take(25)
            val safeEmail = profile.email.trim().take(120)
            val safeSuburb = profile.defaultSuburb.trim().take(80)
            val safeAddress = profile.defaultAddress.trim().take(200)
            val safeDietary = profile.dietaryNote.trim().take(200)

            if (!existing.exists()) {
                val createMap = mapOf(
                    "userId" to uid,
                    "fullName" to safeName,
                    "phone" to safePhone,
                    "email" to safeEmail,
                    "defaultSuburb" to safeSuburb,
                    "defaultAddress" to safeAddress,
                    "dietaryNote" to safeDietary,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(createMap).await()
            } else {
                val updateMap = mapOf(
                    "fullName" to safeName,
                    "phone" to safePhone,
                    "email" to safeEmail,
                    "defaultSuburb" to safeSuburb,
                    "defaultAddress" to safeAddress,
                    "dietaryNote" to safeDietary,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.update(updateMap).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun observeOrders(userId: String): Flow<List<OrderRecord>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch" }
        val path = "users/$uid/orders"
        emitAll(
            db.collection("users").document(uid).collection("orders")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.documents.mapNotNull { doc ->
                        doc.toOrderRecord()
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeOrder(userId: String, orderId: String): Flow<OrderRecord?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch" }
        val docRef = db.collection("users").document(uid).collection("orders").document(orderId)
        emitAll(
            docRef.snapshots()
                .map { doc -> if (doc.exists()) doc.toOrderRecord() else null }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.GET, docRef.path)
                    }
                    throw error
                }
        )
    }

    suspend fun createOrder(userId: String, order: OrderRecord): Result<String> {
        val docId = order.id
        val path = "users/$userId/orders/$docId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            val docRef = db.collection("users").document(uid).collection("orders").document(docId)
            val itemsPayload = order.items.take(25).map { item ->
                mapOf(
                    "productId" to item.productId,
                    "productName" to item.productName,
                    "sizeId" to item.sizeId,
                    "sizeName" to item.sizeName,
                    "extraIds" to item.extraIds,
                    "extrasSummary" to item.extrasSummary,
                    "quantity" to item.quantity,
                    "unitPriceCents" to item.unitPriceCents,
                    "lineTotalCents" to item.lineTotalCents,
                    "specialInstructions" to item.specialInstructions
                )
            }
            val payload = mutableMapOf<String, Any>(
                "orderNumber" to order.orderNumber.take(24),
                "customerName" to order.customerName.trim().take(80),
                "phone" to order.phone.trim().take(25),
                "fulfillmentType" to order.fulfillmentType.firestoreValue,
                "paymentMethod" to order.paymentMethod.firestoreValue,
                "items" to itemsPayload,
                "subtotalCents" to order.subtotalCents,
                "deliveryFeeCents" to order.deliveryFeeCents,
                "totalCents" to order.totalCents,
                "status" to OrderStatus.RECEIVED.firestoreValue,
                "estimatedMinutes" to order.estimatedMinutes.coerceIn(5, 120),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (order.email.isNotBlank()) payload["email"] = order.email.trim().take(120)
            if (order.fulfillmentType == FulfillmentType.DELIVERY) {
                payload["deliveryAddress"] = order.deliveryAddress.trim().take(200)
                payload["suburb"] = order.suburb.trim().take(80)
                if (order.deliveryInstructions.isNotBlank()) {
                    payload["deliveryInstructions"] = order.deliveryInstructions.trim().take(200)
                }
            }
            if (order.orderNotes.isNotBlank()) {
                payload["orderNotes"] = order.orderNotes.trim().take(250)
            }
            docRef.set(payload).await()
            Result.success(docId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateOrderStatus(
        userId: String,
        orderId: String,
        nextStatus: OrderStatus,
        estimatedMinutes: Int
    ): Result<Unit> {
        val path = "users/$userId/orders/$orderId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            val docRef = db.collection("users").document(uid).collection("orders").document(orderId)
            docRef.update(
                mapOf(
                    "status" to nextStatus.firestoreValue,
                    "estimatedMinutes" to estimatedMinutes.coerceIn(0, 120),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    fun observeCategories(userId: String): Flow<List<MenuCategory>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch" }
        val path = "users/$uid/categories"
        emitAll(
            db.collection("users").document(uid).collection("categories")
                .orderBy("sortOrder", Query.Direction.ASCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.documents.mapNotNull { doc ->
                        val dto = doc.toObject(
                            FirestoreCategory::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                        dto?.let {
                            MenuCategory(
                                id = it.id,
                                name = it.name,
                                subtitle = it.subtitle,
                                sortOrder = it.sortOrder.toInt(),
                                enabled = it.enabled
                            )
                        }
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun seedCategoriesIfEmpty(userId: String, defaults: List<MenuCategory>): Result<Unit> {
        val path = "users/$userId/categories"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            val col = db.collection("users").document(uid).collection("categories")
            val existing = col.limit(1).get().await()
            if (existing.isEmpty) {
                val batch = db.batch()
                defaults.forEach { cat ->
                    val ref = col.document(cat.id)
                    batch.set(
                        ref,
                        mapOf(
                            "name" to cat.name.take(40),
                            "subtitle" to cat.subtitle.take(100),
                            "sortOrder" to cat.sortOrder,
                            "enabled" to cat.enabled,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun upsertCategory(userId: String, category: MenuCategory): Result<Unit> {
        val path = "users/$userId/categories/${category.id}"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            val ref = db.collection("users").document(uid).collection("categories").document(category.id)
            val existing = ref.get().await()
            if (!existing.exists()) {
                ref.set(
                    mapOf(
                        "name" to category.name.trim().take(40),
                        "subtitle" to category.subtitle.trim().take(100),
                        "sortOrder" to category.sortOrder.coerceIn(0, 100),
                        "enabled" to category.enabled,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.update(
                    mapOf(
                        "name" to category.name.trim().take(40),
                        "subtitle" to category.subtitle.trim().take(100),
                        "sortOrder" to category.sortOrder.coerceIn(0, 100),
                        "enabled" to category.enabled,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteCategory(userId: String, categoryId: String): Result<Unit> {
        val path = "users/$userId/categories/$categoryId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            db.collection("users").document(uid).collection("categories")
                .document(categoryId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    private fun DocumentSnapshot.toOrderRecord(): OrderRecord? {
        val dto = toObject(
            FirestoreOrder::class.java,
            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
        ) ?: return null
        val mappedItems = dto.items.map { raw ->
            val extraIdsRaw = raw["extraIds"] as? List<*>
            OrderLineItem(
                productId = raw["productId"] as? String ?: "",
                productName = raw["productName"] as? String ?: "Cozy Meal",
                sizeId = raw["sizeId"] as? String ?: "",
                sizeName = raw["sizeName"] as? String ?: "Regular",
                extraIds = extraIdsRaw?.mapNotNull { it as? String } ?: emptyList(),
                extrasSummary = raw["extrasSummary"] as? String ?: "",
                quantity = (raw["quantity"] as? Number)?.toInt() ?: 1,
                unitPriceCents = (raw["unitPriceCents"] as? Number)?.toInt() ?: 0,
                lineTotalCents = (raw["lineTotalCents"] as? Number)?.toInt() ?: 0,
                specialInstructions = raw["specialInstructions"] as? String ?: ""
            )
        }
        return OrderRecord(
            id = dto.id,
            orderNumber = dto.orderNumber,
            customerName = dto.customerName,
            phone = dto.phone,
            email = dto.email,
            fulfillmentType = FulfillmentType.fromRaw(dto.fulfillmentType),
            deliveryAddress = dto.deliveryAddress,
            suburb = dto.suburb,
            deliveryInstructions = dto.deliveryInstructions,
            paymentMethod = PaymentMethod.fromRaw(dto.paymentMethod),
            orderNotes = dto.orderNotes,
            items = mappedItems,
            subtotalCents = dto.subtotalCents.toInt(),
            deliveryFeeCents = dto.deliveryFeeCents.toInt(),
            totalCents = dto.totalCents.toInt(),
            status = OrderStatus.fromRaw(dto.status),
            estimatedMinutes = dto.estimatedMinutes.toInt(),
            createdAtEpochMs = dto.createdAt?.toDate()?.time ?: System.currentTimeMillis(),
            isCloudSynced = true
        )
    }
}
