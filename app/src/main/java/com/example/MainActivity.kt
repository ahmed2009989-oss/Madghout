package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.RestaurantMenu
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.RestaurantMenu
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.LocalOrderStore
import com.example.data.OrderRepository
import com.example.ui.AppTab
import com.example.ui.OrderViewModel
import com.example.ui.UiState
import com.example.ui.screens.AccountScreen
import com.example.ui.screens.AdminPortalScreen
import com.example.ui.screens.BrandSplashScreen
import com.example.ui.screens.CartCheckoutSheet
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MenuScreen
import com.example.ui.screens.OnboardingCarouselScreen
import com.example.ui.screens.OrdersAndTrackingScreen
import com.example.ui.signOutUser
import com.example.ui.theme.MadghoutAlefTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MadghoutAlefTheme {
                DeliveryAppRoot()
            }
        }
    }
}

@Composable
private fun DeliveryAppRoot() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val auth = remember {
        try { Firebase.auth } catch (_: Exception) { null }
    }

    var currentUser by remember { mutableStateOf(auth?.currentUser) }
    DisposableEffect(auth) {
        val listener = FirebaseAuth.AuthStateListener { a -> currentUser = a.currentUser }
        auth?.addAuthStateListener(listener)
        onDispose { auth?.removeAuthStateListener(listener) }
    }

    val vm: OrderViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val repo = try {
                    val databaseId = app.getString(R.string.firestore_database_id)
                    val db = FirebaseFirestore.getInstance(databaseId)
                    auth?.let { OrderRepository(db, it) }
                } catch (_: Exception) {
                    null
                }
                OrderViewModel(
                    localStore = LocalOrderStore(app),
                    repository = repo,
                    auth = auth,
                )
            }
        },
    )

    LaunchedEffect(currentUser?.uid) {
        if (currentUser != null) {
            vm.startCloudSyncIfSignedIn()
        }
    }

    var splashDone by remember { mutableStateOf(false) }
    val onboardingDone by vm.onboardingDone.collectAsStateWithLifecycle()
    val adminPortalOpen by vm.adminPortalOpen.collectAsStateWithLifecycle()
    val adminAuthenticated by vm.adminAuthenticated.collectAsStateWithLifecycle()
    val adminUsername by vm.adminUsername.collectAsStateWithLifecycle()
    val adminTrackingOrderId by vm.adminTrackingOrderId.collectAsStateWithLifecycle()

    val selectedTab by vm.selectedTab.collectAsStateWithLifecycle()
    val selectedCategory by vm.selectedCategory.collectAsStateWithLifecycle()
    val searchQuery by vm.searchQuery.collectAsStateWithLifecycle()
    val selectedBranch by vm.selectedBranch.collectAsStateWithLifecycle()
    val deliveryRadiusKm by vm.deliveryRadiusKm.collectAsStateWithLifecycle()
    val menuItems by vm.menuItems.collectAsStateWithLifecycle()
    val availableMenuItems = remember(menuItems) { menuItems.filter { it.available } }
    val cart by vm.cart.collectAsStateWithLifecycle()
    val draft by vm.draft.collectAsStateWithLifecycle()
    val activeOrderId by vm.activeOrderId.collectAsStateWithLifecycle()
    val isSubmitting by vm.isSubmitting.collectAsStateWithLifecycle()
    val ordersState by vm.ordersState.collectAsStateWithLifecycle()
    val userProfile by vm.userProfile.collectAsStateWithLifecycle()
    val snackbarMsg by vm.snackbarMessage.collectAsStateWithLifecycle()

    var cartSheetOpen by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(snackbarMsg) {
        val msg = snackbarMsg
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            vm.clearSnackbar()
        }
    }

    if (!splashDone) {
        BrandSplashScreen(onFinished = { splashDone = true })
        return
    }

    if (!onboardingDone) {
        OnboardingCarouselScreen(onFinish = vm::completeOnboarding)
        return
    }

    if (adminPortalOpen) {
        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            containerColor = MaterialTheme.colorScheme.background,
        ) { innerPadding ->
            Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                AdminPortalScreen(
                    isAuthenticated = adminAuthenticated,
                    currentUsername = adminUsername,
                    ordersState = ordersState,
                    menuItems = menuItems,
                    activeBranch = selectedBranch,
                    deliveryRadiusKm = deliveryRadiusKm,
                    trackingOrderId = adminTrackingOrderId,
                    onLogin = vm::loginAdmin,
                    onLogout = vm::logoutAdmin,
                    onClosePortal = vm::closeAdminPortal,
                    onUpdateCredentials = vm::updateAdminCredentials,
                    onUpdateDeliveryRadius = vm::updateDeliveryRadius,
                    onAdvanceStatus = vm::advanceOrderStatus,
                    onUpdateDriverTrackingUrl = vm::updateDriverTrackingUrl,
                    onRejectOrder = vm::rejectOrderByAdmin,
                    onWhatsAppSent = vm::markSentViaWhatsApp,
                    onOpenTracking = vm::openAdminOrderTracking,
                    onPersistPickedImage = vm::persistPickedMenuImage,
                    onSaveMenuItem = vm::saveMenuItem,
                    onDeleteMenuItem = vm::deleteMenuItem,
                    onToggleMenuItemAvailability = vm::toggleMenuItemAvailability,
                    onResetMenu = vm::resetMenuToDefault,
                )
            }
        }
        return
    }

    val ordersList = (ordersState as? UiState.Success)?.data.orEmpty()
    val activeOrder = ordersList.firstOrNull { !it.parsedStatus.terminal() }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            containerColor = MaterialTheme.colorScheme.background,
            bottomBar = {
                if (!useRail) {
                    NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                        AppTab.entries.forEach { tab ->
                            val selected = tab == selectedTab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { vm.selectTab(tab) },
                                icon = {
                                    TabIconWithBadge(
                                        tab = tab,
                                        selected = selected,
                                        hasActiveOrder = activeOrder != null,
                                    )
                                },
                                label = { Text(stringResource(tabLabelRes(tab))) },
                                modifier = Modifier.testTag("nav_${tab.name.lowercase()}"),
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (useRail) {
                    NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
                        AppTab.entries.forEach { tab ->
                            val selected = tab == selectedTab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { vm.selectTab(tab) },
                                icon = {
                                    TabIconWithBadge(
                                        tab = tab,
                                        selected = selected,
                                        hasActiveOrder = activeOrder != null,
                                    )
                                },
                                label = { Text(stringResource(tabLabelRes(tab))) },
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    when (selectedTab) {
                        AppTab.HOME -> {
                            val activeAddr = draft.addressText.ifBlank { userProfile?.addressText.orEmpty() }
                            val customerAddressLabel = remember(activeAddr) {
                                com.example.data.WhatsAppAndGeoUtils.extractDistrictLabel(activeAddr)
                            }
                            HomeScreen(
                                menuItems = availableMenuItems,
                                selectedBranch = selectedBranch,
                                customerAddressLabel = customerAddressLabel,
                                cart = cart,
                                activeOrder = activeOrder,
                                onOpenCategory = vm::openMenuCategory,
                                onOpenSearch = vm::openMenuSearch,
                                onQuickAdd = { item -> vm.addToCart(item) },
                                onOpenCart = { cartSheetOpen = true },
                                onOpenActiveOrder = { order ->
                                    vm.openOrderDetail(order.id)
                                    vm.selectTab(AppTab.ORDERS)
                                },
                                onOpenLocationSettings = { vm.selectTab(AppTab.SETTINGS) },
                            )
                        }

                        AppTab.MENU -> MenuScreen(
                            menuItems = availableMenuItems,
                            selectedBranch = selectedBranch,
                            deliveryRadiusKm = deliveryRadiusKm,
                            selectedCategory = selectedCategory,
                            searchQuery = searchQuery,
                            cart = cart,
                            activeOrder = activeOrder,
                            onCategorySelected = vm::selectCategory,
                            onSearchChanged = vm::updateSearch,
                            onBranchSelected = vm::selectBranch,
                            onAddToCart = vm::addToCart,
                            onUpdateCartQty = vm::updateCartQty,
                            onOpenCart = { cartSheetOpen = true },
                            onOpenActiveOrder = { order ->
                                vm.openOrderDetail(order.id)
                                vm.selectTab(AppTab.ORDERS)
                            },
                        )

                        AppTab.ORDERS -> OrdersAndTrackingScreen(
                            ordersState = ordersState,
                            activeOrderId = activeOrderId,
                            onSelectOrder = vm::openOrderDetail,
                            onWhatsAppSent = vm::markSentViaWhatsApp,
                            onCancelOrder = vm::cancelOrderByCustomer,
                            onSubmitRating = vm::submitRating,
                            onGoToMenu = { vm.selectTab(AppTab.MENU) },
                        )

                        AppTab.SETTINGS -> AccountScreen(
                            userEmail = currentUser?.email,
                            userProfile = userProfile,
                            selectedBranch = selectedBranch,
                            onSaveProfile = vm::saveProfile,
                            onAuthSuccess = {
                                currentUser = auth?.currentUser
                                vm.startCloudSyncIfSignedIn()
                            },
                            onShowMessage = vm::showMessage,
                            onSignOut = {
                                signOutUser(credentialManager, scope) {
                                    currentUser = null
                                }
                            },
                            onOpenAdminPortal = vm::openAdminPortal,
                        )
                    }
                }
            }
        }
    }

    if (cartSheetOpen) {
        CartCheckoutSheet(
            cart = cart,
            selectedBranch = selectedBranch,
            draft = draft,
            isSubmitting = isSubmitting,
            onDismiss = { cartSheetOpen = false },
            onUpdateQty = vm::updateCartQty,
            onClearCart = vm::clearCart,
            onDraftChange = vm::updateDraft,
            onGpsCaptured = vm::applyGpsLocation,
            onSubmitOrder = vm::placeOrder,
            onMessage = vm::showMessage,
        )
    }
}

private fun tabLabelRes(tab: AppTab): Int = when (tab) {
    AppTab.HOME -> R.string.nav_home
    AppTab.MENU -> R.string.nav_menu
    AppTab.ORDERS -> R.string.nav_orders
    AppTab.SETTINGS -> R.string.nav_account
}

@Composable
private fun TabIconWithBadge(
    tab: AppTab,
    selected: Boolean,
    hasActiveOrder: Boolean,
) {
    val icon = when (tab) {
        AppTab.HOME -> if (selected) Icons.Rounded.Home else Icons.Outlined.Home
        AppTab.MENU -> if (selected) Icons.Rounded.RestaurantMenu else Icons.Outlined.RestaurantMenu
        AppTab.ORDERS -> if (selected) Icons.Rounded.ReceiptLong else Icons.Outlined.ReceiptLong
        AppTab.SETTINGS -> if (selected) Icons.Rounded.Settings else Icons.Outlined.Settings
    }
    if (tab == AppTab.ORDERS && hasActiveOrder) {
        BadgedBox(badge = { Badge() }) {
            Icon(icon, contentDescription = stringResource(tabLabelRes(tab)))
        }
    } else {
        Icon(icon, contentDescription = stringResource(tabLabelRes(tab)))
    }
}
