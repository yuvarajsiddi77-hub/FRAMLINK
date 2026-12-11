package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Agriculture
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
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
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ai.AgriAiService
import com.example.auth.signOutUser
import com.example.data.model.AppStrings
import com.example.data.model.CropListing
import com.example.data.model.IndiaGeoAndLanguages
import com.example.data.model.UiState
import com.example.data.model.UserRole
import com.example.data.repository.AgriRepository
import com.example.firebase.configureAppCheck
import com.example.market.MarketPricePreferences
import com.example.market.MarketPriceSyncWorker
import com.example.ui.components.AgriBrandBadge
import com.example.ui.components.ErrorBanner
import com.example.ui.screens.AdminDashboardScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.BuyerDashboardScreen
import com.example.ui.screens.CropDetailScreen
import com.example.ui.screens.FarmerDashboardScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MarketLivePricePanel
import com.example.ui.screens.MarketplaceScreen
import com.example.ui.screens.OnboardingProfileScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.state.AgriViewModel
import com.example.ui.theme.AgriBridgeTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

const val ROUTE_HOME = "home"
const val ROUTE_MARKETPLACE = "marketplace"
const val ROUTE_FARMER = "farmer"
const val ROUTE_BUYER = "buyer"
const val ROUTE_ADMIN = "admin"
const val ROUTE_PROFILE = "profile"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Mandatory Step 1: Configure App Check with launch intent before setContent/ViewModels
        configureAppCheck(this, intent)
        enableEdgeToEdge()

        setContent {
            AgriBridgeTheme {
                AppContent()
            }
        }
    }
}

@Composable
fun AppContent() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var preferredInitialRole by remember { mutableStateOf(UserRole.FARMER) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(
            selectedInitialRole = preferredInitialRole,
            onRolePreselected = { preferredInitialRole = it },
            onAuthSuccess = { currentUser = Firebase.auth.currentUser }
        )
    } else {
        key(user.uid) {
            val viewModel: AgriViewModel = viewModel(
                key = user.uid,
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY])
                        val databaseId = app.getString(R.string.firestore_database_id)
                        val db = FirebaseFirestore.getInstance(databaseId)
                        AgriViewModel(
                            appContext = app.applicationContext,
                            repository = AgriRepository(db),
                            aiService = AgriAiService(),
                            marketPrefs = MarketPricePreferences(app.applicationContext),
                            currentUserId = user.uid,
                            currentUserEmail = user.email,
                            currentUserName = user.displayName,
                            isEmailVerified = user.isEmailVerified
                        )
                    }
                }
            )
            AuthenticatedAppShell(
                viewModel = viewModel,
                preferredInitialRole = preferredInitialRole,
                defaultDisplayName = user.displayName.orEmpty(),
                userEmail = user.email
            )
        }
    }
}

private data class NavDestinationItem(
    val route: String,
    val label: String,
    val icon: ImageVector,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AuthenticatedAppShell(
    viewModel: AgriViewModel,
    preferredInitialRole: UserRole,
    defaultDisplayName: String,
    userEmail: String?,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val userAccountState by viewModel.userAccountState.collectAsStateWithLifecycle()
    val listingsState by viewModel.marketplaceListingsState.collectAsStateWithLifecycle()
    val filteredListings by viewModel.filteredListings.collectAsStateWithLifecycle()
    val filterState by viewModel.filterState.collectAsStateWithLifecycle()
    val myListingsState by viewModel.myListingsState.collectAsStateWithLifecycle()
    val requirementsState by viewModel.buyerRequirementsState.collectAsStateWithLifecycle()
    val buyerEnquiriesState by viewModel.buyerEnquiriesState.collectAsStateWithLifecycle()
    val farmerEnquiriesState by viewModel.farmerEnquiriesState.collectAsStateWithLifecycle()
    val savedListingsState by viewModel.savedListingsState.collectAsStateWithLifecycle()
    val notificationsState by viewModel.notificationsState.collectAsStateWithLifecycle()
    val marketPricesState by viewModel.marketPricesState.collectAsStateWithLifecycle()
    val pricePredictionsState by viewModel.pricePredictionsState.collectAsStateWithLifecycle()
    val priceAlertsState by viewModel.priceAlertsState.collectAsStateWithLifecycle()
    val syncLogs by viewModel.syncLogsState.collectAsStateWithLifecycle()
    val syncSettings by viewModel.syncSettingsState.collectAsStateWithLifecycle()
    val sourceHealth by viewModel.sourceHealthState.collectAsStateWithLifecycle()
    val adminUsersState by viewModel.adminUsersState.collectAsStateWithLifecycle()
    val adminReportsState by viewModel.adminReportsState.collectAsStateWithLifecycle()
    val adminAllListingsState by viewModel.adminAllListingsState.collectAsStateWithLifecycle()

    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val isSyncingMarket by viewModel.isSyncingMarket.collectAsStateWithLifecycle()
    val actionMessage by viewModel.actionMessage.collectAsStateWithLifecycle()
    val voiceParseState by viewModel.voiceParseState.collectAsStateWithLifecycle()
    val photoAssistState by viewModel.photoAssistState.collectAsStateWithLifecycle()
    val smartMatchInsightState by viewModel.smartMatchInsightState.collectAsStateWithLifecycle()
    val priceInsightState by viewModel.priceInsightState.collectAsStateWithLifecycle()
    val forecastResult by viewModel.forecastResultState.collectAsStateWithLifecycle()
    val forecastExplanationState by viewModel.forecastExplanationState.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(actionMessage) {
        actionMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearActionMessage()
        }
    }

    LaunchedEffect(syncSettings.syncFrequencyHours) {
        MarketPriceSyncWorker.schedulePeriodicSync(context, syncSettings.syncFrequencyHours)
    }

    when (val accountResult = userAccountState) {
        is UiState.Loading -> {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            return
        }
        is UiState.Error -> {
            Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                ErrorBanner(message = accountResult.message)
            }
            return
        }
        is UiState.Success -> {
            val account = accountResult.data
            if (account == null) {
                OnboardingProfileScreen(
                    initialName = defaultDisplayName,
                    initialRole = preferredInitialRole,
                    isBusy = isBusy,
                    onSaveProfile = { name, role, phone, state, district, town, langCode, org, reqVerify ->
                        viewModel.saveProfile(name, role, phone, state, district, town, langCode, org, reqVerify)
                    }
                )
                return
            }

            if (account.suspended) {
                Surface(modifier = Modifier.fillMaxSize()) {
                    Column(
                        modifier = Modifier.fillMaxSize().padding(24.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        ErrorBanner("Your FarmLink account has been suspended by an administrator.")
                    }
                }
                return
            }

            var selectedListingDetail by remember { mutableStateOf<CropListing?>(null) }
            var showMarketPricesModal by remember { mutableStateOf(false) }

            val preferredLanguage = remember(account.preferredLanguage) {
                IndiaGeoAndLanguages.findLanguage(account.preferredLanguage)
            }
            val strings = remember(account.preferredLanguage) {
                AppStrings.forLang(account.preferredLanguage)
            }

            val allListings = (listingsState as? UiState.Success)?.data ?: emptyList()
            val myListings = (myListingsState as? UiState.Success)?.data ?: emptyList()
            val requirements = (requirementsState as? UiState.Success)?.data ?: emptyList()
            val buyerEnquiries = (buyerEnquiriesState as? UiState.Success)?.data ?: emptyList()
            val farmerEnquiries = (farmerEnquiriesState as? UiState.Success)?.data ?: emptyList()
            val savedListings = (savedListingsState as? UiState.Success)?.data ?: emptyList()
            val notifications = (notificationsState as? UiState.Success)?.data ?: emptyList()
            val marketPrices = (marketPricesState as? UiState.Success)?.data ?: emptyList()
            val priceAlerts = (priceAlertsState as? UiState.Success)?.data ?: emptyList()
            val pricePredictions = (pricePredictionsState as? UiState.Success)?.data ?: emptyList()
            val savedIds = remember(savedListings) { savedListings.map { it.listingId }.toSet() }
            val unreadAlerts = notifications.count { !it.read }

            if (selectedListingDetail != null) {
                val activeDetail = allListings.find { it.id == selectedListingDetail!!.id } ?: selectedListingDetail!!
                BackHandler {
                    viewModel.clearPriceInsight()
                    selectedListingDetail = null
                }
                CropDetailScreen(
                    listing = activeDetail,
                    currentUserId = viewModel.currentUserId,
                    isSaved = activeDetail.id in savedIds,
                    isBusy = isBusy,
                    marketPrices = marketPrices,
                    priceInsightState = priceInsightState,
                    onBack = {
                        viewModel.clearPriceInsight()
                        selectedListingDetail = null
                    },
                    onToggleSave = { viewModel.toggleSavedListing(activeDetail, activeDetail.id in savedIds) },
                    onSendEnquiry = { qty, price, msg, note ->
                        viewModel.sendEnquiry(activeDetail, qty, price, msg, note)
                    },
                    onReportListing = { reason, details ->
                        viewModel.reportListing(activeDetail, reason, details)
                    },
                    onRequestPriceInsight = { records ->
                        val askingQuintal = if (activeDetail.priceUnit == "kg") activeDetail.pricePerUnit * 100.0
                        else activeDetail.pricePerUnit
                        viewModel.requestAiPriceInsight(activeDetail.cropName, activeDetail.district, askingQuintal, records)
                    }
                )
                return
            }

            if (showMarketPricesModal) {
                BackHandler {
                    viewModel.clearPriceInsight()
                    showMarketPricesModal = false
                }
                Scaffold(
                    topBar = {
                        TopAppBar(
                            title = { Text(strings.marketLivePrice) },
                            navigationIcon = {
                                IconButton(onClick = {
                                    viewModel.clearPriceInsight()
                                    showMarketPricesModal = false
                                }) {
                                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                                }
                            }
                        )
                    }
                ) { pad ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(pad),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        LazyColumn(
                            modifier = Modifier
                                .widthIn(max = 760.dp)
                                .fillMaxSize(),
                            contentPadding = PaddingValues(16.dp)
                        ) {
                            item {
                                MarketLivePricePanel(
                                    marketPrices = marketPrices,
                                    priceAlerts = priceAlerts,
                                    syncSettings = syncSettings,
                                    isSyncing = isSyncingMarket,
                                    forecastResult = forecastResult,
                                    forecastExplanationState = forecastExplanationState,
                                    defaultState = account.state.ifBlank { "Andhra Pradesh" },
                                    defaultDistrict = account.district.ifBlank { "Guntur" },
                                    onSyncNow = viewModel::syncGovernmentMarketPrices,
                                    onAnalyzeForecast = { commodity, st, dist, mandi, date, unit, includeSample ->
                                        viewModel.analyzePriceIntelligence(
                                            commodity = commodity,
                                            state = st,
                                            district = dist,
                                            mandi = mandi,
                                            targetDate = date,
                                            displayUnit = unit,
                                            requestAiSummary = true,
                                            includeSampleReferenceInFallback = includeSample
                                        )
                                    },
                                    onCreatePriceAlert = viewModel::createPriceAlert,
                                    onTogglePriceAlert = viewModel::togglePriceAlert,
                                    onDeletePriceAlert = viewModel::deletePriceAlert
                                )
                            }
                        }
                    }
                }
                return
            }

            val navController = rememberNavController()
            val navBackStackEntry by navController.currentBackStackEntryAsState()
            val currentRoute = navBackStackEntry?.destination?.route ?: ROUTE_HOME

            val navItems = buildList {
                add(NavDestinationItem(ROUTE_HOME, strings.navHome, Icons.Filled.Home))
                add(NavDestinationItem(ROUTE_MARKETPLACE, strings.navExplore, Icons.Filled.Storefront))
                add(NavDestinationItem(ROUTE_FARMER, strings.navSeller, Icons.Filled.Agriculture))
                add(NavDestinationItem(ROUTE_BUYER, strings.navBuyer, Icons.Filled.ShoppingBag))
                if (viewModel.isAdmin) {
                    add(NavDestinationItem(ROUTE_ADMIN, strings.navAdmin, Icons.Filled.AdminPanelSettings))
                }
                add(NavDestinationItem(ROUTE_PROFILE, strings.navProfile, Icons.Filled.Person))
            }

            fun navigateTab(route: String) {
                navController.navigate(route) {
                    popUpTo(navController.graph.startDestinationId) { saveState = true }
                    launchSingleTop = true
                    restoreState = true
                }
            }

            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val useRail = maxWidth >= 600.dp

                Scaffold(
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    contentWindowInsets = WindowInsets.navigationBars,
                    topBar = {
                        TopAppBar(
                            title = { AgriBrandBadge() },
                            colors = TopAppBarDefaults.topAppBarColors(
                                containerColor = MaterialTheme.colorScheme.surface
                            ),
                            actions = {
                                IconButton(
                                    onClick = { navigateTab(ROUTE_PROFILE) },
                                    modifier = Modifier.testTag("top_alerts_profile_button")
                                ) {
                                    BadgedBox(
                                        badge = {
                                            if (unreadAlerts > 0) {
                                                Badge { Text(unreadAlerts.toString()) }
                                            }
                                        }
                                    ) {
                                        Icon(Icons.Filled.Person, contentDescription = "Profile and alerts")
                                    }
                                }
                            }
                        )
                    },
                    bottomBar = {
                        if (!useRail) {
                            NavigationBar(windowInsets = WindowInsets.navigationBars) {
                                navItems.forEach { item ->
                                    NavigationBarItem(
                                        selected = currentRoute == item.route,
                                        onClick = { navigateTab(item.route) },
                                        icon = {
                                            if (item.route == ROUTE_PROFILE && unreadAlerts > 0) {
                                                BadgedBox(badge = { Badge { Text(unreadAlerts.toString()) } }) {
                                                    Icon(item.icon, contentDescription = item.label)
                                                }
                                            } else {
                                                Icon(item.icon, contentDescription = item.label)
                                            }
                                        },
                                        label = { Text(item.label, maxLines = 1) },
                                        modifier = Modifier.testTag("nav_${item.route}")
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
                        if (useRail) {
                            NavigationRail(modifier = Modifier.statusBarsPadding()) {
                                navItems.forEach { item ->
                                    NavigationRailItem(
                                        selected = currentRoute == item.route,
                                        onClick = { navigateTab(item.route) },
                                        icon = { Icon(item.icon, contentDescription = item.label) },
                                        label = { Text(item.label) }
                                    )
                                }
                            }
                        }

                        NavHost(
                            navController = navController,
                            startDestination = ROUTE_HOME,
                            modifier = Modifier.weight(1f)
                        ) {
                            composable(ROUTE_HOME) {
                                HomeScreen(
                                    userAccount = account,
                                    strings = strings,
                                    preferredLanguage = preferredLanguage,
                                    recentListings = allListings,
                                    savedIds = savedIds,
                                    marketPrices = marketPrices,
                                    onSearchSubmit = { q ->
                                        viewModel.updateFilter { it.copy(query = q) }
                                        navigateTab(ROUTE_MARKETPLACE)
                                    },
                                    onCategoryClick = { cat ->
                                        viewModel.updateFilter { it.copy(category = cat) }
                                        navigateTab(ROUTE_MARKETPLACE)
                                    },
                                    onSellerCtaClick = { navigateTab(ROUTE_FARMER) },
                                    onBuyerCtaClick = { navigateTab(ROUTE_MARKETPLACE) },
                                    onViewCropDetail = { selectedListingDetail = it },
                                    onToggleSave = { l, saved -> viewModel.toggleSavedListing(l, saved) },
                                    onOpenMarketPrices = { showMarketPricesModal = true }
                                )
                            }
                            composable(ROUTE_MARKETPLACE) {
                                MarketplaceScreen(
                                    listings = filteredListings,
                                    filterState = filterState,
                                    savedIds = savedIds,
                                    preferredLanguage = preferredLanguage,
                                    userState = account.state.ifBlank { "Andhra Pradesh" },
                                    strings = strings,
                                    onUpdateFilter = viewModel::updateFilter,
                                    onResetFilters = viewModel::resetFilters,
                                    onViewCropDetail = { selectedListingDetail = it },
                                    onToggleSave = { l, saved -> viewModel.toggleSavedListing(l, saved) }
                                )
                            }
                            composable(ROUTE_FARMER) {
                                FarmerDashboardScreen(
                                    userAccount = account,
                                    strings = strings,
                                    preferredLanguage = preferredLanguage,
                                    myListings = myListings,
                                    incomingEnquiries = farmerEnquiries,
                                    buyerRequirements = requirements,
                                    marketPrices = marketPrices,
                                    priceAlerts = priceAlerts,
                                    syncSettings = syncSettings,
                                    isSyncingMarket = isSyncingMarket,
                                    forecastResult = forecastResult,
                                    forecastExplanationState = forecastExplanationState,
                                    isBusy = isBusy,
                                    voiceParseState = voiceParseState,
                                    photoAssistState = photoAssistState,
                                    onPublishOrUpdateListing = { id, crop, varr, cat, qty, qU, p, pU, gr, har, av, dist, town, desc, tr, st, imgs ->
                                        viewModel.publishCropListing(
                                            id, crop, varr, cat, qty, qU, p, pU, gr, har, av, dist, town, desc, tr, st, imgs
                                        )
                                    },
                                    onUpdateStatus = viewModel::updateListingStatus,
                                    onDeleteListing = viewModel::deleteCropListing,
                                    onRespondEnquiry = viewModel::respondToEnquiry,
                                    onParseVoiceText = viewModel::parseTeluguVoiceInput,
                                    onAnalyzePhoto = viewModel::analyzeCropPhoto,
                                    onClearAiStates = {
                                        viewModel.clearVoiceParseState()
                                        viewModel.clearPhotoAssistState()
                                    },
                                    onLookupMarketSuggestion = viewModel::lookupListingMarketSuggestion,
                                    onSyncMarketNow = viewModel::syncGovernmentMarketPrices,
                                    onAnalyzeForecast = { commodity, st, dist, mandi, date, unit, includeSample ->
                                        viewModel.analyzePriceIntelligence(
                                            commodity = commodity,
                                            state = st,
                                            district = dist,
                                            mandi = mandi,
                                            targetDate = date,
                                            displayUnit = unit,
                                            requestAiSummary = true,
                                            includeSampleReferenceInFallback = includeSample
                                        )
                                    },
                                    onCreatePriceAlert = viewModel::createPriceAlert,
                                    onTogglePriceAlert = viewModel::togglePriceAlert,
                                    onDeletePriceAlert = viewModel::deletePriceAlert
                                )
                            }
                            composable(ROUTE_BUYER) {
                                BuyerDashboardScreen(
                                    userAccount = account,
                                    strings = strings,
                                    allListings = allListings,
                                    buyerRequirements = requirements,
                                    myEnquiries = buyerEnquiries,
                                    savedListings = savedListings,
                                    notifications = notifications,
                                    marketPrices = marketPrices,
                                    priceAlerts = priceAlerts,
                                    syncSettings = syncSettings,
                                    isSyncingMarket = isSyncingMarket,
                                    forecastResult = forecastResult,
                                    forecastExplanationState = forecastExplanationState,
                                    isBusy = isBusy,
                                    smartMatchInsightState = smartMatchInsightState,
                                    computeMatches = viewModel::computeSmartMatches,
                                    onPostRequirement = { crop, cat, qty, qU, maxP, pU, gr, dist, town, notes ->
                                        viewModel.postBuyerRequirement(crop, cat, qty, qU, maxP, pU, gr, dist, town, notes)
                                    },
                                    onRequestAiMatchInsight = viewModel::requestAiSmartMatchInsight,
                                    onSyncMarketNow = viewModel::syncGovernmentMarketPrices,
                                    onAnalyzeForecast = { commodity, st, dist, mandi, date, unit, includeSample ->
                                        viewModel.analyzePriceIntelligence(
                                            commodity = commodity,
                                            state = st,
                                            district = dist,
                                            mandi = mandi,
                                            targetDate = date,
                                            displayUnit = unit,
                                            requestAiSummary = true,
                                            includeSampleReferenceInFallback = includeSample
                                        )
                                    },
                                    onCreatePriceAlert = viewModel::createPriceAlert,
                                    onTogglePriceAlert = viewModel::togglePriceAlert,
                                    onDeletePriceAlert = viewModel::deletePriceAlert,
                                    onViewCropDetail = { selectedListingDetail = it },
                                    onToggleSave = { l, saved -> viewModel.toggleSavedListing(l, saved) },
                                    onMarkNotificationRead = viewModel::markNotificationRead
                                )
                            }
                            composable(ROUTE_ADMIN) {
                                AdminDashboardScreen(
                                    users = (adminUsersState as? UiState.Success)?.data ?: emptyList(),
                                    allListings = (adminAllListingsState as? UiState.Success)?.data ?: allListings,
                                    reports = (adminReportsState as? UiState.Success)?.data ?: emptyList(),
                                    marketPrices = marketPrices,
                                    predictions = pricePredictions,
                                    syncLogs = syncLogs,
                                    syncSettings = syncSettings,
                                    sourceHealth = sourceHealth,
                                    isSyncingMarket = isSyncingMarket,
                                    isBusy = isBusy,
                                    onVerifyUser = viewModel::adminVerifyUser,
                                    onSuspendUser = viewModel::adminSuspendUser,
                                    onToggleListingVisibility = viewModel::adminToggleListingVisibility,
                                    onDeleteListing = viewModel::deleteCropListing,
                                    onReviewReport = viewModel::adminReviewReport,
                                    onSeedSampleData = viewModel::adminSeedMarketplaceData,
                                    onTriggerManualMarketSync = {
                                        viewModel.syncGovernmentMarketPrices(null, null)
                                    },
                                    onUpdateSyncFrequency = viewModel::updateSyncFrequencyHours
                                )
                            }
                            composable(ROUTE_PROFILE) {
                                ProfileScreen(
                                    userAccount = account,
                                    userEmail = userEmail,
                                    notifications = notifications,
                                    isBusy = isBusy,
                                    onSaveProfile = { name, role, phone, state, dist, town, langCode, org, req ->
                                        viewModel.saveProfile(name, role, phone, state, dist, town, langCode, org, req)
                                    },
                                    onSwitchRole = viewModel::switchRoleQuick,
                                    onMarkNotificationRead = viewModel::markNotificationRead,
                                    onSignOut = {
                                        signOutUser(credentialManager, scope)
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
