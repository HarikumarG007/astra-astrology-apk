package com.example

import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.firebase.AuthAccountManager
import com.example.firebase.PremiumReportRepository
import com.example.payment.PaymentGatewayCoordinator
import com.example.ui.components.AstraAdMobBanner
import com.example.ui.components.GlobalRewardAdOverlayDialog
import com.example.ui.screens.*
import com.example.ui.theme.MyApplicationTheme
import com.example.util.AdMobManager
import com.example.viewmodel.*
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import com.razorpay.PaymentData
import com.razorpay.PaymentResultWithDataListener
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity(), PaymentResultWithDataListener {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        try {
            if (FirebaseApp.getApps(this).isEmpty()) {
                FirebaseApp.initializeApp(this)
            }
        } catch (e: Throwable) {
            Log.w("Auth", "FirebaseApp init skipped: ${e.message}")
        }
        enableEdgeToEdge()
        AdMobManager.initialize(this)
        PaymentGatewayCoordinator.preloadRazorpay(this)

        setContent {
            val astroViewModel: AstraAstrologyViewModel = viewModel()
            val adminConfig by astroViewModel.adminConfig.collectAsStateWithLifecycle()

            LaunchedEffect(Unit) {
                AdMobManager.initialize(this@MainActivity)
            }

            MyApplicationTheme(darkTheme = adminConfig.isDarkYinYangTheme) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    AstraAstrologyMainApp(viewModel = astroViewModel)
                }
            }
        }
    }

    override fun onPaymentSuccess(razorpayPaymentId: String?, paymentData: PaymentData?) {
        PaymentGatewayCoordinator.dispatchRazorpaySuccess(
            razorpayPaymentId = razorpayPaymentId,
            paymentDataOrderId = paymentData?.orderId,
            signature = paymentData?.signature
        )
    }

    override fun onPaymentError(code: Int, response: String?, paymentData: PaymentData?) {
        PaymentGatewayCoordinator.dispatchRazorpayFailure(code, response)
    }
}

@Composable
fun AstraAstrologyMainApp(
    viewModel: AstraAstrologyViewModel
) {
    val currentTab by viewModel.currentTab.collectAsStateWithLifecycle()
    val jathakamSubTab by viewModel.jathakamSubTab.collectAsStateWithLifecycle()
    val predictionSubTab by viewModel.predictionSubTab.collectAsStateWithLifecycle()
    val moreSubScreen by viewModel.moreSubScreen.collectAsStateWithLifecycle()
    val birthData by viewModel.birthData.collectAsStateWithLifecycle()
    val birthFormRevision by viewModel.birthFormRevision.collectAsStateWithLifecycle()
    val jathakamReport by viewModel.jathakamReport.collectAsStateWithLifecycle()
    val partnerBirthData by viewModel.partnerBirthData.collectAsStateWithLifecycle()
    val compatibilityReport by viewModel.compatibilityReport.collectAsStateWithLifecycle()
    val savedHoroscopes by viewModel.savedHoroscopes.collectAsStateWithLifecycle()
    val validationError by viewModel.validationError.collectAsStateWithLifecycle()
    val showSaveOptInDialog by viewModel.showSaveOptInDialog.collectAsStateWithLifecycle()
    val statusMessage by viewModel.statusMessage.collectAsStateWithLifecycle()
    val adminConfig by viewModel.adminConfig.collectAsStateWithLifecycle()
    val showGlobalRewardAd by AdMobManager.showGlobalRewardAdDialog.collectAsStateWithLifecycle()
    val context = LocalContext.current

    // Reactive Firebase Auth state gated cleanly via AuthAccountManager
    var currentUser by remember {
        mutableStateOf<FirebaseUser?>(
            try { Firebase.auth.currentUser } catch (_: Throwable) { null }
        )
    }
    DisposableEffect(Unit) {
        val auth = try { Firebase.auth } catch (e: Throwable) {
            Log.w("Auth", "FirebaseAuth not active: ${e.message}")
            null
        }
        if (auth != null) {
            val listener = com.google.firebase.auth.FirebaseAuth.AuthStateListener { firebaseAuth ->
                currentUser = firebaseAuth.currentUser
            }
            auth.addAuthStateListener(listener)
            onDispose { auth.removeAuthStateListener(listener) }
        } else {
            onDispose { }
        }
    }

    // Silent auto sign-in attempt on launch (GetGoogleIdOption only, separate from interactive button)
    LaunchedEffect(Unit) {
        val credManager = CredentialManager.create(context)
        AuthAccountManager.attemptAutoSignIn(
            context = context,
            credentialManager = credManager,
            onAuthSuccess = { user -> currentUser = user },
            onUnauthenticated = { },
            scope = this
        )
    }

    // Auth-gated PremiumReportViewModel keyed strictly by authenticated non-blank UID
    val authedUid = currentUser?.uid?.takeIf { it.isNotBlank() }
    val premiumViewModel: PremiumReportViewModel? = if (authedUid != null) {
        key(authedUid) {
            val vm: PremiumReportViewModel = viewModel(
                key = authedUid,
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY]) {
                            "APPLICATION_KEY missing from CreationExtras"
                        }
                        val databaseId = app.getString(R.string.firestore_database_id)
                        val db = FirebaseFirestore.getInstance(databaseId)
                        PremiumReportViewModel(PremiumReportRepository(db), authedUid)
                    }
                }
            )
            LaunchedEffect(authedUid) {
                currentUser?.let { vm.syncSignedInProfile(it) }
            }
            vm
        }
    } else {
        null
    }

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(statusMessage) {
        statusMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusMessage()
        }
    }

    // Show Reward Ad (ca-app-pub-3014489851617320/3900090200) automatically every 3 minutes (180,000 ms)
    LaunchedEffect(Unit) {
        while (true) {
            delay(AdMobManager.REWARD_AD_INTERVAL_MS)
            if (!AdMobManager.showGlobalRewardAdDialog.value) {
                AdMobManager.showRewardedAd(
                    context = context,
                    onRewardEarned = { viewModel.unlockRewardedPrediction() },
                    onAdMessage = { }
                )
            }
        }
    }

    GlobalRewardAdOverlayDialog(
        visible = showGlobalRewardAd,
        onComplete = { earned ->
            AdMobManager.completeGlobalRewardAdDialog(earned)
        }
    )

    BackHandler(enabled = currentTab != MainNavTab.HOME || moreSubScreen != MoreSubScreen.MENU) {
        viewModel.handleBackNavigation()
    }

    if (showSaveOptInDialog) {
        AlertDialog(
            onDismissRequest = { viewModel.dismissSaveHoroscopePrompt() },
            title = {
                Text(
                    text = "നിങ്ങളുടെ ജാതക വിവരങ്ങൾ സംരക്ഷിക്കണോ?",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = "സ്വകാര്യതാ സംരക്ഷണ നിയമപ്രകാരം ഈ ആപ്പ് നിങ്ങളുടെ ജാതക വിവരങ്ങൾ സ്വയമേവ സംരക്ഷിക്കുന്നില്ല. നിങ്ങളുടെ ഉപകരണത്തിൽ മാത്രം സുരക്ഷിതമായി സൂക്ഷിക്കാൻ ആഗ്രഹിക്കുന്നുവെങ്കിൽ 'സംരക്ഷിക്കുക' തിരഞ്ഞെടുക്കുക.",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Button(
                    onClick = { viewModel.confirmSaveHoroscope() },
                    modifier = Modifier.testTag("dialog_btn_save_confirm")
                ) {
                    Text("സംരക്ഷിക്കുക")
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { viewModel.dismissSaveHoroscopePrompt() },
                    modifier = Modifier.testTag("dialog_btn_save_decline")
                ) {
                    Text("വേണ്ട")
                }
            }
        )
    }

    Scaffold(
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        bottomBar = {
            Column {
                AstraAdMobBanner()

                NavigationBar(
                    modifier = Modifier.testTag("main_bottom_navigation")
                ) {
                    val navItems = listOf(
                        Triple(MainNavTab.HOME, Icons.Filled.Home, Icons.Outlined.Home),
                        Triple(MainNavTab.JATHAKAM, Icons.Filled.AutoAwesome, Icons.Outlined.AutoAwesome),
                        Triple(MainNavTab.PREDICTIONS, Icons.Filled.Analytics, Icons.Outlined.Analytics),
                        Triple(MainNavTab.DASHA, Icons.Filled.Timeline, Icons.Outlined.Timeline),
                        Triple(MainNavTab.MORE, Icons.Filled.GridView, Icons.Outlined.GridView)
                    )
                    navItems.forEach { (tab, filledIcon, outlinedIcon) ->
                        val selected = (currentTab == tab)
                        NavigationBarItem(
                            selected = selected,
                            onClick = {
                                if (tab == MainNavTab.MORE && currentTab == MainNavTab.MORE) {
                                    viewModel.navigateToMoreScreen(MoreSubScreen.MENU)
                                } else {
                                    viewModel.selectMainTab(tab)
                                }
                            },
                            icon = {
                                Icon(
                                    imageVector = if (selected) filledIcon else outlinedIcon,
                                    contentDescription = tab.englishLabel
                                )
                            },
                            label = {
                                Text(
                                    text = tab.malayalamLabel,
                                    fontSize = 11.5.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                                )
                            },
                            modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}")
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (currentTab) {
                MainNavTab.HOME -> HomeScreen(
                    report = jathakamReport,
                    isDarkTheme = adminConfig.isDarkYinYangTheme,
                    onToggleTheme = {
                        viewModel.updateAdminConfig { it.copy(isDarkYinYangTheme = !it.isDarkYinYangTheme) }
                    },
                    onNavigateTab = { viewModel.selectMainTab(it) },
                    onNavigateJathakamSub = { viewModel.selectJathakamSubTab(it) },
                    onNavigatePredictionSub = { viewModel.selectPredictionSubTab(it) },
                    onNavigateMoreSub = { viewModel.navigateToMoreScreen(it) },
                    onRequestSavePrompt = { viewModel.requestSaveHoroscopePrompt() }
                )

                MainNavTab.JATHAKAM -> JathakamScreen(
                    birthData = birthData,
                    birthFormRevision = birthFormRevision,
                    report = jathakamReport,
                    selectedSubTab = jathakamSubTab,
                    validationError = validationError,
                    onSelectSubTab = { viewModel.selectJathakamSubTab(it) },
                    onSelectKeralaLocation = { viewModel.applyKeralaLocation(it, isForPartner = false) },
                    onCalculateJathakam = { data, navAfter ->
                        viewModel.updateAndCalculateBirthData(data, navigateToChartAfter = navAfter)
                    },
                    onRequestSaveHoroscope = { viewModel.requestSaveHoroscopePrompt() },
                    rewardedAdEnabled = adminConfig.adsMasterEnabled && adminConfig.rewardedAdEnabled,
                    isRewardedUnlocked = adminConfig.rewardedPredictionUnlocked,
                    onUnlockRewarded = { viewModel.unlockRewardedPrediction() },
                    onShowMessage = { viewModel.showStatusMessage(it) }
                )

                MainNavTab.PREDICTIONS -> PredictionsScreen(
                    report = jathakamReport,
                    selectedSubTab = predictionSubTab,
                    onSelectSubTab = { viewModel.selectPredictionSubTab(it) }
                )

                MainNavTab.DASHA -> DashaScreen(report = jathakamReport)

                MainNavTab.MORE -> {
                    when (moreSubScreen) {
                        MoreSubScreen.MENU -> MoreMenuGridView(
                            onSelectScreen = { viewModel.navigateToMoreScreen(it) }
                        )
                        MoreSubScreen.ASTRA_PREMIUM_CHECKOUT -> PremiumReportCheckoutGateScreen(
                            currentUser = currentUser,
                            report = jathakamReport,
                            premiumViewModel = premiumViewModel,
                            onAuthSuccess = { user -> currentUser = user },
                            onSignOutRequested = {
                                currentUser = null
                                viewModel.showStatusMessage("നിങ്ങൾ വിജയകരമായി ലോഗൗട്ട് ചെയ്തു.")
                            },
                            onOpenMyReports = { viewModel.navigateToMoreScreen(MoreSubScreen.MY_REPORTS) },
                            onBack = { viewModel.navigateToMoreScreen(MoreSubScreen.MENU) }
                        )
                        MoreSubScreen.MY_REPORTS -> MyReportsDashboardScreen(
                            currentUser = currentUser,
                            premiumViewModel = premiumViewModel,
                            activeHoroscopeReport = jathakamReport,
                            onAuthSuccess = { user -> currentUser = user },
                            onSignOutRequested = {
                                currentUser = null
                                viewModel.showStatusMessage("നിങ്ങൾ വിജയകരമായി ലോഗൗട്ട് ചെയ്തു.")
                            },
                            onGoToCheckout = { viewModel.navigateToMoreScreen(MoreSubScreen.ASTRA_PREMIUM_CHECKOUT) },
                            onBack = { viewModel.navigateToMoreScreen(MoreSubScreen.MENU) }
                        )
                        MoreSubScreen.PANCHANGA -> PanchangaFullModuleView(
                            report = jathakamReport,
                            onBack = { viewModel.navigateToMoreScreen(MoreSubScreen.MENU) }
                        )
                        MoreSubScreen.KARANA -> KaranaCalculatorAndExplanationView(
                            report = jathakamReport,
                            onBack = { viewModel.navigateToMoreScreen(MoreSubScreen.MENU) }
                        )
                        MoreSubScreen.YOGAS_DOSHAS -> YogasAndDoshasFullView(
                            report = jathakamReport,
                            onBack = { viewModel.navigateToMoreScreen(MoreSubScreen.MENU) }
                        )
                        MoreSubScreen.TRANSIT -> TransitGocharaFullView(
                            report = jathakamReport,
                            onBack = { viewModel.navigateToMoreScreen(MoreSubScreen.MENU) }
                        )
                        MoreSubScreen.COMPATIBILITY -> CompatibilityPoruthamView(
                            person1BirthData = birthData,
                            partnerBirthData = partnerBirthData,
                            compatibilityReport = compatibilityReport,
                            onUpdatePartnerBirthData = { viewModel.updatePartnerBirthData(it) },
                            onSelectPartnerLocation = { viewModel.applyKeralaLocation(it, isForPartner = true) },
                            onBack = { viewModel.navigateToMoreScreen(MoreSubScreen.MENU) }
                        )
                        MoreSubScreen.MUHURTHAM -> MuhurthamModuleView(
                            report = jathakamReport,
                            onBack = { viewModel.navigateToMoreScreen(MoreSubScreen.MENU) }
                        )
                        MoreSubScreen.ASTROLOGY_TOOLS -> AstrologyToolsAndGlossaryView(
                            report = jathakamReport,
                            onBack = { viewModel.navigateToMoreScreen(MoreSubScreen.MENU) }
                        )
                        MoreSubScreen.COMPLETE_REPORT_PDF -> CompleteReportAndPdfView(
                            report = jathakamReport,
                            onBack = { viewModel.navigateToMoreScreen(MoreSubScreen.MENU) }
                        )
                        MoreSubScreen.SAVED_AND_PRIVACY -> SavedHoroscopesAndPrivacyControlView(
                            savedList = savedHoroscopes,
                            onRequestSaveCurrent = { viewModel.requestSaveHoroscopePrompt() },
                            onLoadSaved = { viewModel.loadSavedHoroscope(it) },
                            onDeleteSingle = { viewModel.deleteSingleSavedHoroscope(it) },
                            onDeleteAll = { viewModel.deleteAllSavedHoroscopes() },
                            onClearSession = { viewModel.clearCurrentSessionData() },
                            onBack = { viewModel.navigateToMoreScreen(MoreSubScreen.MENU) }
                        )
                        MoreSubScreen.PRIVACY_POLICY -> PrivacyPolicyView(
                            onBack = { viewModel.navigateToMoreScreen(MoreSubScreen.MENU) }
                        )
                        MoreSubScreen.TERMS_AND_DATA_SAFETY -> TermsAndDataSafetyView(
                            onBack = { viewModel.navigateToMoreScreen(MoreSubScreen.MENU) }
                        )
                        MoreSubScreen.ABOUT_AND_CONTACT -> AboutAndContactView(
                            onOpenAdminPanel = { viewModel.navigateToMoreScreen(MoreSubScreen.ADMIN_PANEL) },
                            onBack = { viewModel.navigateToMoreScreen(MoreSubScreen.MENU) }
                        )
                        MoreSubScreen.ADMIN_PANEL -> SecureAdminPanelView(
                            adminConfig = adminConfig,
                            onAuthenticate = { email, token -> viewModel.authenticateAdmin(email, token) },
                            onUpdateConfig = { viewModel.updateAdminConfig(it) },
                            onLogout = { viewModel.logoutAdmin() },
                            onBack = { viewModel.navigateToMoreScreen(MoreSubScreen.ABOUT_AND_CONTACT) }
                        )
                    }
                }
            }
        }
    }
}
