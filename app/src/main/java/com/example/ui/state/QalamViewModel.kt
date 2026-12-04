package com.example.ui.state

import android.app.Application
import android.net.Uri
import androidx.compose.runtime.Immutable
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.BookmarkEntry
import com.example.data.model.Chapter
import com.example.data.model.ChapterAccess
import com.example.data.model.CurrencyTransactionEntry
import com.example.data.model.DataLoadState
import com.example.data.model.DiamondPackageEntry
import com.example.data.model.FeatureFlags
import com.example.data.model.FriendConnection
import com.example.data.model.InventoryItem
import com.example.data.model.Novel
import com.example.data.model.ReadingBackground
import com.example.data.model.ReadingProgressEntry
import com.example.data.model.ShopProduct
import com.example.data.model.UserProfileState
import com.example.data.preferences.AppPreferencesRepository
import com.example.data.preferences.StoredPreferences
import com.example.data.supabase.ConnectionDiagnostic
import com.example.data.supabase.SupabaseClientProvider
import com.example.data.supabase.SupabaseNovelRepository
import com.example.localization.AppLanguage
import com.example.ui.theme.AppColorTheme
import com.example.ui.theme.AppearanceMode
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.supervisorScope

@Immutable
data class QalamUiState(
    val preferences: StoredPreferences = StoredPreferences(),
    val isSupabaseConfigured: Boolean = SupabaseClientProvider.isConfigured,
    val novelsState: DataLoadState<List<Novel>> = DataLoadState.Loading,
    val novels: List<Novel> = emptyList(),
    val readingProgress: List<ReadingProgressEntry> = emptyList(),
    val shopProducts: List<ShopProduct> = emptyList(),
    val diamondPackages: List<DiamondPackageEntry> = emptyList(),
    val inventory: List<InventoryItem> = emptyList(),
    val bookmarks: List<BookmarkEntry> = emptyList(),
    val transactions: List<CurrencyTransactionEntry> = emptyList(),
    val friends: List<FriendConnection> = emptyList(),
    val unlockedChapterKeys: Set<String> = emptySet(),
    val userProfile: UserProfileState = UserProfileState(),
    val featureFlags: FeatureFlags = FeatureFlags(),
    val searchQuery: String = "",
    val selectedGenreKey: String = "all",
    val activeLocalPdfUri: Uri? = null,
    val activeLocalPdfTitle: String? = null,
    val activeRemotePdfUrl: String? = null,
    val isResolvingPdf: Boolean = false,
    val pdfResolutionError: String? = null,
    val nowMillis: Long = System.currentTimeMillis(),
    val showGuestGateDialog: Boolean = false,
    val showAuthModal: Boolean = false,
    val authBusy: Boolean = false,
    val authError: String? = null,
    val isTestingConnection: Boolean = false,
    val connectionDiagnostic: ConnectionDiagnostic? = null,
    val toastMessage: String? = null
)

class QalamViewModel(application: Application) : AndroidViewModel(application) {

    private val prefsRepo = AppPreferencesRepository(application.applicationContext)
    private val supabaseRepo = SupabaseNovelRepository()

    private val _uiState = MutableStateFlow(
        QalamUiState(
            isSupabaseConfigured = supabaseRepo.isConfigured()
        )
    )
    val uiState: StateFlow<QalamUiState> = _uiState.asStateFlow()

    init {
        SupabaseClientProvider.initialize(application.applicationContext)
        viewModelScope.launch {
            prefsRepo.preferencesFlow.collect { stored ->
                _uiState.update { it.copy(preferences = stored) }
            }
        }
        viewModelScope.launch {
            while (true) {
                delay(1000L)
                _uiState.update { it.copy(nowMillis = System.currentTimeMillis()) }
            }
        }
        refreshAllData()
    }

    fun refreshAllData() {
        viewModelScope.launch {
            val validation = supabaseRepo.validateConfig()
            if (!validation.isValid) {
                _uiState.update {
                    it.copy(
                        isSupabaseConfigured = false,
                        novelsState = DataLoadState.Error(
                            message = validation.errorSummary
                                ?: "Set SUPABASE_URL and SUPABASE_PUBLISHABLE_KEY (or SUPABASE_ANON_KEY) in AI Studio Secrets.",
                            isConfigMissing = true,
                            title = "Supabase Configuration Required"
                        ),
                        novels = emptyList(),
                        shopProducts = emptyList(),
                        diamondPackages = emptyList(),
                        connectionDiagnostic = ConnectionDiagnostic(
                            success = false,
                            summary = "Configuration Missing or Invalid",
                            detail = validation.errorSummary ?: ""
                        )
                    )
                }
                return@launch
            }

            _uiState.update { it.copy(isSupabaseConfigured = true, novelsState = DataLoadState.Loading) }

            val refreshOutcome = try {
                val payload = supervisorScope {
                    val novelsDeferred = async {
                        try {
                            Result.success(supabaseRepo.fetchPublishedNovels())
                        } catch (ce: kotlinx.coroutines.CancellationException) {
                            throw ce
                        } catch (t: Throwable) {
                            Result.failure(t)
                        }
                    }
                    val shopDeferred = async { supabaseRepo.fetchShopProducts() }
                    val packagesDeferred = async { supabaseRepo.fetchDiamondPackages() }
                    val flagsDeferred = async { supabaseRepo.fetchAppFeatureFlags() }
                    val authDeferred = async { supabaseRepo.fetchAuthenticatedUserData() }

                    val novelsResult = novelsDeferred.await()
                    val shop = shopDeferred.await()
                    val packages = packagesDeferred.await()
                    val flags = flagsDeferred.await()
                    val authSnapshot = authDeferred.await()

                    RefreshPayload(
                        novels = novelsResult.getOrThrow(),
                        shop = shop,
                        packages = packages,
                        flags = flags,
                        authSnapshot = authSnapshot
                    )
                }
                Result.success(payload)
            } catch (ce: kotlinx.coroutines.CancellationException) {
                throw ce
            } catch (t: Throwable) {
                Result.failure(t)
            }

            refreshOutcome.onSuccess { payload ->
                _uiState.update { current ->
                    current.copy(
                        novels = payload.novels,
                        novelsState = if (payload.novels.isEmpty()) DataLoadState.Empty else DataLoadState.Success(payload.novels),
                        shopProducts = payload.shop,
                        diamondPackages = payload.packages,
                        featureFlags = payload.flags,
                        userProfile = payload.authSnapshot?.profile ?: UserProfileState(isGuest = true),
                        readingProgress = payload.authSnapshot?.readingProgress ?: emptyList(),
                        bookmarks = payload.authSnapshot?.bookmarks ?: emptyList(),
                        unlockedChapterKeys = payload.authSnapshot?.unlockedChapterKeys ?: emptySet(),
                        transactions = payload.authSnapshot?.transactions ?: emptyList(),
                        inventory = payload.authSnapshot?.inventory ?: emptyList(),
                        friends = payload.authSnapshot?.friends ?: emptyList(),
                        connectionDiagnostic = ConnectionDiagnostic(
                            success = true,
                            summary = "Connected",
                            detail = "Loaded ${payload.novels.size} novel(s) from ${validation.normalizedUrl}."
                        )
                    )
                }
            }.onFailure { err ->
                val diag = SupabaseClientProvider.diagnoseError(err)
                _uiState.update { current ->
                    current.copy(
                        novels = emptyList(),
                        novelsState = DataLoadState.Error(
                            message = diag.message,
                            isConfigMissing = diag.isConfigError,
                            title = diag.title
                        ),
                        connectionDiagnostic = ConnectionDiagnostic(
                            success = false,
                            summary = diag.title,
                            detail = diag.message
                        )
                    )
                }
            }
        }
    }

    fun runConnectionDiagnostic() {
        viewModelScope.launch {
            _uiState.update { it.copy(isTestingConnection = true) }
            val result = supabaseRepo.testConnection()
            _uiState.update {
                it.copy(
                    isTestingConnection = false,
                    connectionDiagnostic = result,
                    toastMessage = result.summary
                )
            }
            if (result.success && _uiState.value.novelsState is DataLoadState.Error) {
                refreshAllData()
            }
        }
    }

    fun setAppearanceMode(mode: AppearanceMode) {
        viewModelScope.launch { prefsRepo.setAppearanceMode(mode) }
    }

    fun setColorTheme(theme: AppColorTheme) {
        viewModelScope.launch { prefsRepo.setColorTheme(theme) }
    }

    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch { prefsRepo.setLanguage(language) }
    }

    fun setReducedMotion(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setReducedMotion(enabled) }
    }

    fun setReadingBackground(bg: ReadingBackground) {
        viewModelScope.launch { prefsRepo.setReadingBackground(bg) }
    }

    fun setNightReadingMode(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setNightReadingMode(enabled) }
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun selectGenre(genreKey: String) {
        _uiState.update { it.copy(selectedGenreKey = genreKey) }
    }

    fun toggleSavedNovel(novelId: String) {
        viewModelScope.launch { prefsRepo.toggleSavedNovel(novelId) }
    }

    fun toggleLibraryNovel(novelId: String) {
        viewModelScope.launch { prefsRepo.toggleLibraryNovel(novelId) }
    }

    fun saveLastReadPage(novelId: String, chapterId: String, pageIndex: Int, totalPages: Int) {
        viewModelScope.launch {
            prefsRepo.saveLastReadPage(novelId, chapterId, pageIndex)
            if (!_uiState.value.userProfile.isGuest && supabaseRepo.isConfigured()) {
                runCatching {
                    supabaseRepo.upsertReadingProgress(novelId, chapterId, pageIndex, totalPages)
                }
            }
        }
    }

    fun toggleChapterBookmark(novelId: String, chapterId: String, pageIndex: Int) {
        val currentBookmarks = _uiState.value.bookmarks
        val exists = currentBookmarks.any { it.novelId == novelId && it.chapterId == chapterId }
        val updated = if (exists) {
            currentBookmarks.filterNot { it.novelId == novelId && it.chapterId == chapterId }
        } else {
            currentBookmarks + BookmarkEntry(novelId, chapterId, pageIndex)
        }
        _uiState.update { it.copy(bookmarks = updated) }

        if (!_uiState.value.userProfile.isGuest && supabaseRepo.isConfigured()) {
            viewModelScope.launch {
                runCatching {
                    supabaseRepo.toggleBookmark(novelId, chapterId, pageIndex, shouldSave = !exists)
                }
            }
        }
    }

    fun openAuthModal() {
        _uiState.update { it.copy(showGuestGateDialog = false, showAuthModal = true, authError = null) }
    }

    fun dismissAuthModal() {
        _uiState.update { it.copy(showAuthModal = false, authError = null) }
    }

    fun signInWithEmail(email: String, password: String) {
        val validation = supabaseRepo.validateConfig()
        if (!validation.isValid) {
            _uiState.update { it.copy(authError = validation.errorSummary) }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(authBusy = true, authError = null) }
            runCatching {
                supabaseRepo.signInWithEmail(email, password)
            }.onSuccess {
                _uiState.update { it.copy(authBusy = false, showAuthModal = false) }
                refreshAllData()
            }.onFailure { err ->
                val diag = SupabaseClientProvider.diagnoseError(err)
                _uiState.update { it.copy(authBusy = false, authError = diag.message) }
            }
        }
    }

    fun signUpWithEmail(email: String, password: String, displayName: String) {
        val validation = supabaseRepo.validateConfig()
        if (!validation.isValid) {
            _uiState.update { it.copy(authError = validation.errorSummary) }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(authBusy = true, authError = null) }
            runCatching {
                supabaseRepo.signUpWithEmail(email, password, displayName)
            }.onSuccess {
                _uiState.update {
                    it.copy(
                        authBusy = false,
                        showAuthModal = false,
                        toastMessage = "Account created. Check email if confirmation is enabled."
                    )
                }
                refreshAllData()
            }.onFailure { err ->
                val diag = SupabaseClientProvider.diagnoseError(err)
                _uiState.update { it.copy(authBusy = false, authError = diag.message) }
            }
        }
    }

    fun signOutToGuest() {
        viewModelScope.launch {
            runCatching { supabaseRepo.signOut() }
            _uiState.update {
                it.copy(
                    userProfile = UserProfileState(isGuest = true),
                    readingProgress = emptyList(),
                    bookmarks = emptyList(),
                    unlockedChapterKeys = emptySet(),
                    transactions = emptyList(),
                    inventory = emptyList(),
                    friends = emptyList()
                )
            }
        }
    }

    fun promptGuestGate() {
        _uiState.update { it.copy(showGuestGateDialog = true) }
    }

    fun dismissGuestGate() {
        _uiState.update { it.copy(showGuestGateDialog = false) }
    }

    fun clearToast() {
        _uiState.update { it.copy(toastMessage = null) }
    }

    fun unlockPaidChapter(novelId: String, chapter: Chapter, successMsg: String, insufficientMsg: String) {
        val state = _uiState.value
        if (state.userProfile.isGuest) {
            _uiState.update { it.copy(showGuestGateDialog = true) }
            return
        }
        if (chapter.access != ChapterAccess.PAID) return
        if (state.userProfile.diamondsBalance < chapter.diamondPrice) {
            _uiState.update { it.copy(toastMessage = insufficientMsg) }
            return
        }

        viewModelScope.launch {
            runCatching {
                supabaseRepo.unlockPaidChapterServerSide(chapter.id)
            }.onSuccess {
                _uiState.update { it.copy(toastMessage = successMsg) }
                refreshAllData()
            }.onFailure { err ->
                _uiState.update { it.copy(toastMessage = err.message ?: insufficientMsg) }
            }
        }
    }

    fun resolveChapterPdf(chapter: Chapter) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(isResolvingPdf = true, activeRemotePdfUrl = null, pdfResolutionError = null)
            }
            runCatching {
                supabaseRepo.resolveChapterPdfUrl(chapter)
            }.onSuccess { url ->
                _uiState.update { it.copy(isResolvingPdf = false, activeRemotePdfUrl = url) }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isResolvingPdf = false,
                        pdfResolutionError = err.message ?: "PDF file unavailable"
                    )
                }
            }
        }
    }

    fun clearReaderPdfState() {
        _uiState.update {
            it.copy(
                activeLocalPdfUri = null,
                activeLocalPdfTitle = null,
                activeRemotePdfUrl = null,
                isResolvingPdf = false,
                pdfResolutionError = null
            )
        }
    }

    fun purchaseShopProduct(product: ShopProduct, notEnoughCoinsMsg: String, boughtMsg: String) {
        val state = _uiState.value
        if (state.userProfile.isGuest) {
            _uiState.update { it.copy(showGuestGateDialog = true) }
            return
        }
        val price = if (product.isFree) 0L else product.coinPrice.toLong()
        if (state.userProfile.coinsBalance < price) {
            _uiState.update { it.copy(toastMessage = notEnoughCoinsMsg) }
            return
        }
        viewModelScope.launch {
            runCatching {
                supabaseRepo.purchaseShopProductServerSide(product.id)
            }.onSuccess {
                _uiState.update { it.copy(toastMessage = boughtMsg) }
                refreshAllData()
            }.onFailure { err ->
                _uiState.update { it.copy(toastMessage = err.message ?: notEnoughCoinsMsg) }
            }
        }
    }

    fun toggleEquipInventoryItem(productId: String) {
        val state = _uiState.value
        if (state.userProfile.isGuest) {
            _uiState.update { it.copy(showGuestGateDialog = true) }
            return
        }
        val inv = state.inventory.find { it.productId == productId } ?: return
        if (inv.inventoryId.isBlank()) return
        viewModelScope.launch {
            runCatching {
                supabaseRepo.toggleEquipInventoryItemServerSide(inv.inventoryId, !inv.isEquipped)
            }.onSuccess {
                refreshAllData()
            }.onFailure { err ->
                _uiState.update { it.copy(toastMessage = err.message) }
            }
        }
    }

    fun activateTimedItem(productId: String) {
        val state = _uiState.value
        if (state.userProfile.isGuest) {
            _uiState.update { it.copy(showGuestGateDialog = true) }
            return
        }
        val inv = state.inventory.find { it.productId == productId } ?: return
        if (inv.inventoryId.isBlank()) return
        viewModelScope.launch {
            runCatching {
                supabaseRepo.activateTimedItemServerSide(inv.inventoryId)
            }.onSuccess {
                refreshAllData()
            }.onFailure { err ->
                _uiState.update { it.copy(toastMessage = err.message) }
            }
        }
    }

    fun consumeInventoryItem(productId: String, msg: String) {
        val state = _uiState.value
        if (state.userProfile.isGuest) {
            _uiState.update { it.copy(showGuestGateDialog = true) }
            return
        }
        val inv = state.inventory.find { it.productId == productId } ?: return
        if (inv.inventoryId.isBlank()) return
        viewModelScope.launch {
            runCatching {
                supabaseRepo.consumeInventoryItemServerSide(inv.inventoryId)
            }.onSuccess {
                _uiState.update { it.copy(toastMessage = msg) }
                refreshAllData()
            }.onFailure { err ->
                _uiState.update { it.copy(toastMessage = err.message) }
            }
        }
    }

    fun claimDailyLoginReward(claimedMsg: String) {
        val state = _uiState.value
        if (state.userProfile.isGuest) {
            _uiState.update { it.copy(showGuestGateDialog = true) }
            return
        }
        viewModelScope.launch {
            runCatching {
                supabaseRepo.claimDailyLoginRewardServerSide()
            }.onSuccess { coins ->
                _uiState.update { it.copy(toastMessage = "$claimedMsg (+$coins)") }
                refreshAllData()
            }.onFailure { err ->
                _uiState.update { it.copy(toastMessage = err.message) }
            }
        }
    }

    suspend fun createWhatsappInviteCode(): String {
        val generated = runCatching { supabaseRepo.createWhatsappInviteCodeServerSide() }.getOrNull()
        return generated?.takeIf { it.isNotBlank() } ?: _uiState.value.userProfile.userId.ifBlank { "INVITE" }
    }

    fun giftCoinsToFriend(friend: FriendConnection, amount: Int, successMsg: String, failMsg: String) {
        val state = _uiState.value
        if (state.userProfile.isGuest) {
            _uiState.update { it.copy(showGuestGateDialog = true) }
            return
        }
        if (state.userProfile.coinsBalance < amount) {
            _uiState.update { it.copy(toastMessage = failMsg) }
            return
        }
        viewModelScope.launch {
            runCatching {
                supabaseRepo.giftCoinsToFriendServerSide(friend.id, amount)
            }.onSuccess {
                _uiState.update { it.copy(toastMessage = "$successMsg (${friend.displayName})") }
                refreshAllData()
            }.onFailure { err ->
                _uiState.update { it.copy(toastMessage = err.message ?: failMsg) }
            }
        }
    }

    fun openLocalPdf(uri: Uri, title: String) {
        _uiState.update {
            it.copy(activeLocalPdfUri = uri, activeLocalPdfTitle = title)
        }
    }

    fun novelProgress(novel: Novel): Float {
        val remote = _uiState.value.readingProgress.firstOrNull { it.novelId == novel.id }
        if (remote != null) return remote.readingProgress.coerceIn(0f, 1f)

        val firstCh = novel.chapters.firstOrNull() ?: return 0f
        val localPage = _uiState.value.preferences.lastReadPages["${novel.id}:${firstCh.id}"] ?: return 0f
        return (localPage.toFloat() / firstCh.pageCount.coerceAtLeast(1)).coerceIn(0.05f, 1f)
    }
}

private data class RefreshPayload(
    val novels: List<Novel>,
    val shop: List<ShopProduct>,
    val packages: List<DiamondPackageEntry>,
    val flags: FeatureFlags,
    val authSnapshot: com.example.data.supabase.AuthenticatedUserSnapshot?
)
