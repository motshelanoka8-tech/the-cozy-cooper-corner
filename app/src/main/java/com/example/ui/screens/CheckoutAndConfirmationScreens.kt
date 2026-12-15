package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeliveryDining
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.FulfillmentType
import com.example.model.OrderPricingEngine
import com.example.model.OrderRecord
import com.example.model.PaymentMethod
import com.example.model.formatZar
import com.example.ui.theme.HerbSuccessContainer
import com.example.ui.theme.HerbSuccessGreen
import com.example.viewmodel.CoopViewModel
import com.example.viewmodel.UiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CheckoutScreen(
    viewModel: CoopViewModel,
    onBack: () -> Unit,
    onPromptSignIn: () -> Unit,
    onOrderPlaced: (OrderRecord) -> Unit
) {
    val form by viewModel.checkoutForm.collectAsStateWithLifecycle()
    val cartItems by viewModel.cartItems.collectAsStateWithLifecycle()
    val quote = remember(cartItems, form.fulfillmentType) {
        OrderPricingEngine.calculateQuote(cartItems, form.fulfillmentType)
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("Checkout") },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("checkout_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 6.dp,
                shadowElevation = 8.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Button(
                        onClick = { viewModel.submitOrder(onOrderPlaced) },
                        enabled = cartItems.isNotEmpty() && !form.isSubmitting,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("place_order_button")
                    ) {
                        if (form.isSubmitting) {
                            CircularProgressIndicator(
                                color = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(22.dp),
                                strokeWidth = 2.5.dp
                            )
                        } else {
                            Text(
                                text = "Place Order • ${formatZar(quote.totalCents)}",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (!viewModel.isSignedIn) {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Guest Checkout",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = "Or sign in with Google to save & sync your order in the cloud.",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                            TextButton(onClick = onPromptSignIn) {
                                Text("Sign In")
                            }
                        }
                    }
                }
            }

            if (cartItems.isEmpty()) {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Your cart is currently empty. Add a meal before placing an order.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }
            }

            form.errorMessage?.let { err ->
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = err,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }
            }

            // Fulfillment Type
            item {
                Text("Collection or Delivery", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FulfillmentOptionCard(
                        title = "Delivery",
                        subtitle = if (quote.subtotalCents >= quote.freeDeliveryThresholdCents) "Free (>= R350)" else "R35.00 fee",
                        icon = Icons.Filled.DeliveryDining,
                        selected = form.fulfillmentType == FulfillmentType.DELIVERY,
                        onClick = {
                            viewModel.updateCheckoutForm { it.copy(fulfillmentType = FulfillmentType.DELIVERY) }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("fulfillment_delivery")
                    )
                    FulfillmentOptionCard(
                        title = "Collection",
                        subtitle = "Free • Rosebank",
                        icon = Icons.Filled.Storefront,
                        selected = form.fulfillmentType == FulfillmentType.COLLECTION,
                        onClick = {
                            viewModel.updateCheckoutForm { it.copy(fulfillmentType = FulfillmentType.COLLECTION) }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("fulfillment_collection")
                    )
                }
            }

            // Customer Details
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("Customer Details", style = MaterialTheme.typography.titleMedium)
                        OutlinedTextField(
                            value = form.fullName,
                            onValueChange = { v -> viewModel.updateCheckoutForm { it.copy(fullName = v) } },
                            label = { Text("Full Name *") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("checkout_full_name")
                        )
                        OutlinedTextField(
                            value = form.phone,
                            onValueChange = { v -> viewModel.updateCheckoutForm { it.copy(phone = v) } },
                            label = { Text("Phone Number * (e.g. 082 123 4567)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("checkout_phone")
                        )
                        OutlinedTextField(
                            value = form.email,
                            onValueChange = { v -> viewModel.updateCheckoutForm { it.copy(email = v) } },
                            label = { Text("Email Address (Optional)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("checkout_email")
                        )
                    }
                }
            }

            // Delivery Address Details
            if (form.fulfillmentType == FulfillmentType.DELIVERY) {
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text("Delivery Address", style = MaterialTheme.typography.titleMedium)
                            OutlinedTextField(
                                value = form.deliveryAddress,
                                onValueChange = { v -> viewModel.updateCheckoutForm { it.copy(deliveryAddress = v) } },
                                label = { Text("Street Address *") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("checkout_address")
                            )
                            OutlinedTextField(
                                value = form.suburb,
                                onValueChange = { v -> viewModel.updateCheckoutForm { it.copy(suburb = v) } },
                                label = { Text("Suburb * (e.g. Rosebank, Sandton, Melville)") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("checkout_suburb")
                            )
                            OutlinedTextField(
                                value = form.deliveryInstructions,
                                onValueChange = { v -> viewModel.updateCheckoutForm { it.copy(deliveryInstructions = v) } },
                                label = { Text("Delivery Instructions (Gate code, complex unit)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }

            // Payment Method & Special Order Notes
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("Payment Method", style = MaterialTheme.typography.titleMedium)
                        PaymentMethod.entries.forEach { method ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        viewModel.updateCheckoutForm { it.copy(paymentMethod = method) }
                                    }
                                    .padding(vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = form.paymentMethod == method,
                                    onClick = {
                                        viewModel.updateCheckoutForm { it.copy(paymentMethod = method) }
                                    }
                                )
                                Column {
                                    Text(method.label, style = MaterialTheme.typography.bodyLarge)
                                    Text(
                                        method.subtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        OutlinedTextField(
                            value = form.orderNotes,
                            onValueChange = { v -> viewModel.updateCheckoutForm { it.copy(orderNotes = v) } },
                            label = { Text("Special Order Notes (Optional)") },
                            placeholder = { Text("Extra serviettes, cutlery, allergies...") },
                            minLines = 2,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            // Validated Totals Card
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("Verified Order Summary", style = MaterialTheme.typography.titleMedium)
                        cartItems.forEach { item ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "${item.quantity}x ${item.product.name} (${item.selectedSize.name})",
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = formatZar(item.lineTotalCents),
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                        HorizontalDivider()
                        PriceSummaryRow("Subtotal", formatZar(quote.subtotalCents))
                        PriceSummaryRow(
                            "Delivery Charge",
                            if (quote.deliveryFeeCents == 0) "FREE" else formatZar(quote.deliveryFeeCents)
                        )
                        HorizontalDivider()
                        PriceSummaryRow("Total (ZAR)", formatZar(quote.totalCents), bold = true)
                    }
                }
            }
        }
    }
}

@Composable
private fun FulfillmentOptionCard(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
        ),
        modifier = modifier.clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OrderConfirmationScreen(
    orderId: String,
    viewModel: CoopViewModel,
    onTrackOrder: (String) -> Unit,
    onBackHome: () -> Unit
) {
    val orderState by viewModel.observeOrder(orderId).collectAsStateWithLifecycle(initialValue = UiState.Loading)

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("Order Confirmed") },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(20.dp),
            contentAlignment = Alignment.Center
        ) {
            when (val state = orderState) {
                UiState.Loading -> CircularProgressIndicator()
                is UiState.Error -> {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(state.message, color = MaterialTheme.colorScheme.error)
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(onClick = onBackHome) { Text("Back to Home") }
                    }
                }
                is UiState.Success -> {
                    val order = state.data
                    if (order == null) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("Order details saved.", style = MaterialTheme.typography.titleMedium)
                            Spacer(modifier = Modifier.height(12.dp))
                            Button(onClick = onBackHome) { Text("Back to Home") }
                        }
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .navigationBarsPadding(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(86.dp)
                                    .clip(CircleShape)
                                    .background(HerbSuccessContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.CheckCircle,
                                    contentDescription = "Order confirmed",
                                    tint = HerbSuccessGreen,
                                    modifier = Modifier.size(50.dp)
                                )
                            }

                            Text(
                                text = "Thank You, ${order.customerName}!",
                                style = MaterialTheme.typography.headlineMedium,
                                textAlign = TextAlign.Center
                            )

                            Text(
                                text = "Your order ${order.orderNumber} has been sent to The Cozy Coop Corner kitchen. Estimated time: ${order.estimatedMinutes} mins.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )

                            Card(
                                shape = RoundedCornerShape(20.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    PriceSummaryRow("Order Number", order.orderNumber)
                                    PriceSummaryRow("Fulfillment", order.fulfillmentType.label)
                                    PriceSummaryRow("Payment", order.paymentMethod.label)
                                    HorizontalDivider()
                                    PriceSummaryRow("Total (ZAR)", formatZar(order.totalCents), bold = true)
                                }
                            }

                            Button(
                                onClick = { onTrackOrder(order.id) },
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(54.dp)
                                    .testTag("track_order_button")
                            ) {
                                Icon(Icons.Filled.LocalShipping, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Track Live Order", style = MaterialTheme.typography.labelLarge)
                            }

                            OutlinedButton(
                                onClick = onBackHome,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                            ) {
                                Text("Back to Home")
                            }
                        }
                    }
                }
            }
        }
    }
}
