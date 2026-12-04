package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.data.model.InventoryItem
import com.example.data.model.ProductType
import com.example.data.model.ShopProduct
import com.example.localization.AppStrings
import com.example.localization.LocalAppLanguage
import com.example.ui.components.CurrencyBadgePill
import com.example.ui.components.GlowPrimaryButton
import com.example.ui.components.PreviewBannerStrip
import com.example.ui.components.StateMessageCard
import com.example.ui.state.QalamUiState
import com.example.ui.theme.LocalQalamPalette
import kotlin.math.max

@Composable
fun ShopScreen(
    state: QalamUiState,
    strings: AppStrings,
    onPurchaseProduct: (ShopProduct) -> Unit,
    onEquipToggle: (String) -> Unit,
    onActivateTimed: (String) -> Unit,
    onConsumeItem: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalQalamPalette.current
    val lang = LocalAppLanguage.current
    var selectedTab by remember { mutableIntStateOf(0) }
    var selectedCategory by remember { mutableStateOf("all") }

    val categories = remember(state.shopProducts, lang) {
        listOf("all" to strings.allGenres) +
            state.shopProducts.distinctBy { it.categoryName.get(lang) }.map {
                it.categoryName.get(lang) to it.categoryName.get(lang)
            }
    }

    val filteredProducts = remember(state.shopProducts, selectedCategory, lang) {
        if (selectedCategory == "all") state.shopProducts
        else state.shopProducts.filter { it.categoryName.get(lang) == selectedCategory }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(palette.background)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = strings.shopTitle,
                style = MaterialTheme.typography.headlineSmall,
                color = palette.textPrimary
            )
            CurrencyBadgePill(
                coins = state.userProfile.coinsBalance,
                diamonds = state.userProfile.diamondsBalance
            )
        }

        TabRow(
            selectedTabIndex = selectedTab,
            containerColor = palette.surface,
            contentColor = palette.accent,
            indicator = { tabPositions ->
                TabRowDefaults.SecondaryIndicator(
                    modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                    color = palette.accent
                )
            }
        ) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                modifier = Modifier.testTag("shop_tab_catalog"),
                text = { Text(strings.shopCatalogTab) }
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                modifier = Modifier.testTag("shop_tab_inventory"),
                text = { Text("${strings.inventoryTab} (${state.inventory.size})") }
            )
            Tab(
                selected = selectedTab == 2,
                onClick = { selectedTab = 2 },
                modifier = Modifier.testTag("shop_tab_diamonds"),
                text = { Text(strings.diamondsTab) }
            )
        }

        when (selectedTab) {
            0 -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    item {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(categories, key = { it.first }) { (key, label) ->
                                val selected = selectedCategory == key
                                FilterChip(
                                    selected = selected,
                                    onClick = { selectedCategory = key },
                                    label = { Text(label, style = MaterialTheme.typography.labelMedium) },
                                    shape = CircleShape,
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = palette.accent,
                                        selectedLabelColor = palette.onAccent,
                                        containerColor = palette.surface,
                                        labelColor = palette.textSecondary
                                    )
                                )
                            }
                        }
                    }

                    if (filteredProducts.isEmpty()) {
                        item {
                            StateMessageCard(
                                icon = Icons.Filled.LocalOffer,
                                title = strings.emptyShopTitle,
                                subtitle = strings.emptyShopSubtitle,
                                modifier = Modifier.testTag("empty_shop_card")
                            )
                        }
                    } else {
                        items(filteredProducts, key = { it.id }) { product ->
                            val ownedPermanent = product.type == ProductType.PERMANENT &&
                                state.inventory.any { it.productId == product.id }

                            ShopProductCard(
                                product = product,
                                ownedPermanent = ownedPermanent,
                                strings = strings,
                                onBuy = { onPurchaseProduct(product) }
                            )
                        }
                    }
                }
            }

            1 -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (state.inventory.isEmpty()) {
                        item {
                            Surface(
                                color = palette.surface,
                                shape = RoundedCornerShape(20.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(32.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Inventory2,
                                        contentDescription = null,
                                        tint = palette.accent,
                                        modifier = Modifier.size(40.dp)
                                    )
                                    Text(
                                        text = strings.inventoryTab,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = palette.textPrimary
                                    )
                                }
                            }
                        }
                    } else {
                        items(state.inventory, key = { it.productId }) { item ->
                            val product = state.shopProducts.find { it.id == item.productId }
                            if (product != null) {
                                InventoryItemCard(
                                    product = product,
                                    item = item,
                                    nowMillis = state.nowMillis,
                                    strings = strings,
                                    onEquipToggle = { onEquipToggle(product.id) },
                                    onActivateTimed = { onActivateTimed(product.id) },
                                    onConsume = { onConsumeItem(product.id) }
                                )
                            }
                        }
                    }
                }
            }

            2 -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    item {
                        PreviewBannerStrip(text = strings.diamondsBillingNote)
                    }
                    item {
                        Surface(
                            color = palette.surface,
                            shape = RoundedCornerShape(20.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Diamond,
                                        contentDescription = null,
                                        tint = palette.diamondBlue,
                                        modifier = Modifier.size(28.dp)
                                    )
                                    Text(
                                        text = "${state.userProfile.diamondsBalance} ${strings.diamondsLabel}",
                                        style = MaterialTheme.typography.titleLarge,
                                        color = palette.textPrimary
                                    )
                                }
                                Text(
                                    text = strings.diamondsNonTransferable,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = palette.textSecondary
                                )
                            }
                        }
                    }
                    items(state.diamondPackages, key = { it.id }) { pkg ->
                        Surface(
                            color = palette.surface,
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = pkg.title.get(lang),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = palette.textPrimary
                                    )
                                    Text(
                                        text = if (pkg.bonusDiamonds > 0) {
                                            "${pkg.diamondsAmount} + ${pkg.bonusDiamonds} ${strings.diamondsLabel}"
                                        } else {
                                            "${pkg.diamondsAmount} ${strings.diamondsLabel}"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.diamondBlue
                                    )
                                }
                                if (pkg.priceDisplay.isNotBlank()) {
                                    Surface(color = palette.surfaceElevated, shape = RoundedCornerShape(12.dp)) {
                                        Text(
                                            text = pkg.priceDisplay,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = palette.textPrimary,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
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

@Composable
private fun ShopProductCard(
    product: ShopProduct,
    ownedPermanent: Boolean,
    strings: AppStrings,
    onBuy: () -> Unit
) {
    val palette = LocalQalamPalette.current
    val lang = LocalAppLanguage.current

    val typeBadge = when (product.type) {
        ProductType.PERMANENT -> strings.itemPermanent
        ProductType.CONSUMABLE -> strings.itemConsumable
        ProductType.TIME_LIMITED -> strings.itemTimeLimited
    }

    val icon: ImageVector = when (product.iconKey) {
        "frame" -> Icons.Filled.WorkspacePremium
        "scroll" -> Icons.Filled.AutoAwesome
        "lantern" -> Icons.Filled.Timer
        "bundle" -> Icons.Filled.CardGiftcard
        else -> Icons.Filled.LocalOffer
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = palette.surface,
        shape = RoundedCornerShape(18.dp),
        tonalElevation = 2.dp
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(color = palette.accentSoft, shape = RoundedCornerShape(50)) {
                        Text(
                            text = typeBadge,
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.accent,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    if (product.isBundle) {
                        Surface(color = palette.coinGold.copy(alpha = 0.18f), shape = RoundedCornerShape(50)) {
                            Text(
                                text = strings.bundleTag,
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.coinGold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                    if (product.isFree) {
                        Surface(color = palette.freeBadge.copy(alpha = 0.18f), shape = RoundedCornerShape(50)) {
                            Text(
                                text = strings.freeTag,
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.freeBadge,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
                product.offerEndsLabel?.let { offer ->
                    Text(
                        text = offer.get(lang),
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.warningAmber
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    color = palette.surfaceElevated,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.size(52.dp)
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = palette.accent,
                        modifier = Modifier.padding(12.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = product.name.get(lang),
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.textPrimary
                    )
                    Text(
                        text = product.description.get(lang),
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (product.isFree) {
                        Text(
                            text = strings.freeTag,
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.freeBadge,
                            fontWeight = FontWeight.Bold
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Filled.MonetizationOn,
                            contentDescription = strings.coinsLabel,
                            tint = palette.coinGold,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = product.coinPrice.toString(),
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.textPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        product.originalCoinPrice?.let { orig ->
                            Text(
                                text = orig.toString(),
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary,
                                textDecoration = TextDecoration.LineThrough
                            )
                        }
                    }
                    product.limitedQuantityRemaining?.let { rem ->
                        Text(
                            text = "($rem)",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textSecondary
                        )
                    }
                }

                if (ownedPermanent) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = strings.ownedLabel,
                            tint = palette.freeBadge,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = strings.ownedLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.freeBadge
                        )
                    }
                } else {
                    GlowPrimaryButton(
                        text = if (product.isFree) strings.claimFree else strings.buyWithCoins,
                        onClick = onBuy
                    )
                }
            }
        }
    }
}

@Composable
private fun InventoryItemCard(
    product: ShopProduct,
    item: InventoryItem,
    nowMillis: Long,
    strings: AppStrings,
    onEquipToggle: () -> Unit,
    onActivateTimed: () -> Unit,
    onConsume: () -> Unit
) {
    val palette = LocalQalamPalette.current
    val lang = LocalAppLanguage.current

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = palette.surface,
        shape = RoundedCornerShape(18.dp)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = if (item.quantity > 1) "${product.name.get(lang)} (x${item.quantity})" else product.name.get(lang),
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.textPrimary
                )
                Text(
                    text = product.description.get(lang),
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary
                )

                if (product.type == ProductType.TIME_LIMITED) {
                    if (item.isActivated && item.activatedAtMillis != null && item.durationMinutes != null) {
                        val totalMillis = item.durationMinutes * 60_000L
                        val remainingSec = max(0L, (item.activatedAtMillis + totalMillis - nowMillis) / 1000L)
                        val hrs = remainingSec / 3600
                        val mins = (remainingSec % 3600) / 60
                        val secs = remainingSec % 60
                        Text(
                            text = "${strings.activeCountdownPrefix} %02d:%02d:%02d".format(hrs, mins, secs),
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.freeBadge,
                            fontWeight = FontWeight.Bold
                        )
                    } else {
                        Text(
                            text = strings.expiresOnActivation,
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.warningAmber
                        )
                    }
                }
            }

            Spacer(Modifier.width(10.dp))

            when (product.type) {
                ProductType.PERMANENT -> {
                    if (item.isEquipped) {
                        OutlinedButton(onClick = onEquipToggle, shape = RoundedCornerShape(14.dp)) {
                            Text(strings.equipped, color = palette.accent)
                        }
                    } else {
                        GlowPrimaryButton(text = strings.equip, onClick = onEquipToggle)
                    }
                }

                ProductType.CONSUMABLE -> {
                    GlowPrimaryButton(text = strings.consume, onClick = onConsume)
                }

                ProductType.TIME_LIMITED -> {
                    if (item.isActivated) {
                        Surface(
                            color = palette.freeBadge.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(50)
                        ) {
                            Text(
                                text = strings.equipped,
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.freeBadge,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    } else {
                        GlowPrimaryButton(text = strings.activate, onClick = onActivateTimed)
                    }
                }
            }
        }
    }
}
