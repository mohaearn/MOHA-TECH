package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.GroupAdd
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.MonetizationOn
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.GroupAdd
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.ads.AdMobManager
import com.example.data.preferences.OnboardingPreferences
import com.example.data.remote.HooBirriiRepository
import com.example.data.security.DeviceIntegrityChecker
import com.example.ui.auth.AuthManager
import com.example.ui.auth.AuthScreen
import com.example.ui.screens.EarnScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.ReferralScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.screens.WalletScreen
import com.example.ui.theme.CrispWhite
import com.example.ui.theme.DangerRed
import com.example.ui.theme.ElectricGold
import com.example.ui.theme.GoldMutedContainer
import com.example.ui.theme.HooBirriiTheme
import com.example.ui.theme.NavyBackground
import com.example.ui.theme.NavySurface
import com.example.ui.theme.NavySurfaceElevated
import com.example.ui.theme.SoftSlate
import com.example.ui.viewmodel.MainViewModel
import com.example.ui.viewmodel.UiState
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

private enum class AppTab(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    HOME("home", R.string.nav_home, Icons.Rounded.Home, Icons.Outlined.Home, "nav_home"),
    EARN("earn", R.string.nav_earn, Icons.Rounded.MonetizationOn, Icons.Outlined.MonetizationOn, "nav_earn"),
    REFER("refer", R.string.nav_refer, Icons.Rounded.GroupAdd, Icons.Outlined.GroupAdd, "nav_refer"),
    WALLET("wallet", R.string.nav_wallet, Icons.Rounded.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet, "nav_wallet"),
    PROFILE("profile", R.string.nav_profile, Icons.Rounded.Person, Icons.Outlined.Person, "nav_profile")
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        AdMobManager.initialize(this)
        setContent {
            HooBirriiTheme {
                HooBirriiRoot()
            }
        }
    }
}

@Composable
private fun HooBirriiRoot() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val onboardingPrefs = remember(context) { OnboardingPreferences(context.applicationContext) }
    val onboardingCompleted by onboardingPrefs.onboardingCompleted.collectAsStateWithLifecycle(
        initialValue = null
    )

    var showSplash by remember { mutableStateOf(true) }
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    LaunchedEffect(Unit) {
        val credentialManager = CredentialManager.create(context)
        AuthManager.attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = { currentUser = Firebase.auth.currentUser },
            onUnauthenticated = {},
            scope = scope
        )
    }

    when {
        showSplash || onboardingCompleted == null -> {
            SplashScreen(onSplashFinished = { showSplash = false })
        }

        onboardingCompleted == false -> {
            OnboardingScreen(
                onFinished = {
                    scope.launch { onboardingPrefs.setOnboardingCompleted(true) }
                }
            )
        }

        currentUser == null -> {
            AuthScreen(
                onSavePendingSignUpInfo = { name, code ->
                    onboardingPrefs.savePendingSignUpInfo(name, code)
                },
                onAuthSuccess = { currentUser = Firebase.auth.currentUser }
            )
        }

        else -> {
            val user = currentUser!!
            key(user.uid) {
                AuthenticatedAppShell(
                    firebaseUser = user,
                    onboardingPrefs = onboardingPrefs,
                    onSignedOut = { currentUser = null }
                )
            }
        }
    }
}

@Composable
private fun AuthenticatedAppShell(
    firebaseUser: FirebaseUser,
    onboardingPrefs: OnboardingPreferences,
    onSignedOut: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: MainViewModel = viewModel(
        key = firebaseUser.uid,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                val repo = HooBirriiRepository(db)
                val secStatus = DeviceIntegrityChecker.evaluate(app)
                MainViewModel(
                    repository = repo,
                    onboardingPrefs = onboardingPrefs,
                    currentUserId = firebaseUser.uid,
                    userDisplayName = firebaseUser.displayName ?: "Hoo Birrii Member",
                    userEmail = firebaseUser.email ?: "member@hoobirrii.app",
                    userPhotoUrl = firebaseUser.photoUrl?.toString(),
                    initialSecurityStatus = secStatus
                )
            }
        }
    )

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.updateSecurityStatus(DeviceIntegrityChecker.evaluate(context))
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val walletState by viewModel.walletState.collectAsStateWithLifecycle()
    val transactionsState by viewModel.transactionsState.collectAsStateWithLifecycle()
    val referralsState by viewModel.referralsState.collectAsStateWithLifecycle()
    val withdrawalsState by viewModel.withdrawalsState.collectAsStateWithLifecycle()
    val adminWithdrawalsState by viewModel.adminWithdrawalsState.collectAsStateWithLifecycle()
    val securityStatus by viewModel.securityStatus.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val isRewardedAdLoading by AdMobManager.isRewardedLoading.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(viewModel) {
        viewModel.events.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: AppTab.HOME.route

    if (currentRoute != AppTab.HOME.route) {
        BackHandler {
            navController.navigate(AppTab.HOME.route) {
                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
        }
    }

    fun navigateToTab(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(NavyBackground)
    ) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = NavyBackground,
            contentWindowInsets = WindowInsets.navigationBars,
            snackbarHost = {
                SnackbarHost(hostState = snackbarHostState) { data ->
                    Snackbar(
                        snackbarData = data,
                        containerColor = NavySurfaceElevated,
                        contentColor = CrispWhite,
                        actionColor = ElectricGold,
                        shape = RoundedCornerShape(14.dp)
                    )
                }
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = NavySurface,
                        contentColor = CrispWhite
                    ) {
                        AppTab.entries.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateToTab(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(id = tab.labelRes)
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(id = tab.labelRes),
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = ElectricGold,
                                    selectedTextColor = ElectricGold,
                                    indicatorColor = GoldMutedContainer,
                                    unselectedIconColor = SoftSlate,
                                    unselectedTextColor = SoftSlate
                                ),
                                modifier = Modifier.testTag(tab.testTag)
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
                    NavigationRail(
                        containerColor = NavySurface,
                        contentColor = CrispWhite,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        Spacer(modifier = Modifier.height(16.dp))
                        AppTab.entries.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateToTab(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(id = tab.labelRes)
                                    )
                                },
                                label = { Text(stringResource(id = tab.labelRes)) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = ElectricGold,
                                    selectedTextColor = ElectricGold,
                                    indicatorColor = GoldMutedContainer,
                                    unselectedIconColor = SoftSlate,
                                    unselectedTextColor = SoftSlate
                                ),
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 680.dp)
                    ) {
                        when (val wState = walletState) {
                            is UiState.Loading -> {
                                Column(
                                    modifier = Modifier.fillMaxSize(),
                                    verticalArrangement = Arrangement.Center,
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    CircularProgressIndicator(color = ElectricGold)
                                    Spacer(modifier = Modifier.height(14.dp))
                                    Text(
                                        text = "Setting up your USD Wallet...",
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = SoftSlate
                                    )
                                }
                            }

                            is UiState.Error -> {
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(24.dp),
                                    verticalArrangement = Arrangement.Center,
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = "Wallet Sync Issue",
                                        style = MaterialTheme.typography.headlineMedium,
                                        color = DangerRed
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = wState.message,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = SoftSlate,
                                        textAlign = TextAlign.Center
                                    )
                                    Spacer(modifier = Modifier.height(18.dp))
                                    Button(
                                        onClick = {
                                            AuthManager.signOut(credentialManager, scope, onSignedOut)
                                        },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = ElectricGold,
                                            contentColor = NavyBackground
                                        )
                                    ) {
                                        Text("Switch Account", fontWeight = FontWeight.Bold)
                                    }
                                }
                            }

                            is UiState.Success -> {
                                val wallet = wState.data
                                val txList = (transactionsState as? UiState.Success)?.data ?: emptyList()
                                val refList = (referralsState as? UiState.Success)?.data ?: emptyList()
                                val wdList = (withdrawalsState as? UiState.Success)?.data ?: emptyList()
                                val adminWdList = (adminWithdrawalsState as? UiState.Success)?.data ?: emptyList()
                                val todayDate = viewModel.todayUtcDate()

                                NavHost(
                                    navController = navController,
                                    startDestination = AppTab.HOME.route,
                                    modifier = Modifier.fillMaxSize()
                                ) {
                                    composable(AppTab.HOME.route) {
                                        HomeScreen(
                                            wallet = wallet,
                                            todayDate = todayDate,
                                            securityStatus = securityStatus,
                                            recentTransactions = txList,
                                            isBusy = isBusy,
                                            onDailyCheckIn = { act -> viewModel.claimDailyCheckIn(act, wallet) },
                                            onWatchRewardedAd = { act -> viewModel.watchRewardedAd(act, wallet) },
                                            onNavigateToEarn = { navigateToTab(AppTab.EARN.route) },
                                            onNavigateToRefer = { navigateToTab(AppTab.REFER.route) },
                                            onNavigateToWallet = { navigateToTab(AppTab.WALLET.route) }
                                        )
                                    }

                                    composable(AppTab.EARN.route) {
                                        EarnScreen(
                                            wallet = wallet,
                                            todayDate = todayDate,
                                            securityStatus = securityStatus,
                                            offers = viewModel.partnerOffers,
                                            isBusy = isBusy,
                                            isRewardedAdLoading = isRewardedAdLoading,
                                            onWatchRewardedAd = { act -> viewModel.watchRewardedAd(act, wallet) },
                                            onDailyCheckIn = { act -> viewModel.claimDailyCheckIn(act, wallet) },
                                            onSpinComplete = { act, cents -> viewModel.claimSpinReward(act, wallet, cents) },
                                            onCompleteOffer = { act, offer -> viewModel.completeOffer(act, wallet, offer) }
                                        )
                                    }

                                    composable(AppTab.REFER.route) {
                                        ReferralScreen(
                                            wallet = wallet,
                                            referrals = refList,
                                            isBusy = isBusy,
                                            onApplyReferralCode = { code -> viewModel.applyReferralCode(wallet, code) },
                                            onNotify = { msg ->
                                                scope.launch { snackbarHostState.showSnackbar(msg) }
                                            }
                                        )
                                    }

                                    composable(AppTab.WALLET.route) {
                                        WalletScreen(
                                            wallet = wallet,
                                            securityStatus = securityStatus,
                                            withdrawals = wdList,
                                            isBusy = isBusy,
                                            onSubmitWithdrawal = { name, method, acc, amt ->
                                                viewModel.submitWithdrawal(wallet, name, method, acc, amt)
                                            }
                                        )
                                    }

                                    composable(AppTab.PROFILE.route) {
                                        ProfileScreen(
                                            wallet = wallet,
                                            securityStatus = securityStatus,
                                            transactions = txList,
                                            isAdminUser = viewModel.isAdminUser,
                                            adminWithdrawals = adminWdList,
                                            isBusy = isBusy,
                                            onAdminReview = { wd, approve, note ->
                                                viewModel.adminReviewWithdrawal(wd, approve, note)
                                            },
                                            onSignOut = {
                                                AuthManager.signOut(credentialManager, scope, onSignedOut)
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
    }
}
