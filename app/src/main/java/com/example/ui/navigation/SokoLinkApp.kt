package com.example.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Storefront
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
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.data.firebase.AppThemeMode
import com.example.data.firebase.LanguagePreferences
import com.example.data.firebase.MarketplaceRepository
import com.example.data.i18n.AppLanguage
import com.example.data.i18n.SokoStrings
import com.example.data.i18n.stringsFor
import com.example.data.model.Business
import com.example.data.model.Conversation
import com.example.data.model.Listing
import com.example.ui.auth.signOutFromGoogle
import com.example.ui.screens.AccountRequiredSheet
import com.example.ui.screens.BusinessDetailScreen
import com.example.ui.screens.ChatThreadScreen
import com.example.ui.screens.DiscoverScreen
import com.example.ui.screens.GuestProfileScreen
import com.example.ui.screens.GuestTabPromptScreen
import com.example.ui.screens.ListingDetailScreen
import com.example.ui.screens.MessagesInboxScreen
import com.example.ui.screens.MyBusinessScreen
import com.example.ui.screens.OrdersScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.viewmodel.MarketplaceViewModel
import com.example.ui.viewmodel.UiState
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

enum class MainTab(
    val route: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    DISCOVER("discover", Icons.Rounded.Explore, Icons.Outlined.Explore),
    ORDERS("orders", Icons.Rounded.ReceiptLong, Icons.Outlined.ReceiptLong),
    MESSAGES("messages", Icons.Rounded.ChatBubble, Icons.Outlined.ChatBubbleOutline),
    MY_SHOP("my_shop", Icons.Rounded.Storefront, Icons.Outlined.Storefront),
    PROFILE("profile", Icons.Rounded.Person, Icons.Outlined.PersonOutline);

    fun label(strings: SokoStrings): String = when (this) {
        DISCOVER -> strings.navDiscover
        ORDERS -> strings.navOrders
        MESSAGES -> strings.navMessages
        MY_SHOP -> strings.navMyShop
        PROFILE -> strings.navProfile
    }
}

@Composable
fun SokoLinkApp(
    language: AppLanguage,
    themeMode: AppThemeMode,
    isDarkTheme: Boolean,
    languagePreferences: LanguagePreferences
) {
    val strings = remember(language) { stringsFor(language) }
    val appScope = rememberCoroutineScope()

    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    val sessionKey = user?.uid ?: "guest"

    key(sessionKey) {
        SokoLinkShell(
            currentUserId = user?.uid,
            authEmail = user?.email,
            authDisplayName = user?.displayName,
            language = language,
            themeMode = themeMode,
            isDarkTheme = isDarkTheme,
            strings = strings,
            onSetLanguage = { next ->
                appScope.launch { languagePreferences.setLanguage(next) }
            },
            onSetThemeMode = { next ->
                appScope.launch { languagePreferences.setThemeMode(next) }
            },
            onAuthChanged = { currentUser = Firebase.auth.currentUser }
        )
    }
}

@Composable
private fun SokoLinkShell(
    currentUserId: String?,
    authEmail: String?,
    authDisplayName: String?,
    language: AppLanguage,
    themeMode: AppThemeMode,
    isDarkTheme: Boolean,
    strings: SokoStrings,
    onSetLanguage: (AppLanguage) -> Unit,
    onSetThemeMode: (AppThemeMode) -> Unit,
    onAuthChanged: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val sessionKey = currentUserId ?: "guest"

    val viewModel: MarketplaceViewModel = viewModel(
        key = sessionKey,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                MarketplaceViewModel(
                    repository = MarketplaceRepository(db),
                    currentUserId = currentUserId,
                    authEmail = authEmail,
                    authDisplayName = authDisplayName
                )
            }
        }
    )

    val filters by viewModel.filters.collectAsStateWithLifecycle()
    val profileState by viewModel.userProfile.collectAsStateWithLifecycle()
    val activeBusinesses by viewModel.activeBusinesses.collectAsStateWithLifecycle()
    val myBusinesses by viewModel.myBusinesses.collectAsStateWithLifecycle()
    val activeListings by viewModel.activeListings.collectAsStateWithLifecycle()
    val myListings by viewModel.myListings.collectAsStateWithLifecycle()
    val myOrders by viewModel.myOrders.collectAsStateWithLifecycle()
    val myConversations by viewModel.myConversations.collectAsStateWithLifecycle()
    val activeMessages by viewModel.activeMessages.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(Unit) {
        viewModel.events.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    var currentTab by remember { mutableStateOf(MainTab.DISCOVER) }
    var detailListing by remember { mutableStateOf<Listing?>(null) }
    var detailBusiness by remember { mutableStateOf<Business?>(null) }
    var activeConversation by remember { mutableStateOf<Conversation?>(null) }
    var showAccountSheet by remember { mutableStateOf(false) }

    val handleLanguageChange: (AppLanguage) -> Unit = { next ->
        onSetLanguage(next)
        viewModel.syncLanguagePreference(next)
    }

    val handleToggleLanguage: () -> Unit = {
        val next = if (language == AppLanguage.SW) AppLanguage.EN else AppLanguage.SW
        handleLanguageChange(next)
    }

    val allBusinesses = (activeBusinesses as? UiState.Success)?.data ?: emptyList()
    val allListings = (activeListings as? UiState.Success)?.data ?: emptyList()
    val conversationCount = (myConversations as? UiState.Success)?.data?.size ?: 0
    val showingSubScreen = detailListing != null || detailBusiness != null || activeConversation != null

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            contentWindowInsets = WindowInsets.statusBars,
            bottomBar = {
                if (!useRail && !showingSubScreen) {
                    NavigationBar(
                        windowInsets = WindowInsets.navigationBars,
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        MainTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label(strings)
                                    )
                                },
                                label = { Text(tab.label(strings), maxLines = 1) },
                                modifier = Modifier.testTag("nav_${tab.route}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail && !showingSubScreen) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                    ) {
                        MainTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label(strings)
                                    )
                                },
                                label = { Text(tab.label(strings), maxLines = 1) }
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    when {
                        activeConversation != null && currentUserId != null -> {
                            val conv = activeConversation!!
                            ChatThreadScreen(
                                conversation = conv,
                                currentUserId = currentUserId,
                                strings = strings,
                                messagesState = activeMessages,
                                onBack = {
                                    activeConversation = null
                                    viewModel.selectConversation(null)
                                },
                                onSend = { body, onDone ->
                                    viewModel.sendMessage(conv, body, onDone)
                                }
                            )
                        }
                        detailListing != null -> {
                            val item = detailListing!!
                            val owningBiz = allBusinesses.firstOrNull { it.id == item.businessId }
                            ListingDetailScreen(
                                listing = item,
                                business = owningBiz,
                                currentUserId = currentUserId ?: "",
                                language = language,
                                strings = strings,
                                isBusy = isBusy,
                                onBack = { detailListing = null },
                                onOpenBusiness = {
                                    if (owningBiz != null) {
                                        detailListing = null
                                        detailBusiness = owningBiz
                                    }
                                },
                                onMessageSeller = {
                                    if (currentUserId == null) {
                                        showAccountSheet = true
                                    } else {
                                        val targetBiz = owningBiz ?: Business(
                                            id = item.businessId,
                                            ownerId = item.ownerId,
                                            name = item.businessName,
                                            region = item.region,
                                            district = item.district
                                        )
                                        viewModel.openConversation(targetBiz, item.title) { convId ->
                                            detailListing = null
                                            activeConversation = Conversation(
                                                id = convId,
                                                customerId = currentUserId,
                                                customerName = viewModel.currentDisplayName(),
                                                sellerId = targetBiz.ownerId,
                                                businessId = targetBiz.id,
                                                businessName = targetBiz.name,
                                                subject = item.title,
                                                participantIds = listOf(currentUserId, targetBiz.ownerId)
                                            )
                                            currentTab = MainTab.MESSAGES
                                        }
                                    }
                                },
                                onPlaceOrder = { qty, addr, notes, payMethod, onDone ->
                                    if (currentUserId == null) {
                                        onDone()
                                        showAccountSheet = true
                                    } else {
                                        viewModel.placeOrder(
                                            listing = item,
                                            quantity = qty,
                                            deliveryAddress = addr,
                                            notes = notes,
                                            paymentMethod = payMethod,
                                            successMessage = strings.orderCreatedMsg
                                        ) {
                                            onDone()
                                            detailListing = null
                                            currentTab = MainTab.ORDERS
                                        }
                                    }
                                }
                            )
                        }
                        detailBusiness != null -> {
                            val biz = detailBusiness!!
                            val bizListings = allListings.filter { it.businessId == biz.id }
                            BusinessDetailScreen(
                                business = biz,
                                listings = bizListings,
                                currentUserId = currentUserId ?: "",
                                language = language,
                                strings = strings,
                                onBack = { detailBusiness = null },
                                onMessageSeller = {
                                    if (currentUserId == null) {
                                        showAccountSheet = true
                                    } else {
                                        viewModel.openConversation(biz, biz.name) { convId ->
                                            detailBusiness = null
                                            activeConversation = Conversation(
                                                id = convId,
                                                customerId = currentUserId,
                                                customerName = viewModel.currentDisplayName(),
                                                sellerId = biz.ownerId,
                                                businessId = biz.id,
                                                businessName = biz.name,
                                                subject = biz.name,
                                                participantIds = listOf(currentUserId, biz.ownerId)
                                            )
                                            currentTab = MainTab.MESSAGES
                                        }
                                    }
                                },
                                onListingClick = { selected ->
                                    detailBusiness = null
                                    detailListing = selected
                                }
                            )
                        }
                        else -> when (currentTab) {
                            MainTab.DISCOVER -> DiscoverScreen(
                                language = language,
                                strings = strings,
                                isDarkTheme = isDarkTheme,
                                filters = filters,
                                listingsState = activeListings,
                                businessesState = activeBusinesses,
                                onSearchChange = viewModel::updateSearchQuery,
                                onLocationChange = viewModel::updateLocationFilter,
                                onCategoryChange = viewModel::updateCategoryFilter,
                                onListingTypeChange = viewModel::updateListingTypeFilter,
                                onToggleLanguage = handleToggleLanguage,
                                onToggleTheme = {
                                    onSetThemeMode(if (isDarkTheme) AppThemeMode.LIGHT else AppThemeMode.DARK)
                                },
                                onListingClick = { detailListing = it },
                                onBusinessClick = { detailBusiness = it },
                                onOpenMyShop = { currentTab = MainTab.MY_SHOP }
                            )
                            MainTab.ORDERS -> if (currentUserId == null) {
                                GuestTabPromptScreen(
                                    screenTitle = strings.ordersTitle,
                                    icon = Icons.Rounded.ReceiptLong,
                                    title = strings.guestOrdersTitle,
                                    body = strings.guestOrdersBody,
                                    ctaLabel = strings.signInWithGoogle,
                                    strings = strings,
                                    onAuthSuccess = onAuthChanged
                                )
                            } else {
                                OrdersScreen(
                                    currentUserId = currentUserId,
                                    language = language,
                                    strings = strings,
                                    ordersState = myOrders,
                                    onSubmitPaymentRef = { id, ref, onDone ->
                                        viewModel.submitPaymentReference(id, ref, onDone)
                                    },
                                    onUpdateOrderStatus = viewModel::updateOrderStatus,
                                    onConfirmPayment = viewModel::confirmOrderPayment
                                )
                            }
                            MainTab.MESSAGES -> if (currentUserId == null) {
                                GuestTabPromptScreen(
                                    screenTitle = strings.messagesTitle,
                                    icon = Icons.Rounded.ChatBubble,
                                    title = strings.guestMessagesTitle,
                                    body = strings.guestMessagesBody,
                                    ctaLabel = strings.signInWithGoogle,
                                    strings = strings,
                                    onAuthSuccess = onAuthChanged
                                )
                            } else {
                                MessagesInboxScreen(
                                    currentUserId = currentUserId,
                                    strings = strings,
                                    conversationsState = myConversations,
                                    onConversationClick = { conv ->
                                        viewModel.selectConversation(conv.id)
                                        activeConversation = conv
                                    }
                                )
                            }
                            MainTab.MY_SHOP -> if (currentUserId == null) {
                                GuestTabPromptScreen(
                                    screenTitle = strings.myShopTitle,
                                    icon = Icons.Rounded.Storefront,
                                    title = strings.guestSellerTitle,
                                    body = strings.guestSellerBody,
                                    ctaLabel = strings.becomeSellerCta,
                                    strings = strings,
                                    showBusinessBanner = true,
                                    onAuthSuccess = onAuthChanged
                                )
                            } else {
                                MyBusinessScreen(
                                    currentUserId = currentUserId,
                                    language = language,
                                    strings = strings,
                                    myBusinessesState = myBusinesses,
                                    myListingsState = myListings,
                                    myOrdersState = myOrders,
                                    isBusy = isBusy,
                                    conversationCount = conversationCount,
                                    onSaveBusiness = { id, name, cat, desc, reg, dist, street, phone, delivery, services, active, onDone ->
                                        viewModel.saveBusiness(
                                            id, name, cat, desc, reg, dist, street, phone, delivery, services, active
                                        ) { onDone() }
                                    },
                                    onSaveListing = { id, biz, title, desc, type, cat, price, unit, stock, active, onDone ->
                                        viewModel.saveListing(
                                            id, biz, title, desc, type, cat, price, unit, stock, active, onDone
                                        )
                                    },
                                    onToggleListingStatus = viewModel::toggleListingStatus,
                                    onDeleteListing = viewModel::deleteListing
                                )
                            }
                            MainTab.PROFILE -> if (currentUserId == null) {
                                GuestProfileScreen(
                                    language = language,
                                    themeMode = themeMode,
                                    strings = strings,
                                    onSelectLanguage = handleLanguageChange,
                                    onSelectThemeMode = onSetThemeMode,
                                    onAuthSuccess = onAuthChanged
                                )
                            } else {
                                ProfileScreen(
                                    authDisplayName = authDisplayName,
                                    authEmail = authEmail,
                                    profileState = profileState,
                                    language = language,
                                    themeMode = themeMode,
                                    strings = strings,
                                    isBusy = isBusy,
                                    onSelectLanguage = handleLanguageChange,
                                    onSelectThemeMode = onSetThemeMode,
                                    onSaveProfile = { name, phone, reg, dist, type ->
                                        viewModel.saveProfile(
                                            displayName = name,
                                            phone = phone,
                                            region = reg,
                                            district = dist,
                                            accountType = type,
                                            language = language,
                                            successMessage = strings.profileSavedMsg
                                        )
                                    },
                                    onSignOut = {
                                        signOutFromGoogle(
                                            credentialManager = credentialManager,
                                            scope = scope,
                                            onSignOutComplete = onAuthChanged
                                        )
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAccountSheet) {
        AccountRequiredSheet(
            strings = strings,
            onDismiss = { showAccountSheet = false },
            onAuthSuccess = onAuthChanged
        )
    }
}
