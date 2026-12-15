package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.local.CoopDatabase
import com.example.data.remote.FirestoreRepository
import com.example.data.repository.CoopRepository
import com.example.ui.components.CoopBottomNavigationBar
import com.example.ui.components.CoopNavigationRail
import com.example.ui.components.MainNavTab
import com.example.ui.screens.CartScreen
import com.example.ui.screens.CategoriesScreen
import com.example.ui.screens.CheckoutScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MenuScreen
import com.example.ui.screens.OrderConfirmationScreen
import com.example.ui.screens.OrderHistoryScreen
import com.example.ui.screens.OrderTrackingScreen
import com.example.ui.screens.ProductDetailScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.RestaurantInfoScreen
import com.example.ui.screens.WelcomeScreen
import com.example.ui.theme.CozyCoopTheme
import com.example.viewmodel.CoopViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

object CoopRoutes {
    const val WELCOME = "welcome"
    const val HOME = "home"
    const val CATEGORIES = "categories"
    const val MENU = "menu"
    const val ORDERS = "orders"
    const val PROFILE = "profile"
    const val PRODUCT_DETAIL = "product/{productId}"
    const val CART = "cart"
    const val CHECKOUT = "checkout"
    const val ORDER_CONFIRMATION = "order_confirmation/{orderId}"
    const val ORDER_TRACKING = "order_tracking/{orderId}"
    const val RESTAURANT_INFO = "restaurant_info"

    fun productDetail(productId: String) = "product/$productId"
    fun orderConfirmation(orderId: String) = "order_confirmation/$orderId"
    fun orderTracking(orderId: String) = "order_tracking/$orderId"
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            CozyCoopTheme {
                CozyCoopRootApp()
            }
        }
    }
}

@Composable
fun CozyCoopRootApp() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var guestSessionActive by rememberSaveable { mutableStateOf(false) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
            if (auth.currentUser != null) {
                guestSessionActive = false
            }
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null && !guestSessionActive) {
        WelcomeScreen(
            onAuthSuccess = { currentUser = Firebase.auth.currentUser },
            onContinueAsGuest = { guestSessionActive = true }
        )
    } else {
        val uid = user?.uid
        val sessionKey = uid ?: "guest"
        key(sessionKey) {
            val coopViewModel: CoopViewModel = viewModel(
                key = sessionKey,
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY]) {
                            "APPLICATION_KEY missing from CreationExtras"
                        }
                        val localDb = CoopDatabase.getInstance(app)
                        val firestoreRepo = if (!uid.isNullOrBlank()) {
                            val databaseId = app.getString(R.string.firestore_database_id)
                            FirestoreRepository(FirebaseFirestore.getInstance(databaseId))
                        } else {
                            null
                        }
                        val repo = CoopRepository(
                            cartDao = localDb.cartDao(),
                            localCategoryDao = localDb.localCategoryDao(),
                            guestOrderDao = localDb.guestOrderDao(),
                            firestoreRepository = firestoreRepo,
                            currentUserId = uid
                        )
                        CoopViewModel(
                            repository = repo,
                            currentUserId = uid,
                            accountDisplayName = user?.displayName ?: "",
                            accountEmail = user?.email ?: ""
                        )
                    }
                }
            )
            CozyCoopAppShell(
                viewModel = coopViewModel,
                onPromptSignIn = { guestSessionActive = false },
                onSignedOut = {
                    currentUser = null
                    guestSessionActive = false
                }
            )
        }
    }
}

@Composable
fun CozyCoopAppShell(
    viewModel: CoopViewModel,
    onPromptSignIn: () -> Unit,
    onSignedOut: () -> Unit
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val snackbarHostState = remember { SnackbarHostState() }
    val feedback by viewModel.feedbackMessage.collectAsStateWithLifecycle()

    LaunchedEffect(feedback) {
        feedback?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearFeedback()
        }
    }

    val topLevelRoutes = remember {
        setOf(
            CoopRoutes.HOME,
            CoopRoutes.CATEGORIES,
            CoopRoutes.MENU,
            CoopRoutes.ORDERS,
            CoopRoutes.PROFILE
        )
    }
    val showTopLevelNav = currentRoute in topLevelRoutes

    val navigateToTab: (MainNavTab) -> Unit = { tab ->
        navController.navigate(tab.route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            contentWindowInsets = WindowInsets.safeContentOrDefault(),
            bottomBar = {
                if (showTopLevelNav && !useRail) {
                    CoopBottomNavigationBar(
                        currentRoute = currentRoute,
                        onNavigateTab = navigateToTab
                    )
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (showTopLevelNav && useRail) {
                    CoopNavigationRail(
                        currentRoute = currentRoute,
                        onNavigateTab = navigateToTab
                    )
                }

                NavHost(
                    navController = navController,
                    startDestination = CoopRoutes.HOME,
                    modifier = Modifier.weight(1f)
                ) {
                    composable(CoopRoutes.HOME) {
                        HomeScreen(
                            viewModel = viewModel,
                            onOpenProduct = { productId ->
                                navController.navigate(CoopRoutes.productDetail(productId))
                            },
                            onOpenCart = { navController.navigate(CoopRoutes.CART) },
                            onOpenCategoryMenu = { catId ->
                                viewModel.selectCategory(catId)
                                navigateToTab(MainNavTab.MENU)
                            },
                            onOpenCategoriesManager = { navigateToTab(MainNavTab.CATEGORIES) },
                            onOpenRestaurantInfo = { navController.navigate(CoopRoutes.RESTAURANT_INFO) },
                            onPromptSignIn = onPromptSignIn
                        )
                    }

                    composable(CoopRoutes.CATEGORIES) {
                        CategoriesScreen(
                            viewModel = viewModel,
                            onSelectCategory = { catId ->
                                viewModel.selectCategory(catId)
                                navigateToTab(MainNavTab.MENU)
                            },
                            onOpenCart = { navController.navigate(CoopRoutes.CART) }
                        )
                    }

                    composable(CoopRoutes.MENU) {
                        MenuScreen(
                            viewModel = viewModel,
                            onOpenProduct = { productId ->
                                navController.navigate(CoopRoutes.productDetail(productId))
                            },
                            onOpenCart = { navController.navigate(CoopRoutes.CART) }
                        )
                    }

                    composable(CoopRoutes.ORDERS) {
                        OrderHistoryScreen(
                            viewModel = viewModel,
                            onTrackOrder = { orderId ->
                                navController.navigate(CoopRoutes.orderTracking(orderId))
                            },
                            onReorderToCart = { navController.navigate(CoopRoutes.CART) },
                            onBrowseMenu = { navigateToTab(MainNavTab.MENU) },
                            onOpenCart = { navController.navigate(CoopRoutes.CART) }
                        )
                    }

                    composable(CoopRoutes.PROFILE) {
                        ProfileScreen(
                            viewModel = viewModel,
                            onOpenOrderHistory = { navigateToTab(MainNavTab.ORDERS) },
                            onOpenCategoriesManager = { navigateToTab(MainNavTab.CATEGORIES) },
                            onOpenRestaurantInfo = { navController.navigate(CoopRoutes.RESTAURANT_INFO) },
                            onAuthSuccess = { /* AuthStateListener switches uid session automatically */ },
                            onSignedOut = onSignedOut
                        )
                    }

                    composable(
                        route = CoopRoutes.PRODUCT_DETAIL,
                        arguments = listOf(navArgument("productId") { type = NavType.StringType })
                    ) { entry ->
                        val productId = entry.arguments?.getString("productId") ?: ""
                        ProductDetailScreen(
                            productId = productId,
                            viewModel = viewModel,
                            onBack = { navController.popBackStack() },
                            onAddedToCart = { navController.navigate(CoopRoutes.CART) }
                        )
                    }

                    composable(CoopRoutes.CART) {
                        CartScreen(
                            viewModel = viewModel,
                            onBack = { navController.popBackStack() },
                            onBrowseMenu = {
                                navController.popBackStack()
                                navigateToTab(MainNavTab.MENU)
                            },
                            onProceedToCheckout = { navController.navigate(CoopRoutes.CHECKOUT) }
                        )
                    }

                    composable(CoopRoutes.CHECKOUT) {
                        CheckoutScreen(
                            viewModel = viewModel,
                            onBack = { navController.popBackStack() },
                            onPromptSignIn = onPromptSignIn,
                            onOrderPlaced = { order ->
                                navController.navigate(CoopRoutes.orderConfirmation(order.id)) {
                                    popUpTo(CoopRoutes.HOME)
                                }
                            }
                        )
                    }

                    composable(
                        route = CoopRoutes.ORDER_CONFIRMATION,
                        arguments = listOf(navArgument("orderId") { type = NavType.StringType })
                    ) { entry ->
                        val orderId = entry.arguments?.getString("orderId") ?: ""
                        OrderConfirmationScreen(
                            orderId = orderId,
                            viewModel = viewModel,
                            onTrackOrder = { id ->
                                navController.navigate(CoopRoutes.orderTracking(id))
                            },
                            onBackHome = {
                                navController.popBackStack(CoopRoutes.HOME, inclusive = false)
                            }
                        )
                    }

                    composable(
                        route = CoopRoutes.ORDER_TRACKING,
                        arguments = listOf(navArgument("orderId") { type = NavType.StringType })
                    ) { entry ->
                        val orderId = entry.arguments?.getString("orderId") ?: ""
                        OrderTrackingScreen(
                            orderId = orderId,
                            viewModel = viewModel,
                            onBack = { navController.popBackStack() },
                            onOpenRestaurantInfo = { navController.navigate(CoopRoutes.RESTAURANT_INFO) }
                        )
                    }

                    composable(CoopRoutes.RESTAURANT_INFO) {
                        RestaurantInfoScreen(
                            onBack = { navController.popBackStack() }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WindowInsets.Companion.safeContentOrDefault(): WindowInsets =
    WindowInsets(0, 0, 0, 0)
