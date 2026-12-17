package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.auth.authStateFlow
import com.example.auth.signOut
import com.example.data.model.*
import com.example.data.repository.PaharpurRepository
import com.example.data.seed.PaharpurSeedData
import com.example.ui.i18n.AppStrings
import com.example.ui.screens.*
import com.example.ui.theme.*
import com.example.ui.viewmodel.PaharpurViewModel
import com.example.ui.viewmodel.UiState
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

private enum class UnauthStage { SPLASH, ONBOARDING, AUTH, GUEST_PREVIEW }
private enum class CustomerTab { HOME, TRACK, CART, PROFILE }

@Composable
fun PaharpurAppShell() {
    val auth = remember { Firebase.auth }
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    var unauthStage by remember { mutableStateOf(UnauthStage.SPLASH) }

    val user = currentUser
    if (user == null) {
        PaharpurEatsTheme(darkTheme = false) {
            when (unauthStage) {
                UnauthStage.SPLASH -> SplashScreen(
                    onFinished = { unauthStage = UnauthStage.ONBOARDING }
                )
                UnauthStage.ONBOARDING -> OnboardingScreen(
                    onContinueToAuth = { unauthStage = UnauthStage.AUTH }
                )
                UnauthStage.AUTH -> AuthScreen(
                    onAuthSuccess = { /* AuthStateListener transitions automatically */ },
                    onPreviewGuestMenu = { unauthStage = UnauthStage.GUEST_PREVIEW }
                )
                UnauthStage.GUEST_PREVIEW -> GuestMenuPreviewScreen(
                    onRequireSignIn = { unauthStage = UnauthStage.AUTH }
                )
            }
        }
    } else {
        key(user.uid) {
            AuthenticatedPaharpurRoot(
                currentUserId = user.uid,
                userEmail = user.email ?: ""
            )
        }
    }
}

@Composable
private fun GuestMenuPreviewScreen(onRequireSignIn: () -> Unit) {
    BackHandler(onBack = onRequireSignIn)
    val guestRestaurants = remember { PaharpurSeedData.starterRestaurants("preview") }
    val guestItems = remember { PaharpurSeedData.starterMenuItems("preview") }
    var search by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("All") }
    var area by remember { mutableStateOf(PaharpurSeedData.paharpurAreas.first()) }
    var selectedRestaurant by remember { mutableStateOf<Restaurant?>(null) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            Surface(color = CrimsonRed) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Guest Preview Mode", style = MaterialTheme.typography.titleSmall, color = Color.White)
                    TextButton(onClick = onRequireSignIn) {
                        Text("Sign In with Google", color = SaffronGold, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            if (selectedRestaurant != null) {
                val rest = selectedRestaurant!!
                RestaurantDetailScreen(
                    restaurant = rest,
                    menuItems = guestItems.filter { it.restaurantId == rest.id },
                    reviews = emptyList(),
                    isFavorite = false,
                    cartCount = 0,
                    cartTotal = 0.0,
                    onBack = { selectedRestaurant = null },
                    onToggleFavorite = onRequireSignIn,
                    onOpenDish = { onRequireSignIn() },
                    onQuickAddDish = { onRequireSignIn() },
                    onSubmitReview = { _, _ -> onRequireSignIn() },
                    onOpenCart = onRequireSignIn
                )
            } else {
                CustomerHomeScreen(
                    strings = AppStrings.forLanguage("en"),
                    selectedArea = area,
                    searchQuery = search,
                    selectedCategory = category,
                    filterOpenOnly = false,
                    filterTopRated = false,
                    restaurants = guestRestaurants,
                    menuItems = guestItems,
                    recentOrders = emptyList(),
                    favoriteIds = emptySet(),
                    isLoadingCatalog = false,
                    isActionBusy = false,
                    onSearchChange = { search = it },
                    onCategorySelect = { category = it },
                    onAreaSelect = { area = it },
                    onToggleOpenOnly = {},
                    onToggleTopRated = {},
                    onOpenRestaurant = { selectedRestaurant = it },
                    onOpenDish = { _, _ -> onRequireSignIn() },
                    onToggleFavorite = { onRequireSignIn() },
                    onReorder = { onRequireSignIn() },
                    onSeedCatalog = onRequireSignIn,
                    onOpenWorkspaceSwitcher = onRequireSignIn,
                    onOpenNotifications = onRequireSignIn,
                    unreadNotificationCount = 0
                )
            }
        }
    }
}

@Composable
private fun AuthenticatedPaharpurRoot(
    currentUserId: String,
    userEmail: String
) {
    val vm: PaharpurViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val dbId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(dbId)
                PaharpurViewModel(
                    repo = PaharpurRepository(db),
                    currentUserId = currentUserId,
                    userEmail = userEmail
                )
            }
        }
    )

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val profileState by vm.userProfile.collectAsStateWithLifecycle()
    val userProfile = (profileState as? UiState.Success)?.data
    val isDark = userProfile?.darkMode ?: false
    val lang = userProfile?.preferredLanguage ?: "en"
    val strings = remember(lang) { AppStrings.forLanguage(lang) }

    val activeRole by vm.activeRole.collectAsStateWithLifecycle()
    val restaurantsState by vm.restaurants.collectAsStateWithLifecycle()
    val menuItemsState by vm.menuItems.collectAsStateWithLifecycle()
    val customerOrdersState by vm.customerOrders.collectAsStateWithLifecycle()
    val addressesState by vm.addresses.collectAsStateWithLifecycle()
    val favoritesState by vm.favorites.collectAsStateWithLifecycle()
    val notificationsState by vm.notifications.collectAsStateWithLifecycle()
    val couponsState by vm.coupons.collectAsStateWithLifecycle()
    val ticketsState by vm.supportTickets.collectAsStateWithLifecycle()
    val cartState by vm.cartState.collectAsStateWithLifecycle()
    val snackbarMessage by vm.snackbarMessage.collectAsStateWithLifecycle()
    val isBusy by vm.isActionLoading.collectAsStateWithLifecycle()

    val searchQuery by vm.searchQuery.collectAsStateWithLifecycle()
    val selectedCategory by vm.selectedCategory.collectAsStateWithLifecycle()
    val selectedArea by vm.selectedArea.collectAsStateWithLifecycle()
    val filterOpenOnly by vm.filterOpenOnly.collectAsStateWithLifecycle()
    val filterTopRated by vm.filterTopRated.collectAsStateWithLifecycle()

    val partnerRestaurantsState by vm.partnerRestaurants.collectAsStateWithLifecycle()
    val partnerMenuState by vm.partnerMenuItems.collectAsStateWithLifecycle()
    val partnerOrdersState by vm.partnerOrders.collectAsStateWithLifecycle()

    val riderProfileState by vm.riderProfile.collectAsStateWithLifecycle()
    val openDeliveryRequestsState by vm.openDeliveryRequests.collectAsStateWithLifecycle()
    val riderOrdersState by vm.riderOrders.collectAsStateWithLifecycle()

    val adminOrdersState by vm.adminOrders.collectAsStateWithLifecycle()
    val adminRestaurantsState by vm.adminRestaurants.collectAsStateWithLifecycle()
    val adminRidersState by vm.adminRiders.collectAsStateWithLifecycle()
    val adminUsersState by vm.adminUsers.collectAsStateWithLifecycle()
    val auditLogsState by vm.auditLogs.collectAsStateWithLifecycle()

    var currentTab by remember { mutableStateOf(CustomerTab.HOME) }
    var selectedRestaurant by remember { mutableStateOf<Restaurant?>(null) }
    var selectedDishPair by remember { mutableStateOf<Pair<Restaurant, MenuItem>?>(null) }
    var showCheckout by remember { mutableStateOf(false) }
    var selectedTrackingOrderId by remember { mutableStateOf<String?>(null) }
    var showWorkspaceSheet by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(snackbarMessage) {
        val msg = snackbarMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        vm.clearSnackbar()
    }

    val restaurants = (restaurantsState as? UiState.Success)?.data.orEmpty()
    val menuItems = (menuItemsState as? UiState.Success)?.data.orEmpty()
    val customerOrders = (customerOrdersState as? UiState.Success)?.data.orEmpty()
    val addresses = (addressesState as? UiState.Success)?.data.orEmpty()
    val favorites = (favoritesState as? UiState.Success)?.data.orEmpty()
    val favoriteIds = remember(favorites) { favorites.filter { it.targetType == "RESTAURANT" }.map { it.targetId }.toSet() }
    val notifications = (notificationsState as? UiState.Success)?.data.orEmpty()
    val coupons = (couponsState as? UiState.Success)?.data.orEmpty()
    val tickets = (ticketsState as? UiState.Success)?.data.orEmpty()

    PaharpurEatsTheme(darkTheme = isDark) {
        // Sub-screen navigation within Customer flow
        if (activeRole == AppRole.CUSTOMER && selectedDishPair != null) {
            val (rest, item) = selectedDishPair!!
            FoodDetailScreen(
                restaurant = rest,
                item = item,
                onBack = { selectedDishPair = null },
                onAddToCart = { variant, addons, extra, qty, instr ->
                    vm.addToCart(rest, item, variant, addons, extra, qty, instr)
                    selectedDishPair = null
                }
            )
        } else if (activeRole == AppRole.CUSTOMER && showCheckout) {
            BackHandler { showCheckout = false }
            CheckoutScreen(
                cart = cartState,
                userProfile = userProfile,
                savedAddresses = addresses,
                isBusy = isBusy,
                onBack = { showCheckout = false },
                onSelectPayment = vm::selectPaymentMethod,
                onPlaceOrder = { name, phone, addr, area, instr ->
                    vm.placeOrder(name, phone, addr, area, instr) { orderId ->
                        selectedTrackingOrderId = orderId
                        showCheckout = false
                        selectedRestaurant = null
                        currentTab = CustomerTab.TRACK
                    }
                }
            )
        } else if (activeRole == AppRole.CUSTOMER && selectedRestaurant != null) {
            val rest = selectedRestaurant!!
            val reviewsFlow = remember(rest.id) { vm.observeReviews(rest.id) }
            val reviews by reviewsFlow.collectAsStateWithLifecycle(initialValue = emptyList())
            RestaurantDetailScreen(
                restaurant = rest,
                menuItems = menuItems.filter { it.restaurantId == rest.id },
                reviews = reviews,
                isFavorite = favoriteIds.contains(rest.id),
                cartCount = cartState.itemCount,
                cartTotal = cartState.totalAmount,
                onBack = { selectedRestaurant = null },
                onToggleFavorite = { vm.toggleFavoriteRestaurant(rest) },
                onOpenDish = { dish -> selectedDishPair = rest to dish },
                onQuickAddDish = { dish ->
                    vm.addToCart(rest, dish, dish.variants.firstOrNull() ?: "Regular", emptyList(), 0.0, 1, "")
                },
                onSubmitReview = { rating, comment -> vm.submitReview(rest.id, "", rating, comment) },
                onOpenCart = {
                    selectedRestaurant = null
                    currentTab = CustomerTab.CART
                }
            )
        } else {
            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                bottomBar = {
                    if (activeRole == AppRole.CUSTOMER) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            tonalElevation = 4.dp
                        ) {
                            NavigationBarItem(
                                selected = currentTab == CustomerTab.HOME,
                                onClick = { currentTab = CustomerTab.HOME },
                                icon = { Icon(Icons.Filled.Explore, contentDescription = strings.home) },
                                label = { Text(strings.home) },
                                modifier = Modifier.testTag("nav_home")
                            )
                            NavigationBarItem(
                                selected = currentTab == CustomerTab.TRACK,
                                onClick = { currentTab = CustomerTab.TRACK },
                                icon = { Icon(Icons.Filled.DeliveryDining, contentDescription = strings.orders) },
                                label = { Text(strings.orders) },
                                modifier = Modifier.testTag("nav_track")
                            )
                            NavigationBarItem(
                                selected = currentTab == CustomerTab.CART,
                                onClick = { currentTab = CustomerTab.CART },
                                icon = {
                                    BadgedBox(
                                        badge = {
                                            if (cartState.itemCount > 0) {
                                                Badge(containerColor = CrimsonRed) {
                                                    Text("${cartState.itemCount}", color = Color.White)
                                                }
                                            }
                                        }
                                    ) {
                                        Icon(Icons.Filled.ShoppingBag, contentDescription = strings.cart)
                                    }
                                },
                                label = { Text(strings.cart) },
                                modifier = Modifier.testTag("nav_cart")
                            )
                            NavigationBarItem(
                                selected = currentTab == CustomerTab.PROFILE,
                                onClick = { currentTab = CustomerTab.PROFILE },
                                icon = { Icon(Icons.Filled.Person, contentDescription = strings.profile) },
                                label = { Text(strings.profile) },
                                modifier = Modifier.testTag("nav_profile")
                            )
                        }
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    when (activeRole) {
                        AppRole.CUSTOMER -> {
                            when (currentTab) {
                                CustomerTab.HOME -> CustomerHomeScreen(
                                    strings = strings,
                                    selectedArea = selectedArea,
                                    searchQuery = searchQuery,
                                    selectedCategory = selectedCategory,
                                    filterOpenOnly = filterOpenOnly,
                                    filterTopRated = filterTopRated,
                                    restaurants = restaurants,
                                    menuItems = menuItems,
                                    recentOrders = customerOrders,
                                    favoriteIds = favoriteIds,
                                    isLoadingCatalog = restaurantsState is UiState.Loading,
                                    isActionBusy = isBusy,
                                    onSearchChange = vm::updateSearchQuery,
                                    onCategorySelect = vm::selectCategory,
                                    onAreaSelect = vm::selectArea,
                                    onToggleOpenOnly = vm::toggleOpenOnly,
                                    onToggleTopRated = vm::toggleTopRated,
                                    onOpenRestaurant = { selectedRestaurant = it },
                                    onOpenDish = { rest, dish -> selectedDishPair = rest to dish },
                                    onToggleFavorite = vm::toggleFavoriteRestaurant,
                                    onReorder = { order ->
                                        vm.reorderFromPastOrder(order)
                                        currentTab = CustomerTab.CART
                                    },
                                    onSeedCatalog = vm::seedCatalog,
                                    onOpenWorkspaceSwitcher = { showWorkspaceSheet = true },
                                    onOpenNotifications = { currentTab = CustomerTab.PROFILE },
                                    unreadNotificationCount = notifications.count { it.unread }
                                )
                                CustomerTab.TRACK -> CustomerOrdersTrackingScreen(
                                    orders = customerOrders,
                                    selectedOrderId = selectedTrackingOrderId,
                                    onSelectOrder = { selectedTrackingOrderId = it },
                                    onCancelOrder = vm::cancelOrder,
                                    onReorder = { order ->
                                        vm.reorderFromPastOrder(order)
                                        currentTab = CustomerTab.CART
                                    }
                                )
                                CustomerTab.CART -> CartScreen(
                                    cart = cartState,
                                    coupons = coupons.ifEmpty { PaharpurSeedData.starterCoupons() },
                                    onUpdateQuantity = vm::updateCartQuantity,
                                    onApplyCoupon = vm::applyCouponCode,
                                    onRemoveCoupon = vm::removeCoupon,
                                    onProceedToCheckout = { showCheckout = true },
                                    onBrowseRestaurants = { currentTab = CustomerTab.HOME }
                                )
                                CustomerTab.PROFILE -> CustomerProfileScreen(
                                    strings = strings,
                                    userProfile = userProfile,
                                    addresses = addresses,
                                    favorites = favorites,
                                    coupons = coupons,
                                    notifications = notifications,
                                    supportTickets = tickets,
                                    onEditProfile = vm::updateProfileInfo,
                                    onAddAddress = vm::addAddress,
                                    onDeleteAddress = vm::deleteAddress,
                                    onToggleDarkMode = vm::toggleDarkMode,
                                    onToggleLanguage = vm::toggleLanguage,
                                    onMarkNotificationRead = vm::markNotificationRead,
                                    onCreateSupportTicket = { subj, msg -> vm.createSupportTicket(subj, msg) },
                                    onOpenWorkspaceSwitcher = { showWorkspaceSheet = true },
                                    onSignOut = {
                                        signOut(credentialManager, scope)
                                    }
                                )
                            }
                        }
                        AppRole.PARTNER -> {
                            BackHandler { vm.switchRole(AppRole.CUSTOMER) }
                            PartnerDashboardScreen(
                                partnerRestaurants = (partnerRestaurantsState as? UiState.Success)?.data.orEmpty(),
                                partnerMenuItems = (partnerMenuState as? UiState.Success)?.data.orEmpty(),
                                partnerOrders = (partnerOrdersState as? UiState.Success)?.data.orEmpty(),
                                isBusy = isBusy,
                                onRegisterRestaurant = vm::registerRestaurant,
                                onToggleRestaurantOpen = vm::toggleRestaurantOpen,
                                onSaveMenuItem = vm::saveMenuItem,
                                onToggleItemAvailable = vm::toggleMenuItemAvailability,
                                onDeleteItem = vm::deleteMenuItem,
                                onUpdateOrderStatus = vm::updatePartnerOrderStatus,
                                onShowMessage = vm::showMessage,
                                onSwitchBackToCustomer = { vm.switchRole(AppRole.CUSTOMER) }
                            )
                        }
                        AppRole.RIDER -> {
                            BackHandler { vm.switchRole(AppRole.CUSTOMER) }
                            RiderAppScreen(
                                riderProfile = (riderProfileState as? UiState.Success)?.data,
                                openRequests = (openDeliveryRequestsState as? UiState.Success)?.data.orEmpty(),
                                riderOrders = (riderOrdersState as? UiState.Success)?.data.orEmpty(),
                                isBusy = isBusy,
                                onRegisterRider = vm::registerRider,
                                onToggleOnline = vm::toggleRiderOnline,
                                onClaimDelivery = vm::claimDelivery,
                                onAdvanceOrder = vm::advanceRiderOrder,
                                onSwitchBackToCustomer = { vm.switchRole(AppRole.CUSTOMER) }
                            )
                        }
                        AppRole.ADMIN -> {
                            BackHandler { vm.switchRole(AppRole.CUSTOMER) }
                            SuperAdminDashboardScreen(
                                isBootstrapAdmin = vm.isBootstrapAdmin,
                                orders = (adminOrdersState as? UiState.Success)?.data.orEmpty(),
                                restaurants = (adminRestaurantsState as? UiState.Success)?.data.orEmpty(),
                                riders = (adminRidersState as? UiState.Success)?.data.orEmpty(),
                                users = (adminUsersState as? UiState.Success)?.data.orEmpty(),
                                coupons = coupons,
                                tickets = tickets,
                                auditLogs = (auditLogsState as? UiState.Success)?.data.orEmpty(),
                                isBusy = isBusy,
                                onSeedCatalog = vm::seedCatalog,
                                onApproveRestaurant = vm::adminApproveRestaurant,
                                onApproveRider = vm::adminApproveRider,
                                onUpdatePayment = vm::adminUpdatePayment,
                                onCreateCoupon = vm::adminCreateCoupon,
                                onResolveTicket = vm::adminResolveTicket,
                                onShowMessage = vm::showMessage,
                                onSwitchBackToCustomer = { vm.switchRole(AppRole.CUSTOMER) }
                            )
                        }
                    }
                }
            }
        }

        // Restaurant Cart Conflict Dialog
        cartState.pendingRestaurantConflict?.let { (newRest, _) ->
            AlertDialog(
                onDismissRequest = vm::dismissCartConflict,
                title = { Text("Replace cart items?") },
                text = {
                    Text("Your cart currently contains dishes from ${cartState.restaurant?.name}. Replace them with items from ${newRest.name}?")
                },
                confirmButton = {
                    Button(
                        onClick = vm::confirmReplaceCartRestaurant,
                        colors = ButtonDefaults.buttonColors(containerColor = CrimsonRed)
                    ) { Text("Replace Cart", color = Color.White) }
                },
                dismissButton = {
                    TextButton(onClick = vm::dismissCartConflict) { Text("Keep Existing") }
                }
            )
        }

        // Portal / Role Switcher Sheet
        if (showWorkspaceSheet) {
            AlertDialog(
                onDismissRequest = { showWorkspaceSheet = false },
                title = { Text("Switch PaharpurEats Portal") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        PortalChoiceCard(
                            title = "Customer Mobile App",
                            subtitle = "Browse Paharpur kitchens, order & live track",
                            icon = Icons.Filled.Restaurant,
                            selected = activeRole == AppRole.CUSTOMER,
                            onClick = { vm.switchRole(AppRole.CUSTOMER); showWorkspaceSheet = false }
                        )
                        PortalChoiceCard(
                            title = "Restaurant Partner Dashboard",
                            subtitle = "Manage menu, kitchen prep & sales",
                            icon = Icons.Filled.Storefront,
                            selected = activeRole == AppRole.PARTNER,
                            onClick = { vm.switchRole(AppRole.PARTNER); showWorkspaceSheet = false }
                        )
                        PortalChoiceCard(
                            title = "Delivery Rider App",
                            subtitle = "Accept pickups, GPS navigation & OTP delivery",
                            icon = Icons.Filled.DeliveryDining,
                            selected = activeRole == AppRole.RIDER,
                            onClick = { vm.switchRole(AppRole.RIDER); showWorkspaceSheet = false }
                        )
                        PortalChoiceCard(
                            title = "Super Admin Console",
                            subtitle = "Analytics, approvals, payments, coupons & audit logs",
                            icon = Icons.Filled.AdminPanelSettings,
                            selected = activeRole == AppRole.ADMIN,
                            onClick = { vm.switchRole(AppRole.ADMIN); showWorkspaceSheet = false }
                        )
                    }
                },
                confirmButton = {
                    TextButton(onClick = { showWorkspaceSheet = false }) { Text("Close") }
                }
            )
        }
    }
}

@Composable
private fun PortalChoiceCard(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = if (selected) CrimsonLight else MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, if (selected) CrimsonRed else MaterialTheme.colorScheme.outline)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(icon, contentDescription = null, tint = CrimsonRed)
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, color = if (selected) DarkInk else MaterialTheme.colorScheme.onSurface)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MutedInk)
            }
        }
    }
}
