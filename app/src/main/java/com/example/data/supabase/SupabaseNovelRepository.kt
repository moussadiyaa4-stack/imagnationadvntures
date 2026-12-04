package com.example.data.supabase

import com.example.data.model.BookmarkEntry
import com.example.data.model.Chapter
import com.example.data.model.ChapterAccess
import com.example.data.model.CurrencyTransactionEntry
import com.example.data.model.DiamondPackageEntry
import com.example.data.model.FeatureFlags
import com.example.data.model.FriendConnection
import com.example.data.model.InventoryItem
import com.example.data.model.Novel
import com.example.data.model.NovelStatus
import com.example.data.model.ProductType
import com.example.data.model.ReadingProgressEntry
import com.example.data.model.ShopProduct
import com.example.data.model.UserProfileState
import com.example.localization.LocalizedText
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.functions.functions
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Order
import io.github.jan.supabase.storage.storage
import io.ktor.client.call.body
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import java.time.Instant

@Serializable
private data class NovelRow(
    val id: String,
    val title: String? = null,
    @SerialName("title_ar") val titleAr: String? = null,
    @SerialName("title_en") val titleEn: String? = null,
    @SerialName("title_fr") val titleFr: String? = null,
    val description: String? = null,
    @SerialName("description_ar") val descriptionAr: String? = null,
    @SerialName("description_en") val descriptionEn: String? = null,
    @SerialName("description_fr") val descriptionFr: String? = null,
    @SerialName("cover_image_path") val coverImagePath: String? = null,
    val author: String? = null,
    val genre: String? = null,
    @SerialName("novel_status") val novelStatus: String? = null,
    @SerialName("publication_status") val publicationStatus: String? = null,
    @SerialName("is_featured") val isFeatured: Boolean? = null,
    @SerialName("is_recommended") val isRecommended: Boolean? = null,
    val rating: Double? = null
)

@Serializable
private data class ChapterRow(
    val id: String,
    @SerialName("novel_id") val novelId: String,
    @SerialName("chapter_title") val chapterTitle: String? = null,
    @SerialName("chapter_title_ar") val chapterTitleAr: String? = null,
    @SerialName("chapter_title_en") val chapterTitleEn: String? = null,
    @SerialName("chapter_title_fr") val chapterTitleFr: String? = null,
    @SerialName("chapter_number") val chapterNumber: Int? = null,
    @SerialName("pdf_storage_path") val pdfStoragePath: String? = null,
    @SerialName("access_type") val accessType: String? = null,
    @SerialName("diamond_price") val diamondPrice: Int? = null,
    @SerialName("page_count") val pageCount: Int? = null,
    @SerialName("publication_status") val publicationStatus: String? = null
)

@Serializable
private data class ProfileRow(
    val id: String,
    @SerialName("display_name") val displayName: String? = null,
    @SerialName("avatar_url") val avatarUrl: String? = null,
    @SerialName("public_user_id") val publicUserId: String? = null,
    @SerialName("is_suspended") val isSuspended: Boolean? = null
)

@Serializable
private data class WalletRow(
    @SerialName("user_id") val userId: String,
    @SerialName("coins_balance") val coinsBalance: Long? = null,
    @SerialName("diamonds_balance") val diamondsBalance: Long? = null
)

@Serializable
private data class ReadingProgressRow(
    @SerialName("user_id") val userId: String,
    @SerialName("novel_id") val novelId: String,
    @SerialName("chapter_id") val chapterId: String,
    @SerialName("last_read_page") val lastReadPage: Int? = null,
    @SerialName("reading_progress") val readingProgress: Double? = null
)

@Serializable
private data class BookmarkRow(
    @SerialName("user_id") val userId: String,
    @SerialName("novel_id") val novelId: String,
    @SerialName("chapter_id") val chapterId: String,
    @SerialName("page_number") val pageNumber: Int? = null
)

@Serializable
private data class UnlockRow(
    @SerialName("chapter_id") val chapterId: String,
    @SerialName("novel_id") val novelId: String
)

@Serializable
private data class TransactionRow(
    val id: String,
    @SerialName("currency_type") val currencyType: String? = null,
    @SerialName("transaction_type") val transactionType: String? = null,
    val amount: Long? = null,
    val description: String? = null,
    @SerialName("created_at") val createdAt: String? = null
)

@Serializable
private data class ShopProductRow(
    val id: String,
    val slug: String? = null,
    @SerialName("name_ar") val nameAr: String? = null,
    @SerialName("name_en") val nameEn: String? = null,
    @SerialName("name_fr") val nameFr: String? = null,
    @SerialName("description_ar") val descriptionAr: String? = null,
    @SerialName("description_en") val descriptionEn: String? = null,
    @SerialName("description_fr") val descriptionFr: String? = null,
    @SerialName("category_name") val categoryName: String? = null,
    @SerialName("product_type") val productType: String? = null,
    @SerialName("coin_price") val coinPrice: Int? = null,
    @SerialName("original_coin_price") val originalCoinPrice: Int? = null,
    @SerialName("is_bundle") val isBundle: Boolean? = null,
    @SerialName("is_free") val isFree: Boolean? = null,
    @SerialName("limited_quantity_remaining") val limitedQuantityRemaining: Int? = null,
    @SerialName("duration_minutes_on_activate") val durationMinutesOnActivate: Int? = null,
    @SerialName("image_url") val imageUrl: String? = null,
    @SerialName("is_active") val isActive: Boolean? = null
)

@Serializable
private data class InventoryRow(
    val id: String,
    @SerialName("product_id") val productId: String,
    val quantity: Int? = null,
    @SerialName("is_equipped") val isEquipped: Boolean? = null,
    @SerialName("is_activated") val isActivated: Boolean? = null,
    @SerialName("activated_at") val activatedAt: String? = null,
    @SerialName("expires_at") val expiresAt: String? = null
)

@Serializable
private data class FriendshipRow(
    val id: String,
    @SerialName("user_a") val userA: String,
    @SerialName("user_b") val userB: String,
    @SerialName("created_at") val createdAt: String? = null
)

@Serializable
private data class AppSettingRow(
    val key: String,
    val value: JsonElement? = null
)

@Serializable
private data class DiamondPackageRow(
    val id: String,
    @SerialName("title_ar") val titleAr: String? = null,
    @SerialName("title_en") val titleEn: String? = null,
    @SerialName("title_fr") val titleFr: String? = null,
    @SerialName("diamonds_amount") val diamondsAmount: Int? = null,
    @SerialName("bonus_diamonds") val bonusDiamonds: Int? = null,
    @SerialName("price_display") val priceDisplay: String? = null,
    @SerialName("is_active") val isActive: Boolean? = null
)

class SupabaseNovelRepository {

    fun isConfigured(): Boolean = SupabaseClientProvider.isConfigured

    fun validateConfig(): ConfigValidationResult = SupabaseClientProvider.validateConfiguration()

    suspend fun testConnection(): ConnectionDiagnostic = SupabaseClientProvider.testDatabaseConnection()

    private fun requireClient() = SupabaseClientProvider.client
        ?: throw IllegalStateException(
            SupabaseClientProvider.validateConfiguration().errorSummary
                ?: "Supabase credentials are not configured. Set SUPABASE_URL and SUPABASE_PUBLISHABLE_KEY (or SUPABASE_ANON_KEY) in AI Studio Secrets."
        )

    private inline fun <T> runCatchingCancellable(block: () -> T): Result<T> {
        return try {
            Result.success(block())
        } catch (ce: kotlinx.coroutines.CancellationException) {
            throw ce
        } catch (t: Throwable) {
            Result.failure(t)
        }
    }

    suspend fun fetchPublishedNovels(): List<Novel> {
        val client = requireClient()
        val novelRows = client.from("novels")
            .select {
                filter { eq("publication_status", "PUBLISHED") }
                order("created_at", Order.DESCENDING)
            }
            .decodeList<NovelRow>()

        if (novelRows.isEmpty()) return emptyList()

        val chapterRows = runCatchingCancellable {
            client.from("chapters")
                .select {
                    filter { eq("publication_status", "PUBLISHED") }
                    order("chapter_number", Order.ASCENDING)
                }
                .decodeList<ChapterRow>()
        }.getOrElse { err ->
            throw IllegalStateException("Loaded ${novelRows.size} novels, but failed querying chapters: ${err.message}", err)
        }

        val chaptersByNovel = chapterRows.groupBy { it.novelId }

        return novelRows.mapIndexed { index, row ->
            val coverUrl = row.coverImagePath?.takeIf { it.isNotBlank() }?.let { path ->
                if (path.startsWith("http")) path
                else client.storage.from("novel-covers").publicUrl(path)
            }

            val baseTitle = row.title?.takeIf { it.isNotBlank() } ?: "Untitled"
            val baseDesc = row.description ?: ""
            val baseAuthor = row.author ?: ""
            val baseGenre = row.genre?.takeIf { it.isNotBlank() } ?: "General"

            val mappedChapters = (chaptersByNovel[row.id] ?: emptyList()).map { ch ->
                val chTitle = ch.chapterTitle?.takeIf { it.isNotBlank() } ?: "Chapter ${ch.chapterNumber ?: 1}"
                Chapter(
                    id = ch.id,
                    novelId = ch.novelId,
                    number = ch.chapterNumber ?: 1,
                    title = LocalizedText(
                        ar = ch.chapterTitleAr ?: chTitle,
                        en = ch.chapterTitleEn ?: chTitle,
                        fr = ch.chapterTitleFr ?: chTitle
                    ),
                    access = runCatching { ChapterAccess.valueOf((ch.accessType ?: "LOCKED").uppercase()) }
                        .getOrDefault(ChapterAccess.LOCKED),
                    diamondPrice = ch.diamondPrice ?: 0,
                    pageCount = (ch.pageCount ?: 1).coerceAtLeast(1),
                    pdfStoragePath = ch.pdfStoragePath
                )
            }

            Novel(
                id = row.id,
                title = LocalizedText(
                    ar = row.titleAr ?: baseTitle,
                    en = row.titleEn ?: baseTitle,
                    fr = row.titleFr ?: baseTitle
                ),
                author = LocalizedText(baseAuthor, baseAuthor, baseAuthor),
                description = LocalizedText(
                    ar = row.descriptionAr ?: baseDesc,
                    en = row.descriptionEn ?: baseDesc,
                    fr = row.descriptionFr ?: baseDesc
                ),
                genre = LocalizedText(baseGenre, baseGenre, baseGenre),
                genreKey = baseGenre.lowercase(),
                status = runCatching { NovelStatus.valueOf((row.novelStatus ?: "ONGOING").uppercase()) }
                    .getOrDefault(NovelStatus.ONGOING),
                isFeatured = row.isFeatured ?: false,
                isRecent = index < 5,
                isRecommended = row.isRecommended ?: false,
                rating = row.rating ?: 0.0,
                coverImagePath = row.coverImagePath,
                coverUrl = coverUrl,
                chapters = mappedChapters
            )
        }
    }

    suspend fun fetchShopProducts(): List<ShopProduct> {
        val client = SupabaseClientProvider.client ?: return emptyList()
        val rows = runCatchingCancellable {
            client.from("shop_products")
                .select {
                    filter { eq("is_active", true) }
                    order("created_at", Order.DESCENDING)
                }
                .decodeList<ShopProductRow>()
        }.getOrDefault(emptyList())

        return rows.map { row ->
            val nameEn = row.nameEn ?: row.nameAr ?: row.slug ?: "Item"
            val nameAr = row.nameAr ?: nameEn
            val nameFr = row.nameFr ?: nameEn
            val descEn = row.descriptionEn ?: row.descriptionAr ?: ""
            val descAr = row.descriptionAr ?: descEn
            val descFr = row.descriptionFr ?: descEn
            val cat = row.categoryName?.takeIf { it.isNotBlank() } ?: "Shop"

            ShopProduct(
                id = row.id,
                name = LocalizedText(ar = nameAr, en = nameEn, fr = nameFr),
                description = LocalizedText(ar = descAr, en = descEn, fr = descFr),
                categoryName = LocalizedText(ar = cat, en = cat, fr = cat),
                type = runCatching { ProductType.valueOf((row.productType ?: "PERMANENT").uppercase()) }
                    .getOrDefault(ProductType.PERMANENT),
                coinPrice = row.coinPrice ?: 0,
                originalCoinPrice = row.originalCoinPrice,
                isBundle = row.isBundle ?: false,
                isFree = row.isFree ?: false,
                limitedQuantityRemaining = row.limitedQuantityRemaining,
                durationMinutesOnActivate = row.durationMinutesOnActivate,
                iconKey = when (row.productType?.uppercase()) {
                    "CONSUMABLE" -> "scroll"
                    "TIME_LIMITED" -> "lantern"
                    else -> if (row.isBundle == true) "bundle" else "frame"
                },
                imageUrl = row.imageUrl
            )
        }
    }

    suspend fun fetchDiamondPackages(): List<DiamondPackageEntry> {
        val client = SupabaseClientProvider.client ?: return emptyList()
        val rows = runCatchingCancellable {
            client.from("diamond_packages")
                .select {
                    filter { eq("is_active", true) }
                    order("diamonds_amount", Order.ASCENDING)
                }
                .decodeList<DiamondPackageRow>()
        }.getOrDefault(emptyList())

        return rows.map { row ->
            val en = row.titleEn ?: "${row.diamondsAmount ?: 0} Diamonds"
            val ar = row.titleAr ?: en
            val fr = row.titleFr ?: en
            DiamondPackageEntry(
                id = row.id,
                title = LocalizedText(ar = ar, en = en, fr = fr),
                diamondsAmount = row.diamondsAmount ?: 0,
                bonusDiamonds = row.bonusDiamonds ?: 0,
                priceDisplay = row.priceDisplay ?: ""
            )
        }
    }

    suspend fun fetchAppFeatureFlags(): FeatureFlags {
        val client = SupabaseClientProvider.client ?: return FeatureFlags()
        val rows = runCatchingCancellable {
            client.from("app_settings")
                .select()
                .decodeList<AppSettingRow>()
        }.getOrDefault(emptyList())

        if (rows.isEmpty()) return FeatureFlags()
        val map = rows.associate { it.key to it.value }

        fun readBool(key: String, default: Boolean): Boolean {
            val el = map[key] ?: return default
            return runCatching {
                when {
                    el is JsonObject -> el["enabled"]?.jsonPrimitive?.booleanOrNull ?: default
                    else -> el.jsonPrimitive.booleanOrNull ?: default
                }
            }.getOrDefault(default)
        }

        fun readInt(key: String, default: Int): Int {
            val el = map[key] ?: return default
            return runCatching {
                when {
                    el is JsonObject -> el["amount"]?.jsonPrimitive?.intOrNull ?: default
                    else -> el.jsonPrimitive.intOrNull ?: default
                }
            }.getOrDefault(default)
        }

        return FeatureFlags(
            shopEnabled = readBool("shop_enabled", true),
            whatsappInvitesEnabled = readBool("whatsapp_invites_enabled", true),
            dailyRewardsEnabled = readBool("daily_login_rewards_enabled", true),
            readingRewardsEnabled = readBool("reading_rewards_enabled", true),
            achievementsEnabled = readBool("achievements_enabled", true),
            miniGamesEnabled = readBool("mini_games_enabled", true),
            dailyRewardCoins = readInt("daily_login_reward_coins", 40),
            readingRewardCoins = readInt("reading_reward_coins", 15),
            inviteRewardCoins = readInt("invite_reward_coins", 50)
        )
    }

    suspend fun signInWithEmail(emailInput: String, passwordInput: String) {
        val client = requireClient()
        client.auth.signInWith(Email) {
            email = emailInput.trim()
            password = passwordInput
        }
    }

    suspend fun signUpWithEmail(emailInput: String, passwordInput: String, displayNameInput: String) {
        val client = requireClient()
        client.auth.signUpWith(Email) {
            email = emailInput.trim()
            password = passwordInput
            data = buildJsonObject {
                put("display_name", displayNameInput.trim().ifEmpty { "Reader" })
            }
        }
    }

    suspend fun signOut() {
        val client = SupabaseClientProvider.client ?: return
        client.auth.signOut()
    }

    fun currentUserId(): String? {
        return SupabaseClientProvider.client?.auth?.currentUserOrNull()?.id
    }

    suspend fun fetchAuthenticatedUserData(): AuthenticatedUserSnapshot? {
        val client = SupabaseClientProvider.client ?: return null
        val user = client.auth.currentUserOrNull() ?: return null
        val uid = user.id

        val profile = runCatchingCancellable {
            client.from("profiles")
                .select { filter { eq("id", uid) } }
                .decodeSingleOrNull<ProfileRow>()
        }.getOrNull()

        val wallet = runCatchingCancellable {
            client.from("user_wallets")
                .select { filter { eq("user_id", uid) } }
                .decodeSingleOrNull<WalletRow>()
        }.getOrNull()

        val progress = runCatchingCancellable {
            client.from("user_reading_progress")
                .select {
                    filter { eq("user_id", uid) }
                    order("last_updated", Order.DESCENDING)
                }
                .decodeList<ReadingProgressRow>()
        }.getOrDefault(emptyList())

        val bookmarks = runCatchingCancellable {
            client.from("user_bookmarks")
                .select { filter { eq("user_id", uid) } }
                .decodeList<BookmarkRow>()
        }.getOrDefault(emptyList())

        val unlocks = runCatchingCancellable {
            client.from("user_chapter_unlocks")
                .select { filter { eq("user_id", uid) } }
                .decodeList<UnlockRow>()
        }.getOrDefault(emptyList())

        val transactions = runCatchingCancellable {
            client.from("currency_transactions")
                .select {
                    filter { eq("user_id", uid) }
                    order("created_at", Order.DESCENDING)
                }
                .decodeList<TransactionRow>()
        }.getOrDefault(emptyList())

        val inventory = runCatchingCancellable {
            client.from("user_inventory")
                .select { filter { eq("user_id", uid) } }
                .decodeList<InventoryRow>()
        }.getOrDefault(emptyList())

        val friendships = runCatchingCancellable {
            client.from("friendships")
                .select()
                .decodeList<FriendshipRow>()
        }.getOrDefault(emptyList())

        val totalPagesRead = progress.sumOf { it.lastReadPage ?: 1 }
        return AuthenticatedUserSnapshot(
            profile = UserProfileState(
                isGuest = false,
                authUserId = uid,
                displayName = profile?.displayName?.ifBlank { user.email ?: "Reader" } ?: (user.email ?: "Reader"),
                avatarUrl = profile?.avatarUrl,
                userId = profile?.publicUserId ?: "",
                coinsBalance = wallet?.coinsBalance ?: 0L,
                diamondsBalance = wallet?.diamondsBalance ?: 0L,
                chaptersRead = progress.size,
                pagesRead = totalPagesRead,
                isSuspended = profile?.isSuspended ?: false
            ),
            readingProgress = progress.map {
                ReadingProgressEntry(
                    novelId = it.novelId,
                    chapterId = it.chapterId,
                    lastReadPage = it.lastReadPage ?: 1,
                    readingProgress = (it.readingProgress ?: 0.0).toFloat()
                )
            },
            bookmarks = bookmarks.map {
                BookmarkEntry(it.novelId, it.chapterId, it.pageNumber ?: 1)
            },
            unlockedChapterKeys = unlocks.map { "${it.novelId}:${it.chapterId}" }.toSet(),
            transactions = transactions.map {
                CurrencyTransactionEntry(
                    id = it.id,
                    currencyType = it.currencyType ?: "COINS",
                    transactionType = it.transactionType ?: "ADJUSTMENT",
                    amount = it.amount ?: 0L,
                    description = it.description ?: "",
                    createdAt = it.createdAt ?: ""
                )
            },
            inventory = inventory.map { row ->
                val actMillis = row.activatedAt?.let { runCatching { Instant.parse(it).toEpochMilli() }.getOrNull() }
                val expMillis = row.expiresAt?.let { runCatching { Instant.parse(it).toEpochMilli() }.getOrNull() }
                InventoryItem(
                    inventoryId = row.id,
                    productId = row.productId,
                    quantity = row.quantity ?: 1,
                    isEquipped = row.isEquipped ?: false,
                    isActivated = row.isActivated ?: false,
                    activatedAtMillis = actMillis,
                    expiresAtMillis = expMillis,
                    durationMinutes = if (actMillis != null && expMillis != null && expMillis > actMillis) {
                        ((expMillis - actMillis) / 60_000L).toInt()
                    } else null
                )
            },
            friends = friendships.map { f ->
                val friendId = if (f.userA == uid) f.userB else f.userA
                FriendConnection(
                    id = friendId,
                    displayName = friendId.take(8),
                    invitedViaWhatsappAt = f.createdAt?.take(10) ?: ""
                )
            }
        )
    }

    suspend fun upsertReadingProgress(
        novelId: String,
        chapterId: String,
        page: Int,
        totalPages: Int
    ) {
        val client = SupabaseClientProvider.client ?: return
        val uid = client.auth.currentUserOrNull()?.id ?: return
        val ratio = (page.toDouble() / totalPages.coerceAtLeast(1)).coerceIn(0.0, 1.0)
        client.from("user_reading_progress").upsert(
            ReadingProgressRow(
                userId = uid,
                novelId = novelId,
                chapterId = chapterId,
                lastReadPage = page,
                readingProgress = ratio
            )
        ) {
            onConflict = "user_id,novel_id,chapter_id"
        }
    }

    suspend fun toggleBookmark(novelId: String, chapterId: String, pageNumber: Int, shouldSave: Boolean) {
        val client = SupabaseClientProvider.client ?: return
        val uid = client.auth.currentUserOrNull()?.id ?: return
        if (shouldSave) {
            client.from("user_bookmarks").upsert(
                BookmarkRow(uid, novelId, chapterId, pageNumber)
            ) {
                onConflict = "user_id,novel_id,chapter_id"
            }
        } else {
            client.from("user_bookmarks").delete {
                filter {
                    eq("user_id", uid)
                    eq("novel_id", novelId)
                    eq("chapter_id", chapterId)
                }
            }
        }
    }

    suspend fun unlockPaidChapterServerSide(chapterId: String) {
        val client = requireClient()
        client.postgrest.rpc(
            function = "unlock_paid_chapter",
            parameters = buildJsonObject {
                put("p_chapter_id", chapterId)
            }
        )
    }

    suspend fun purchaseShopProductServerSide(productId: String) {
        val client = requireClient()
        client.postgrest.rpc(
            function = "purchase_shop_product",
            parameters = buildJsonObject {
                put("p_product_id", productId)
            }
        )
    }

    suspend fun activateTimedItemServerSide(inventoryId: String) {
        val client = requireClient()
        client.postgrest.rpc(
            function = "activate_inventory_item",
            parameters = buildJsonObject {
                put("p_inventory_id", inventoryId)
            }
        )
    }

    suspend fun consumeInventoryItemServerSide(inventoryId: String) {
        val client = requireClient()
        client.postgrest.rpc(
            function = "consume_inventory_item",
            parameters = buildJsonObject {
                put("p_inventory_id", inventoryId)
            }
        )
    }

    suspend fun toggleEquipInventoryItemServerSide(inventoryId: String, equip: Boolean) {
        val client = requireClient()
        client.postgrest.rpc(
            function = "toggle_equip_inventory_item",
            parameters = buildJsonObject {
                put("p_inventory_id", inventoryId)
                put("p_equip", equip)
            }
        )
    }

    suspend fun claimDailyLoginRewardServerSide(): Int {
        val client = requireClient()
        val res = client.postgrest.rpc(function = "claim_daily_login_reward")
        return runCatching {
            val obj = SupabaseClientProvider.tolerantJson.decodeFromString<JsonObject>(res.data)
            obj["coins_awarded"]?.jsonPrimitive?.intOrNull ?: 0
        }.getOrDefault(0)
    }

    suspend fun createWhatsappInviteCodeServerSide(): String? {
        val client = requireClient()
        val res = client.postgrest.rpc(function = "create_whatsapp_invite")
        return runCatching {
            val obj = SupabaseClientProvider.tolerantJson.decodeFromString<JsonObject>(res.data)
            obj["invite_code"]?.jsonPrimitive?.content
        }.getOrNull()
    }

    suspend fun giftCoinsToFriendServerSide(friendUserId: String, amount: Int) {
        val client = requireClient()
        client.postgrest.rpc(
            function = "transfer_coins_to_friend",
            parameters = buildJsonObject {
                put("p_friend_user_id", friendUserId)
                put("p_amount", amount)
            }
        )
    }

    suspend fun resolveChapterPdfUrl(chapter: Chapter): String {
        val client = requireClient()
        val path = chapter.pdfStoragePath?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("This chapter has no PDF file attached yet.")

        return when (chapter.access) {
            ChapterAccess.FREE -> {
                if (path.startsWith("http")) path
                else client.storage.from("chapter-pdfs-free").publicUrl(path)
            }

            ChapterAccess.PAID -> {
                val response = client.functions.invoke(
                    function = "get-chapter-pdf-url",
                    body = buildJsonObject { put("chapterId", chapter.id) }
                )
                val json = response.body<JsonObject>()
                json["url"]?.jsonPrimitive?.content
                    ?: throw IllegalStateException("Server did not issue a signed PDF URL.")
            }

            ChapterAccess.LOCKED -> throw IllegalStateException("This chapter is currently locked.")
        }
    }
}

data class AuthenticatedUserSnapshot(
    val profile: UserProfileState,
    val readingProgress: List<ReadingProgressEntry>,
    val bookmarks: List<BookmarkEntry>,
    val unlockedChapterKeys: Set<String>,
    val transactions: List<CurrencyTransactionEntry>,
    val inventory: List<InventoryItem>,
    val friends: List<FriendConnection>
)
