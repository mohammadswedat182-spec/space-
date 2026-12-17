package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.signOut
import com.example.data.GameRepository
import com.example.model.UpgradeType
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.GalaxyScreen
import com.example.ui.screens.GamePlayScreen
import com.example.ui.screens.RocketsShopScreen
import com.example.ui.screens.UpgradesScreen
import com.example.ui.theme.CyanFuel
import com.example.ui.theme.DeepSpaceBg
import com.example.ui.theme.PlanetFuelTheme
import com.example.viewmodel.GameViewModel
import com.example.viewmodel.UiState
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

private enum class ActiveOverlay {
    NONE,
    UPGRADES_SHOP,
    ROCKETS_SHOP,
    GALAXY_MAP
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val insetsController = WindowCompat.getInsetsController(window, window.decorView)
        insetsController.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        insetsController.hide(WindowInsetsCompat.Type.systemBars())

        setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                PlanetFuelTheme {
                    AppContent()
                }
            }
        }
    }
}

@Composable
fun AppContent() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose {
            Firebase.auth.removeAuthStateListener(listener)
        }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(
            onAuthSuccess = {
                currentUser = Firebase.auth.currentUser
            }
        )
    } else {
        val uid = user.uid
        val defaultName = user.displayName?.takeIf { it.isNotBlank() } ?: "رائد الفضاء"
        key(uid) {
            GameShell(
                currentUserId = uid,
                defaultCommanderName = defaultName
            )
        }
    }
}

@Composable
private fun GameShell(
    currentUserId: String,
    defaultCommanderName: String
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: GameViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                GameViewModel(
                    repository = GameRepository(db),
                    currentUserId = currentUserId,
                    defaultCommanderName = defaultCommanderName
                )
            }
        }
    )

    val cloudPlayerState by viewModel.cloudPlayerState.collectAsStateWithLifecycle()
    val localProgress by viewModel.localProgress.collectAsStateWithLifecycle()
    val leaderboardState by viewModel.leaderboardState.collectAsStateWithLifecycle()
    val isCloudSynced by viewModel.cloudSyncStatus.collectAsStateWithLifecycle()
    val digPulse by viewModel.digPulse.collectAsStateWithLifecycle()
    val isLaunching by viewModel.isLaunching.collectAsStateWithLifecycle()
    val bursts by viewModel.bursts.collectAsStateWithLifecycle()
    val launchCelebration by viewModel.launchCelebration.collectAsStateWithLifecycle()
    val feedbackMessage by viewModel.feedbackMessage.collectAsStateWithLifecycle()
    val nearCrystalId by viewModel.nearCrystalId.collectAsStateWithLifecycle()
    val nearRocketPad by viewModel.nearRocketPad.collectAsStateWithLifecycle()

    var activeOverlay by rememberSaveable { mutableStateOf(ActiveOverlay.NONE) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(feedbackMessage) {
        val msg = feedbackMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearFeedback()
    }

    if (activeOverlay != ActiveOverlay.NONE) {
        BackHandler {
            activeOverlay = ActiveOverlay.NONE
        }
    }

    val progress = localProgress
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(DeepSpaceBg)
    ) {
        when {
            progress != null -> {
                GamePlayScreen(
                    progress = progress,
                    isCloudSynced = isCloudSynced,
                    digPulse = digPulse,
                    isLaunching = isLaunching,
                    bursts = bursts,
                    nearCrystalId = nearCrystalId,
                    nearRocketPad = nearRocketPad,
                    launchCelebration = launchCelebration,
                    onProximityChanged = { crystalId, nearPad ->
                        viewModel.updateProximity(crystalId, nearPad)
                    },
                    onDig = { viewModel.digFuel() },
                    onFillRocket = { viewModel.fillRocket() },
                    onLaunchRocket = { viewModel.launchRocket() },
                    onOpenUpgradesShop = { activeOverlay = ActiveOverlay.UPGRADES_SHOP },
                    onOpenRocketsShop = { activeOverlay = ActiveOverlay.ROCKETS_SHOP },
                    onOpenGalaxyMap = { activeOverlay = ActiveOverlay.GALAXY_MAP },
                    onDismissCelebration = { viewModel.dismissLaunchCelebration() },
                    onSignOut = {
                        viewModel.flushCloudSync()
                        signOut(credentialManager, scope)
                    },
                    modifier = Modifier.fillMaxSize()
                )

                AnimatedVisibility(
                    visible = activeOverlay != ActiveOverlay.NONE,
                    enter = fadeIn(),
                    exit = fadeOut()
                ) {
                    val scrimInteraction = remember { MutableInteractionSource() }
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.62f))
                            .clickable(
                                interactionSource = scrimInteraction,
                                indication = null,
                                onClick = { activeOverlay = ActiveOverlay.NONE }
                            )
                            .windowInsetsPadding(WindowInsets.safeDrawing)
                            .padding(horizontal = 24.dp, vertical = 14.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        val contentInteraction = remember { MutableInteractionSource() }
                        Box(
                            modifier = Modifier.clickable(
                                interactionSource = contentInteraction,
                                indication = null,
                                onClick = {}
                            )
                        ) {
                            when (activeOverlay) {
                                ActiveOverlay.UPGRADES_SHOP -> UpgradesScreen(
                                    progress = progress,
                                    onBuyUpgrade = { viewModel.buyUpgrade(it) },
                                    onClose = { activeOverlay = ActiveOverlay.NONE }
                                )
                                ActiveOverlay.ROCKETS_SHOP -> RocketsShopScreen(
                                    progress = progress,
                                    onUpgradeRocket = { viewModel.buyUpgrade(UpgradeType.ROCKET) },
                                    onClose = { activeOverlay = ActiveOverlay.NONE }
                                )
                                ActiveOverlay.GALAXY_MAP -> GalaxyScreen(
                                    progress = progress,
                                    currentUserId = currentUserId,
                                    leaderboardState = leaderboardState,
                                    onTravelToPlanet = { idx ->
                                        viewModel.travelToPlanet(idx)
                                        activeOverlay = ActiveOverlay.NONE
                                    },
                                    onRenameCommander = { viewModel.updateCommanderName(it) },
                                    onClose = { activeOverlay = ActiveOverlay.NONE }
                                )
                                ActiveOverlay.NONE -> Unit
                            }
                        }
                    }
                }
            }
            cloudPlayerState is UiState.Error -> {
                val errorMsg = (cloudPlayerState as UiState.Error).message
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = errorMsg,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.error
                    )
                    Button(
                        onClick = { viewModel.initializeProfile() },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CyanFuel,
                            contentColor = DeepSpaceBg
                        ),
                        modifier = Modifier
                            .padding(top = 16.dp)
                            .testTag("retry_cloud_sync_button")
                    ) {
                        Text(stringResource(R.string.error_retry))
                    }
                }
            }
            else -> {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    CircularProgressIndicator(
                        color = CyanFuel,
                        modifier = Modifier.size(44.dp)
                    )
                    Text(
                        text = stringResource(R.string.loading_cloud),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 14.dp)
                    )
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(top = 56.dp)
        )
    }
}
