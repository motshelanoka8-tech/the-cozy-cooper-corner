package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.repository.CoopRepository
import com.example.model.CartItem
import com.example.model.CustomerProfile
import com.example.model.DemoMenuCatalog
import com.example.model.FulfillmentType
import com.example.model.MenuCategory
import com.example.model.MenuProduct
import com.example.model.OrderPricingEngine
import com.example.model.OrderPricingQuote
import com.example.model.OrderRecord
import com.example.model.PaymentMethod
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

data class CheckoutFormState(
    val fullName: String = "",
    val phone: String = "",
    val email: String = "",
    val fulfillmentType: FulfillmentType = FulfillmentType.DELIVERY,
    val deliveryAddress: String = "",
    val suburb: String = "",
    val deliveryInstructions: String = "",
    val paymentMethod: PaymentMethod = PaymentMethod.CARD_ON_DELIVERY,
    val orderNotes: String = "",
    val isSubmitting: Boolean = false,
    val errorMessage: String? = null
)

class CoopViewModel(
    private val repository: CoopRepository,
    val currentUserId: String?,
    val accountDisplayName: String,
    val accountEmail: String
) : ViewModel() {

    val isSignedIn: Boolean get() = !currentUserId.isNullOrBlank()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedCategoryId = MutableStateFlow<String?>(null)
    val selectedCategoryId: StateFlow<String?> = _selectedCategoryId.asStateFlow()

    private val _checkoutForm = MutableStateFlow(
        CheckoutFormState(
            fullName = accountDisplayName,
            email = accountEmail
        )
    )
    val checkoutForm: StateFlow<CheckoutFormState> = _checkoutForm.asStateFlow()

    private val _feedbackMessage = MutableStateFlow<String?>(null)
    val feedbackMessage: StateFlow<String?> = _feedbackMessage.asStateFlow()

    val cartItems: StateFlow<List<CartItem>> = repository.observeCart()
        .catch { e ->
            if (e is CancellationException) throw e
            Log.w(TAG, "Cart stream error", e)
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val cartItemCount: StateFlow<Int> = cartItems
        .map { items -> items.sumOf { it.quantity } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), 0)

    val categoriesState: StateFlow<UiState<List<MenuCategory>>> = repository.observeCategories()
        .map<List<MenuCategory>, UiState<List<MenuCategory>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val root = firestoreError ?: error
            Log.w(TAG, "Error observing categories", root)
            emit(UiState.Success(DemoMenuCatalog.defaultCategories))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val ordersState: StateFlow<UiState<List<OrderRecord>>> = repository.observeOrders()
        .map<List<OrderRecord>, UiState<List<OrderRecord>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val root = firestoreError ?: error
            Log.w(TAG, "Error observing orders", root)
            emit(UiState.Error(root.message ?: "Unable to load order history"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val profileState: StateFlow<UiState<CustomerProfile>> = repository.observeProfile(
        defaultName = accountDisplayName,
        defaultEmail = accountEmail
    )
        .map<CustomerProfile, UiState<CustomerProfile>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val root = firestoreError ?: error
            Log.w(TAG, "Error observing profile", root)
            emit(UiState.Error(root.message ?: "Unable to load profile"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val filteredProducts: StateFlow<List<MenuProduct>> = combine(
        searchQuery,
        selectedCategoryId,
        categoriesState
    ) { query, catId, catState ->
        val activeCategoryIds = when (catState) {
            is UiState.Success -> catState.data.filter { it.enabled }.map { it.id }.toSet()
            else -> DemoMenuCatalog.defaultCategories.map { it.id }.toSet()
        }
        DemoMenuCatalog.products.filter { product ->
            val matchesEnabledCat = product.categoryId in activeCategoryIds ||
                DemoMenuCatalog.defaultCategories.none { it.id == product.categoryId }
            val matchesCat = catId == null || product.categoryId == catId
            val trimmed = query.trim()
            val matchesQuery = trimmed.isEmpty() ||
                product.name.contains(trimmed, ignoreCase = true) ||
                product.description.contains(trimmed, ignoreCase = true)
            matchesEnabledCat && matchesCat && matchesQuery
        }
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
        DemoMenuCatalog.products
    )

    init {
        viewModelScope.launch {
            repository.ensureCategoriesSeeded()
        }
        viewModelScope.launch {
            profileState.collect { state ->
                if (state is UiState.Success) {
                    val saved = state.data
                    _checkoutForm.value = _checkoutForm.value.let { current ->
                        current.copy(
                            fullName = current.fullName.ifBlank { saved.fullName.ifBlank { accountDisplayName } },
                            phone = current.phone.ifBlank { saved.phone },
                            email = current.email.ifBlank { saved.email.ifBlank { accountEmail } },
                            deliveryAddress = current.deliveryAddress.ifBlank { saved.defaultAddress },
                            suburb = current.suburb.ifBlank { saved.defaultSuburb },
                            orderNotes = current.orderNotes.ifBlank { saved.dietaryNote }
                        )
                    }
                }
            }
        }
    }

    fun observeOrder(orderId: String): Flow<UiState<OrderRecord?>> =
        repository.observeOrder(orderId)
            .map<OrderRecord?, UiState<OrderRecord?>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val root = firestoreError ?: error
                Log.w(TAG, "Error observing order $orderId", root)
                emit(UiState.Error(root.message ?: "Unable to track order"))
            }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun selectCategory(categoryId: String?) {
        _selectedCategoryId.value = categoryId
    }

    fun clearFeedback() {
        _feedbackMessage.value = null
    }

    fun addToCart(
        product: MenuProduct,
        sizeId: String,
        extraIds: List<String>,
        quantity: Int,
        specialInstructions: String
    ) {
        if (!product.available) {
            _feedbackMessage.value = "${product.name} is currently sold out."
            return
        }
        viewModelScope.launch {
            repository.addToCart(product, sizeId, extraIds, quantity, specialInstructions)
            _feedbackMessage.value = "Added ${product.name} to your cart"
        }
    }

    fun updateCartQuantity(rowId: Long, quantity: Int) {
        viewModelScope.launch {
            repository.updateCartQuantity(rowId, quantity)
        }
    }

    fun removeCartItem(rowId: Long) {
        viewModelScope.launch {
            repository.removeCartItem(rowId)
        }
    }

    fun pricingQuote(fulfillmentType: FulfillmentType): OrderPricingQuote =
        OrderPricingEngine.calculateQuote(cartItems.value, fulfillmentType)

    fun updateCheckoutForm(transform: (CheckoutFormState) -> CheckoutFormState) {
        _checkoutForm.value = transform(_checkoutForm.value.copy(errorMessage = null))
    }

    fun submitOrder(onOrderPlaced: (OrderRecord) -> Unit) {
        val form = _checkoutForm.value
        val items = cartItems.value
        if (items.isEmpty()) {
            _checkoutForm.value = form.copy(errorMessage = "Your cart is empty. Add a meal first.")
            return
        }
        if (form.fullName.trim().length < 2) {
            _checkoutForm.value = form.copy(errorMessage = "Please enter your full name.")
            return
        }
        val cleanPhone = form.phone.trim()
        if (cleanPhone.length < 7) {
            _checkoutForm.value = form.copy(errorMessage = "Please enter a valid South African phone number.")
            return
        }
        if (form.fulfillmentType == FulfillmentType.DELIVERY) {
            if (form.deliveryAddress.trim().length < 4) {
                _checkoutForm.value = form.copy(errorMessage = "Please enter your street delivery address.")
                return
            }
            if (form.suburb.trim().length < 2) {
                _checkoutForm.value = form.copy(errorMessage = "Please enter your delivery suburb.")
                return
            }
        }

        _checkoutForm.value = form.copy(isSubmitting = true, errorMessage = null)
        viewModelScope.launch {
            val result = repository.placeOrder(
                cartItems = items,
                customerName = form.fullName,
                phone = cleanPhone,
                email = form.email,
                fulfillmentType = form.fulfillmentType,
                deliveryAddress = form.deliveryAddress,
                suburb = form.suburb,
                deliveryInstructions = form.deliveryInstructions,
                paymentMethod = form.paymentMethod,
                orderNotes = form.orderNotes
            )
            result.fold(
                onSuccess = { placedOrder ->
                    // Save customer defaults automatically for next order
                    repository.saveProfile(
                        CustomerProfile(
                            fullName = form.fullName,
                            phone = cleanPhone,
                            email = form.email,
                            defaultSuburb = form.suburb,
                            defaultAddress = form.deliveryAddress,
                            dietaryNote = form.orderNotes
                        )
                    )
                    _checkoutForm.value = _checkoutForm.value.copy(
                        isSubmitting = false,
                        deliveryInstructions = "",
                        errorMessage = null
                    )
                    onOrderPlaced(placedOrder)
                },
                onFailure = { err ->
                    _checkoutForm.value = _checkoutForm.value.copy(
                        isSubmitting = false,
                        errorMessage = err.localizedMessage ?: "Failed to place order. Please try again."
                    )
                }
            )
        }
    }

    fun saveProfile(profile: CustomerProfile, onComplete: (Boolean) -> Unit = {}) {
        viewModelScope.launch {
            val result = repository.saveProfile(profile)
            result.fold(
                onSuccess = {
                    _feedbackMessage.value = "Profile details saved"
                    onComplete(true)
                },
                onFailure = { err ->
                    _feedbackMessage.value = err.localizedMessage ?: "Could not save profile"
                    onComplete(false)
                }
            )
        }
    }

    fun saveCategory(category: MenuCategory) {
        viewModelScope.launch {
            val res = repository.saveCategory(category)
            res.fold(
                onSuccess = { _feedbackMessage.value = "Category \"${category.name}\" saved" },
                onFailure = { err -> _feedbackMessage.value = err.localizedMessage ?: "Failed to save category" }
            )
        }
    }

    fun deleteCategory(categoryId: String) {
        viewModelScope.launch {
            val res = repository.deleteCategory(categoryId)
            res.fold(
                onSuccess = { _feedbackMessage.value = "Category removed" },
                onFailure = { err -> _feedbackMessage.value = err.localizedMessage ?: "Failed to remove category" }
            )
        }
    }

    fun advanceOrderStage(order: OrderRecord) {
        viewModelScope.launch {
            val res = repository.advanceOrderStage(order)
            res.onFailure { err ->
                _feedbackMessage.value = err.localizedMessage ?: "Could not update order stage"
            }
        }
    }

    fun cancelOrder(order: OrderRecord) {
        viewModelScope.launch {
            val res = repository.cancelOrder(order)
            res.fold(
                onSuccess = { _feedbackMessage.value = "Order ${order.orderNumber} cancelled" },
                onFailure = { err -> _feedbackMessage.value = err.localizedMessage ?: "Cannot cancel order" }
            )
        }
    }

    fun reorder(order: OrderRecord, onDone: () -> Unit) {
        viewModelScope.launch {
            repository.reorderItems(order)
            _feedbackMessage.value = "Items from ${order.orderNumber} added to cart"
            onDone()
        }
    }

    private companion object {
        const val TAG = "CoopViewModel"
        const val STOP_TIMEOUT_MS = 5000L
    }
}
