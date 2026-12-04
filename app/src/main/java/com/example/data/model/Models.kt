package com.example.data.model

import androidx.compose.runtime.Immutable
import com.example.localization.LocalizedText

enum class NovelStatus {
    ONGOING,
    COMPLETED
}

enum class ChapterAccess {
    FREE,
    PAID,
    LOCKED
}

enum class ReadingBackground {
    THEME_DEFAULT,
    WARM_PARCHMENT,
    PURE_WHITE,
    SEPIA_DARK,
    OBSIDIAN_NIGHT
}

enum class PdfFitMode {
    FIT_WIDTH,
    FIT_PAGE
}

enum class ProductType {
    PERMANENT,
    CONSUMABLE,
    TIME_LIMITED
}

sealed interface DataLoadState<out T> {
    data object Loading : DataLoadState<Nothing>
    data object Empty : DataLoadState<Nothing>
    data class Error(
        val message: String,
        val isConfigMissing: Boolean = false,
        val title: String? = null
    ) : DataLoadState<Nothing>
    data class Success<T>(val data: T) : DataLoadState<T>
}

@Immutable
data class Chapter(
    val id: String,
    val novelId: String,
    val number: Int,
    val title: LocalizedText,
    val access: ChapterAccess,
    val diamondPrice: Int = 0,
    val pageCount: Int = 1,
    val pdfStoragePath: String? = null
)

@Immutable
data class Novel(
    val id: String,
    val title: LocalizedText,
    val author: LocalizedText,
    val description: LocalizedText,
    val genre: LocalizedText,
    val genreKey: String,
    val status: NovelStatus,
    val isFeatured: Boolean,
    val isRecent: Boolean,
    val isRecommended: Boolean,
    val rating: Double,
    val coverImagePath: String? = null,
    val coverUrl: String? = null,
    val chapters: List<Chapter> = emptyList()
)

@Immutable
data class ReadingProgressEntry(
    val novelId: String,
    val chapterId: String,
    val lastReadPage: Int,
    val readingProgress: Float
)

@Immutable
data class ShopProduct(
    val id: String,
    val name: LocalizedText,
    val description: LocalizedText,
    val categoryName: LocalizedText,
    val type: ProductType,
    val coinPrice: Int,
    val originalCoinPrice: Int? = null,
    val isBundle: Boolean = false,
    val isFree: Boolean = false,
    val limitedQuantityRemaining: Int? = null,
    val offerEndsLabel: LocalizedText? = null,
    val durationMinutesOnActivate: Int? = null,
    val iconKey: String = "offer",
    val imageUrl: String? = null
)

@Immutable
data class InventoryItem(
    val inventoryId: String = "",
    val productId: String,
    val quantity: Int = 1,
    val isEquipped: Boolean = false,
    val isActivated: Boolean = false,
    val activatedAtMillis: Long? = null,
    val expiresAtMillis: Long? = null,
    val durationMinutes: Int? = null
)

@Immutable
data class FriendConnection(
    val id: String,
    val displayName: String,
    val invitedViaWhatsappAt: String
)

@Immutable
data class BookmarkEntry(
    val novelId: String,
    val chapterId: String,
    val pageIndex: Int
)

@Immutable
data class CurrencyTransactionEntry(
    val id: String,
    val currencyType: String,
    val transactionType: String,
    val amount: Long,
    val description: String,
    val createdAt: String
)

@Immutable
data class DiamondPackageEntry(
    val id: String,
    val title: LocalizedText,
    val diamondsAmount: Int,
    val bonusDiamonds: Int,
    val priceDisplay: String
)

@Immutable
data class UserProfileState(
    val isGuest: Boolean = true,
    val authUserId: String? = null,
    val displayName: String = "Guest",
    val avatarUrl: String? = null,
    val userId: String = "",
    val coinsBalance: Long = 0L,
    val diamondsBalance: Long = 0L,
    val chaptersRead: Int = 0,
    val pagesRead: Int = 0,
    val isSuspended: Boolean = false
)

@Immutable
data class FeatureFlags(
    val shopEnabled: Boolean = true,
    val whatsappInvitesEnabled: Boolean = true,
    val dailyRewardsEnabled: Boolean = true,
    val readingRewardsEnabled: Boolean = true,
    val achievementsEnabled: Boolean = true,
    val miniGamesEnabled: Boolean = true,
    val dailyRewardCoins: Int = 40,
    val readingRewardCoins: Int = 15,
    val inviteRewardCoins: Int = 50
)
