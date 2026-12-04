package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.localization.LocalAppLanguage
import com.example.localization.stringsFor
import com.example.ui.components.MainTab
import com.example.ui.components.QalamBottomNavBar
import com.example.ui.components.QalamNavigationRail
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.NovelDetailsScreen
import com.example.ui.screens.PdfReaderScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.SavedScreen
import com.example.ui.screens.ShopScreen
import com.example.ui.state.QalamViewModel
import com.example.ui.theme.LocalQalamPalette
import com.example.ui.theme.QalamTheme

private sealed interface AppRoute {
    data object MainTabs : AppRoute
    data class NovelDetails(val novelId: String) : AppRoute
    data class PdfReader(val novelId: String?, val chapterId: String?) : AppRoute
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            QalamAppRoot()
        }
    }
}

@Composable
fun QalamAppRoot(viewModel: QalamViewModel = viewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val prefs = state.preferences
    val strings = remember(prefs.language) { stringsFor(prefs.language) }

    var selectedTab by rememberSaveable { mutableStateOf(MainTab.HOME) }
    var activeNovelId by rememberSaveable { mutableStateOf<String?>(null) }
    var activeReaderNovelId by rememberSaveable { mutableStateOf<String?>(null) }
    var activeReaderChapterId by rememberSaveable { mutableStateOf<String?>(null) }
    var isReadingLocalPdf by rememberSaveable { mutableStateOf(false) }

    val currentRoute: AppRoute = when {
        isReadingLocalPdf || (activeReaderNovelId != null && activeReaderChapterId != null) ->
            AppRoute.PdfReader(activeReaderNovelId, activeReaderChapterId)
        activeNovelId != null -> AppRoute.NovelDetails(activeNovelId!!)
        else -> AppRoute.MainTabs
    }

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(state.toastMessage) {
        val msg = state.toastMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearToast()
        }
    }

    CompositionLocalProvider(
        LocalAppLanguage provides prefs.language,
        LocalLayoutDirection provides prefs.language.layoutDirection
    ) {
        QalamTheme(
            appearanceMode = prefs.appearanceMode,
            colorTheme = prefs.colorTheme,
            reducedMotion = prefs.reducedMotion
        ) {
            val palette = LocalQalamPalette.current
            val animDuration = if (prefs.reducedMotion) 0 else 260

            AnimatedContent(
                targetState = currentRoute,
                transitionSpec = {
                    (fadeIn(tween(animDuration)) + slideInHorizontally(tween(animDuration)) { it / 12 })
                        .togetherWith(fadeOut(tween(animDuration)) + slideOutHorizontally(tween(animDuration)) { -it / 12 })
                },
                label = "routeTransition"
            ) { route ->
                when (route) {
                    is AppRoute.PdfReader -> {
                        val novel = state.novels.find { it.id == route.novelId }
                        val chapter = novel?.chapters?.find { it.id == route.chapterId }
                        val savedPage = if (novel != null && chapter != null) {
                            state.readingProgress.firstOrNull {
                                it.novelId == novel.id && it.chapterId == chapter.id
                            }?.lastReadPage
                                ?: state.preferences.lastReadPages["${novel.id}:${chapter.id}"]
                                ?: 1
                        } else 1
                        val isBookmarked = novel != null && chapter != null &&
                            state.bookmarks.any { it.novelId == novel.id && it.chapterId == chapter.id }

                        PdfReaderScreen(
                            novel = novel,
                            chapter = chapter,
                            localPdfUri = if (isReadingLocalPdf) state.activeLocalPdfUri else null,
                            localPdfTitle = if (isReadingLocalPdf) state.activeLocalPdfTitle else null,
                            remotePdfUrl = if (!isReadingLocalPdf) state.activeRemotePdfUrl else null,
                            isResolvingPdf = state.isResolvingPdf,
                            pdfResolutionError = state.pdfResolutionError,
                            initialPage = savedPage,
                            readingBackground = prefs.readingBackground,
                            nightReadingMode = prefs.nightReadingMode,
                            isBookmarked = isBookmarked,
                            strings = strings,
                            onBack = {
                                activeReaderNovelId = null
                                activeReaderChapterId = null
                                isReadingLocalPdf = false
                                viewModel.clearReaderPdfState()
                            },
                            onPageChanged = { page, total ->
                                if (novel != null && chapter != null) {
                                    viewModel.saveLastReadPage(novel.id, chapter.id, page, total)
                                }
                            },
                            onToggleBookmark = { page ->
                                if (novel != null && chapter != null) {
                                    viewModel.toggleChapterBookmark(novel.id, chapter.id, page)
                                }
                            },
                            onSelectBackground = viewModel::setReadingBackground,
                            onToggleNightMode = viewModel::setNightReadingMode
                        )
                    }

                    is AppRoute.NovelDetails -> {
                        val novel = state.novels.find { it.id == route.novelId }
                        if (novel != null) {
                            NovelDetailsScreen(
                                novel = novel,
                                state = state,
                                strings = strings,
                                onBack = { activeNovelId = null },
                                onToggleSave = { viewModel.toggleSavedNovel(novel.id) },
                                onToggleLibrary = { viewModel.toggleLibraryNovel(novel.id) },
                                onOpenChapter = { chapter ->
                                    activeReaderNovelId = novel.id
                                    activeReaderChapterId = chapter.id
                                    viewModel.resolveChapterPdf(chapter)
                                },
                                onUnlockPaidChapter = { chapter ->
                                    viewModel.unlockPaidChapter(
                                        novelId = novel.id,
                                        chapter = chapter,
                                        successMsg = strings.unlockSuccessNote,
                                        insufficientMsg = strings.insufficientDiamonds
                                    )
                                },
                                onRequireAccount = viewModel::promptGuestGate
                            )
                        }
                    }

                    AppRoute.MainTabs -> {
                        BoxWithConstraints(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(palette.background)
                        ) {
                            val useRail = maxWidth >= 600.dp

                            Scaffold(
                                containerColor = palette.background,
                                contentWindowInsets = WindowInsets.safeDrawing,
                                snackbarHost = { SnackbarHost(snackbarHostState) },
                                bottomBar = {
                                    if (!useRail) {
                                        QalamBottomNavBar(
                                            selectedTab = selectedTab,
                                            onSelectTab = { selectedTab = it },
                                            strings = strings
                                        )
                                    }
                                }
                            ) { innerPadding ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(innerPadding)
                                ) {
                                    if (useRail) {
                                        QalamNavigationRail(
                                            selectedTab = selectedTab,
                                            onSelectTab = { selectedTab = it },
                                            strings = strings
                                        )
                                    }
                                    Box(modifier = Modifier.weight(1f)) {
                                        when (selectedTab) {
                                            MainTab.HOME -> HomeScreen(
                                                state = state,
                                                strings = strings,
                                                onSearchChange = viewModel::updateSearchQuery,
                                                onSelectGenre = viewModel::selectGenre,
                                                onOpenNovel = { activeNovelId = it },
                                                onOpenChapterReader = { nId, cId ->
                                                    val chapter = state.novels.find { it.id == nId }
                                                        ?.chapters?.find { it.id == cId }
                                                    if (chapter != null) {
                                                        activeReaderNovelId = nId
                                                        activeReaderChapterId = cId
                                                        viewModel.resolveChapterPdf(chapter)
                                                    }
                                                },
                                                onOpenShop = { selectedTab = MainTab.SHOP },
                                                onRetryLoad = viewModel::refreshAllData
                                            )

                                            MainTab.LIBRARY -> LibraryScreen(
                                                state = state,
                                                strings = strings,
                                                onOpenNovel = { activeNovelId = it },
                                                onResumeChapter = { nId, cId ->
                                                    val chapter = state.novels.find { it.id == nId }
                                                        ?.chapters?.find { it.id == cId }
                                                    if (chapter != null) {
                                                        activeReaderNovelId = nId
                                                        activeReaderChapterId = cId
                                                        viewModel.resolveChapterPdf(chapter)
                                                    }
                                                },
                                                onOpenLocalPdf = { uri, title ->
                                                    viewModel.openLocalPdf(uri, title)
                                                    isReadingLocalPdf = true
                                                },
                                                onRetryLoad = viewModel::refreshAllData
                                            )

                                            MainTab.SAVED -> SavedScreen(
                                                state = state,
                                                strings = strings,
                                                onOpenNovel = { activeNovelId = it },
                                                onOpenChapter = { nId, cId ->
                                                    val chapter = state.novels.find { it.id == nId }
                                                        ?.chapters?.find { it.id == cId }
                                                    if (chapter != null) {
                                                        activeReaderNovelId = nId
                                                        activeReaderChapterId = cId
                                                        viewModel.resolveChapterPdf(chapter)
                                                    }
                                                },
                                                onToggleSaveNovel = viewModel::toggleSavedNovel,
                                                onRemoveBookmark = viewModel::toggleChapterBookmark
                                            )

                                            MainTab.SHOP -> ShopScreen(
                                                state = state,
                                                strings = strings,
                                                onPurchaseProduct = { product ->
                                                    viewModel.purchaseShopProduct(
                                                        product = product,
                                                        notEnoughCoinsMsg = strings.notEnoughCoinsLabel,
                                                        boughtMsg = "${product.name.get(prefs.language)} ✓"
                                                    )
                                                },
                                                onEquipToggle = viewModel::toggleEquipInventoryItem,
                                                onActivateTimed = viewModel::activateTimedItem,
                                                onConsumeItem = { id ->
                                                    viewModel.consumeInventoryItem(id, "✓")
                                                }
                                            )

                                            MainTab.PROFILE -> ProfileScreen(
                                                state = state,
                                                strings = strings,
                                                onSelectAppearance = viewModel::setAppearanceMode,
                                                onSelectColorTheme = viewModel::setColorTheme,
                                                onSelectLanguage = viewModel::setLanguage,
                                                onToggleReducedMotion = viewModel::setReducedMotion,
                                                onOpenAuthModal = viewModel::openAuthModal,
                                                onSignOutToGuest = viewModel::signOutToGuest,
                                                onOpenInventoryShortcut = { selectedTab = MainTab.SHOP },
                                                onClaimDailyLogin = {
                                                    viewModel.claimDailyLoginReward(strings.dailyClaimed)
                                                },
                                                onTestConnection = viewModel::runConnectionDiagnostic,
                                                onGiftCoinsToFriend = { friend, amount ->
                                                    viewModel.giftCoinsToFriend(
                                                        friend = friend,
                                                        amount = amount,
                                                        successMsg = "${strings.giftCoinsAction} (-$amount)",
                                                        failMsg = strings.notEnoughCoinsLabel
                                                    )
                                                },
                                                onRequireAccount = viewModel::promptGuestGate
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (state.showGuestGateDialog) {
                AlertDialog(
                    onDismissRequest = viewModel::dismissGuestGate,
                    containerColor = palette.surface,
                    title = {
                        Text(strings.guestActionTitle, color = palette.textPrimary)
                    },
                    text = {
                        Text(strings.guestActionMessage, color = palette.textSecondary)
                    },
                    confirmButton = {
                        Button(
                            onClick = viewModel::openAuthModal,
                            colors = ButtonDefaults.buttonColors(containerColor = palette.accent)
                        ) {
                            Text(strings.switchToPreviewMember, color = palette.onAccent)
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = viewModel::dismissGuestGate) {
                            Text(strings.cancel, color = palette.textSecondary)
                        }
                    }
                )
            }

            if (state.showAuthModal) {
                SupabaseAuthDialog(
                    strings = strings,
                    isBusy = state.authBusy,
                    errorMessage = state.authError,
                    onDismiss = viewModel::dismissAuthModal,
                    onSignIn = viewModel::signInWithEmail,
                    onSignUp = viewModel::signUpWithEmail
                )
            }
        }
    }
}

@Composable
private fun SupabaseAuthDialog(
    strings: com.example.localization.AppStrings,
    isBusy: Boolean,
    errorMessage: String?,
    onDismiss: () -> Unit,
    onSignIn: (String, String) -> Unit,
    onSignUp: (String, String, String) -> Unit
) {
    val palette = LocalQalamPalette.current
    var isSignUp by remember { mutableStateOf(false) }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var displayName by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.surface,
        title = {
            Text(
                text = if (isSignUp) strings.signUpTitle else strings.signInTitle,
                color = palette.textPrimary
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (isSignUp) {
                    OutlinedTextField(
                        value = displayName,
                        onValueChange = { displayName = it },
                        label = { Text(strings.displayNameLabel) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text(strings.emailLabel) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text(strings.passwordLabel) },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (!errorMessage.isNullOrBlank()) {
                    Text(
                        text = errorMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.accent
                    )
                }
                TextButton(onClick = { isSignUp = !isSignUp }) {
                    Text(
                        text = if (isSignUp) strings.signInTitle else strings.signUpTitle,
                        color = palette.accent
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (isSignUp) onSignUp(email, password, displayName)
                    else onSignIn(email, password)
                },
                enabled = !isBusy && email.isNotBlank() && password.length >= 6,
                colors = ButtonDefaults.buttonColors(containerColor = palette.accent)
            ) {
                if (isBusy) {
                    CircularProgressIndicator(
                        color = palette.onAccent,
                        strokeWidth = 2.dp
                    )
                } else {
                    Text(
                        text = if (isSignUp) strings.createAccountAction else strings.signInAction,
                        color = palette.onAccent
                    )
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.cancel, color = palette.textSecondary)
            }
        }
    )
}
