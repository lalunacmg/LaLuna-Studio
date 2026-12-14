package com.example

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Collections
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Collections
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ai.configureAppCheck
import com.example.auth.signOutGoogle
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.BrandKitScreen
import com.example.ui.screens.GalleryScreen
import com.example.ui.screens.PosterDetailScreen
import com.example.ui.screens.StudioScreen
import com.example.ui.theme.LaLunaStudioTheme
import com.example.ui.theme.LocalLaLunaBrandColors
import com.example.viewmodel.AppTab
import com.example.viewmodel.PosterStudioViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure Firebase App Check with launch intent before any UI or Firebase operations
        configureAppCheck(this, intent)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )

        setContent {
            LaLunaStudioTheme {
                AppRoot()
            }
        }
    }
}

@Composable
private fun AppRoot() {
    var currentUser by remember { mutableStateOf<FirebaseUser?>(Firebase.auth.currentUser) }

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
        // Key composition and ViewModel by uid so sign-out or account switch cleanly resets state
        key(user.uid) {
            val viewModel: PosterStudioViewModel = viewModel(key = user.uid)
            LaLunaStudioApp(
                currentUser = user,
                viewModel = viewModel
            )
        }
    }
}

@Composable
private fun LaLunaStudioApp(
    currentUser: FirebaseUser,
    viewModel: PosterStudioViewModel
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val brand = LocalLaLunaBrandColors.current
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    var showAccountDialog by remember { mutableStateOf(false) }

    LaunchedEffect(currentUser.uid) {
        viewModel.refreshAuthEntitlement(currentUser)
    }

    val captionCopiedMsg = stringResource(R.string.snackbar_caption_copied)
    val savedPhotosMsg = stringResource(R.string.snackbar_saved_photos)
    val saveFailedMsg = stringResource(R.string.snackbar_save_failed)
    val hexCopiedMsg = stringResource(R.string.snackbar_hex_copied)
    val assetUpdatedMsg = stringResource(R.string.snackbar_asset_updated)
    val assetResetMsg = stringResource(R.string.snackbar_asset_reset)

    fun showMessage(msg: String) {
        coroutineScope.launch {
            snackbarHostState.showSnackbar(msg)
        }
    }

    fun performSignOut() {
        showAccountDialog = false
        signOutGoogle(
            credentialManager = credentialManager,
            scope = coroutineScope
        )
    }

    if (showAccountDialog) {
        AlertDialog(
            onDismissRequest = { showAccountDialog = false },
            containerColor = brand.charredWoodElevated,
            title = {
                Text(
                    text = stringResource(R.string.auth_signed_in_as),
                    color = brand.amberSoft,
                    style = MaterialTheme.typography.titleMedium
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = currentUser.displayName?.takeIf { it.isNotBlank() } ?: "Google User",
                        style = MaterialTheme.typography.titleSmall,
                        color = brand.warmIvory
                    )
                    if (!currentUser.email.isNullOrBlank()) {
                        Text(
                            text = currentUser.email.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = brand.latteMuted
                        )
                    }
                    Text(
                        text = if (uiState.hasVerifiedGeminiClaim) {
                            "Engine: Nano Banana 3 (Verified subscription claim)"
                        } else {
                            "Engine: ${uiState.qualityModel.modelName} (Firebase project billing)"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (uiState.hasVerifiedGeminiClaim) brand.herbBright else brand.amberSoft
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = ::performSignOut,
                    modifier = Modifier.testTag("account_dialog_sign_out_button")
                ) {
                    Text(
                        text = stringResource(R.string.auth_sign_out),
                        color = brand.flameBright
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showAccountDialog = false }) {
                    Text(
                        text = stringResource(R.string.action_dismiss),
                        color = brand.warmIvory
                    )
                }
            }
        )
    }

    // Handle back navigation on secondary tabs cleanly
    BackHandler(enabled = uiState.activeDetailPoster == null && uiState.selectedTab != AppTab.STUDIO) {
        viewModel.selectTab(AppTab.STUDIO)
    }

    Box(modifier = Modifier.fillMaxSize()) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useNavRail = maxWidth >= 600.dp

            Scaffold(
                containerColor = brand.espressoDeep,
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                bottomBar = {
                    if (!useNavRail && uiState.activeDetailPoster == null) {
                        NavigationBar(
                            containerColor = brand.charredWood,
                            contentColor = brand.warmIvory
                        ) {
                            AppTab.entries.forEach { tab ->
                                val selected = uiState.selectedTab == tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { viewModel.selectTab(tab) },
                                    icon = {
                                        Icon(
                                            imageVector = tab.icon(selected),
                                            contentDescription = stringResource(tab.labelRes())
                                        )
                                    },
                                    label = { Text(text = stringResource(tab.labelRes())) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = brand.warmIvory,
                                        selectedTextColor = brand.amberSoft,
                                        indicatorColor = brand.flameOrange.copy(alpha = 0.24f),
                                        unselectedIconColor = brand.latteMuted,
                                        unselectedTextColor = brand.latteMuted
                                    ),
                                    modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}")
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
                    if (useNavRail && uiState.activeDetailPoster == null) {
                        NavigationRail(
                            containerColor = brand.charredWood,
                            contentColor = brand.warmIvory
                        ) {
                            AppTab.entries.forEach { tab ->
                                val selected = uiState.selectedTab == tab
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { viewModel.selectTab(tab) },
                                    icon = {
                                        Icon(
                                            imageVector = tab.icon(selected),
                                            contentDescription = stringResource(tab.labelRes())
                                        )
                                    },
                                    label = { Text(text = stringResource(tab.labelRes())) },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = brand.warmIvory,
                                        selectedTextColor = brand.amberSoft,
                                        indicatorColor = brand.flameOrange.copy(alpha = 0.24f),
                                        unselectedIconColor = brand.latteMuted,
                                        unselectedTextColor = brand.latteMuted
                                    ),
                                    modifier = Modifier.testTag("nav_rail_${tab.name.lowercase()}")
                                )
                            }
                        }
                    }

                    Box(modifier = Modifier.weight(1f)) {
                        when (uiState.selectedTab) {
                            AppTab.STUDIO -> StudioScreen(
                                uiState = uiState,
                                onPromptChanged = viewModel::onPromptChanged,
                                onInsertSlashCommand = viewModel::insertSlashPosterCommand,
                                onApplyStarter = viewModel::applyPromptStarter,
                                onPhotoSelected = viewModel::onPhotoSelected,
                                onArchetypeSelected = viewModel::onArchetypeSelected,
                                onAspectRatioSelected = viewModel::onAspectRatioSelected,
                                onToggleCupMarking = viewModel::onToggleCupMarking,
                                onToggleTaglish = viewModel::onToggleTaglish,
                                onToggleExtendedFooter = viewModel::onToggleExtendedFooter,
                                onQualityModelSelected = viewModel::onQualityModelSelected,
                                onGenerateClick = { viewModel.generatePoster(forceNextLayoutVariation = false) },
                                onDismissError = viewModel::dismissGenerationError,
                                onCopyCaption = { caption ->
                                    clipboard.setText(AnnotatedString(caption))
                                    showMessage(captionCopiedMsg)
                                },
                                userPhotoUrl = currentUser.photoUrl?.toString(),
                                userDisplayName = currentUser.displayName,
                                onAccountClick = { showAccountDialog = true }
                            )
                            AppTab.GALLERY -> GalleryScreen(
                                posters = uiState.savedPosters,
                                onPosterClick = viewModel::openPosterDetail,
                                onCreateFirstClick = { viewModel.selectTab(AppTab.STUDIO) }
                            )
                            AppTab.BRAND_KIT -> BrandKitScreen(
                                customAssetPaths = uiState.customBrandAssetPaths,
                                assetRevision = uiState.brandAssetRevision,
                                onReplaceAsset = { type, uri ->
                                    viewModel.replaceBrandAsset(type, uri) { ok ->
                                        if (ok) showMessage(assetUpdatedMsg)
                                    }
                                },
                                onResetAsset = { type ->
                                    viewModel.resetBrandAsset(type) {
                                        showMessage(assetResetMsg)
                                    }
                                },
                                onCopyHex = { hex ->
                                    clipboard.setText(AnnotatedString(hex))
                                    showMessage("$hexCopiedMsg ($hex)")
                                },
                                userDisplayName = currentUser.displayName,
                                userEmail = currentUser.email,
                                userPhotoUrl = currentUser.photoUrl?.toString(),
                                onSignOut = ::performSignOut
                            )
                        }
                    }
                }
            }
        }

        // Ready-to-Post Poster Detail Overlay
        val activePoster = uiState.activeDetailPoster
        if (activePoster != null) {
            PosterDetailScreen(
                poster = activePoster,
                onClose = viewModel::closePosterDetail,
                onCopyCaption = { caption ->
                    clipboard.setText(AnnotatedString(caption))
                    showMessage(captionCopiedMsg)
                },
                onSaveToPhotos = { poster ->
                    viewModel.exportPosterToPhotos(poster) { saved ->
                        showMessage(if (saved) savedPhotosMsg else saveFailedMsg)
                    }
                },
                onSharePoster = { poster ->
                    val shareIntent = viewModel.buildShareIntent(poster)
                    if (shareIntent != null) {
                        context.startActivity(
                            Intent.createChooser(shareIntent, "Share LaLuna Poster")
                        )
                    }
                },
                onRemixLayout = {
                    viewModel.closePosterDetail()
                    viewModel.selectTab(AppTab.STUDIO)
                    viewModel.generatePoster(forceNextLayoutVariation = true)
                },
                onDeletePoster = viewModel::deletePoster
            )
        }
    }
}

private fun AppTab.labelRes(): Int = when (this) {
    AppTab.STUDIO -> R.string.nav_studio
    AppTab.GALLERY -> R.string.nav_gallery
    AppTab.BRAND_KIT -> R.string.nav_brand_kit
}

private fun AppTab.icon(selected: Boolean) = when (this) {
    AppTab.STUDIO -> if (selected) Icons.Filled.AutoAwesome else Icons.Outlined.AutoAwesome
    AppTab.GALLERY -> if (selected) Icons.Filled.Collections else Icons.Outlined.Collections
    AppTab.BRAND_KIT -> if (selected) Icons.Filled.Palette else Icons.Outlined.Palette
}
