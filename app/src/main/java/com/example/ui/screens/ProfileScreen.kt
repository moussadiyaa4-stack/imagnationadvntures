package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.FriendConnection
import com.example.localization.AppLanguage
import com.example.localization.AppStrings
import com.example.localization.LocalAppLanguage
import com.example.ui.components.GlowPrimaryButton
import com.example.ui.components.PreviewBannerStrip
import com.example.ui.state.QalamUiState
import com.example.ui.theme.AppColorTheme
import com.example.ui.theme.AppearanceMode
import com.example.ui.theme.LocalQalamPalette
import com.example.ui.theme.paletteFor

@Composable
fun ProfileScreen(
    state: QalamUiState,
    strings: AppStrings,
    onSelectAppearance: (AppearanceMode) -> Unit,
    onSelectColorTheme: (AppColorTheme) -> Unit,
    onSelectLanguage: (AppLanguage) -> Unit,
    onToggleReducedMotion: (Boolean) -> Unit,
    onOpenAuthModal: () -> Unit,
    onSignOutToGuest: () -> Unit,
    onOpenInventoryShortcut: () -> Unit,
    onClaimDailyLogin: () -> Unit,
    onTestConnection: () -> Unit,
    onGiftCoinsToFriend: (FriendConnection, Int) -> Unit,
    onRequireAccount: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalQalamPalette.current
    val lang = LocalAppLanguage.current
    val context = LocalContext.current

    val hasEquippedFrame = state.inventory.any { it.productId == "item_frame_crimson_gold" && it.isEquipped }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(palette.background)
            .testTag("profile_list"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                text = strings.profileTitle,
                style = MaterialTheme.typography.headlineSmall,
                color = palette.textPrimary
            )
        }

        // User Card
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = palette.surface,
                shape = RoundedCornerShape(22.dp),
                tonalElevation = 2.dp
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(68.dp)
                                .clip(CircleShape)
                                .background(palette.accentSoft)
                                .then(
                                    if (hasEquippedFrame) {
                                        Modifier.border(3.dp, palette.coinGold, CircleShape)
                                    } else {
                                        Modifier.border(1.5.dp, palette.divider, CircleShape)
                                    }
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Person,
                                contentDescription = state.userProfile.displayName,
                                tint = palette.accent,
                                modifier = Modifier.size(34.dp)
                            )
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (state.userProfile.isGuest) strings.guestModeBadge else state.userProfile.displayName,
                                style = MaterialTheme.typography.titleLarge,
                                color = palette.textPrimary
                            )
                            Text(
                                text = if (state.userProfile.isGuest) {
                                    strings.guestActionMessage
                                } else {
                                    "${strings.userIdLabel}: ${state.userProfile.userId}"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary
                            )
                        }
                    }

                    // Balances Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            modifier = Modifier.weight(1f),
                            color = palette.surfaceElevated,
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.MonetizationOn,
                                    contentDescription = strings.coinsLabel,
                                    tint = palette.coinGold
                                )
                                Column {
                                    Text(
                                        text = state.userProfile.coinsBalance.toString(),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = palette.textPrimary,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = strings.coinsLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.textSecondary
                                    )
                                }
                            }
                        }

                        Surface(
                            modifier = Modifier.weight(1f),
                            color = palette.surfaceElevated,
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Diamond,
                                    contentDescription = strings.diamondsLabel,
                                    tint = palette.diamondBlue
                                )
                                Column {
                                    Text(
                                        text = state.userProfile.diamondsBalance.toString(),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = palette.textPrimary,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = strings.diamondsLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.textSecondary
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (state.userProfile.isGuest) {
                            GlowPrimaryButton(
                                text = strings.switchToPreviewMember,
                                onClick = onOpenAuthModal,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("open_auth_modal_button")
                            )
                        } else {
                            OutlinedButton(
                                onClick = onSignOutToGuest,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(strings.signOutToGuest, color = palette.textPrimary)
                            }
                        }
                        OutlinedButton(
                            onClick = onOpenInventoryShortcut,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("${strings.inventoryTab} (${state.inventory.size})", color = palette.accent)
                        }
                    }

                    if (state.featureFlags.dailyRewardsEnabled) {
                        OutlinedButton(
                            onClick = onClaimDailyLogin,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(
                                imageVector = Icons.Filled.MonetizationOn,
                                contentDescription = null,
                                tint = palette.coinGold,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "${strings.claimDailyLogin} (+${state.featureFlags.dailyRewardCoins})",
                                color = palette.textPrimary
                            )
                        }
                    }
                }
            }
        }

        // Reading Statistics (Real Supabase progress counts)
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = palette.surface,
                shape = RoundedCornerShape(20.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = strings.readingStatsTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.textPrimary
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        StatTile(
                            value = state.userProfile.chaptersRead.toString(),
                            label = strings.chaptersReadLabel,
                            modifier = Modifier.weight(1f)
                        )
                        StatTile(
                            value = state.userProfile.pagesRead.toString(),
                            label = strings.pagesReadLabel,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Appearance & Color Themes
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = palette.surface,
                shape = RoundedCornerShape(20.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        text = strings.appearanceSettingsTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.textPrimary
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            AppearanceMode.AUTO to strings.appearanceAuto,
                            AppearanceMode.LIGHT to strings.appearanceLight,
                            AppearanceMode.DARK to strings.appearanceDark
                        ).forEach { (mode, label) ->
                            val selected = state.preferences.appearanceMode == mode
                            FilterChip(
                                selected = selected,
                                onClick = { onSelectAppearance(mode) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("appearance_${mode.name.lowercase()}"),
                                label = { Text(label, style = MaterialTheme.typography.labelMedium) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = palette.accent,
                                    selectedLabelColor = palette.onAccent,
                                    containerColor = palette.surfaceElevated,
                                    labelColor = palette.textPrimary
                                )
                            )
                        }
                    }

                    Text(
                        text = strings.colorThemesTitle,
                        style = MaterialTheme.typography.titleSmall,
                        color = palette.textSecondary
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        AppColorTheme.entries.forEach { theme ->
                            val themePreviewPalette = paletteFor(theme, palette.isDark)
                            val isSelected = state.preferences.colorTheme == theme
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onSelectColorTheme(theme) }
                                    .padding(4.dp)
                                    .testTag("theme_${theme.name.lowercase()}")
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(themePreviewPalette.accent)
                                        .border(
                                            width = if (isSelected) 3.dp else 1.dp,
                                            color = if (isSelected) palette.textPrimary else palette.divider,
                                            shape = CircleShape
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (isSelected) {
                                        Icon(
                                            imageVector = Icons.Filled.Check,
                                            contentDescription = theme.name,
                                            tint = Color.White,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = theme.name.lowercase().replaceFirstChar { it.uppercase() },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isSelected) palette.accent else palette.textSecondary
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = strings.reducedMotionLabel,
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textPrimary
                        )
                        Switch(
                            checked = state.preferences.reducedMotion,
                            onCheckedChange = onToggleReducedMotion
                        )
                    }
                }
            }
        }

        // Language & RTL Switcher
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = palette.surface,
                shape = RoundedCornerShape(20.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = strings.languageTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.textPrimary
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AppLanguage.entries.forEach { appLang ->
                            val selected = lang == appLang
                            FilterChip(
                                selected = selected,
                                onClick = { onSelectLanguage(appLang) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("lang_${appLang.code}"),
                                label = { Text(appLang.displayName, style = MaterialTheme.typography.labelMedium) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = palette.accent,
                                    selectedLabelColor = palette.onAccent,
                                    containerColor = palette.surfaceElevated,
                                    labelColor = palette.textPrimary
                                )
                            )
                        }
                    }
                }
            }
        }

        // Private WhatsApp Friend Invitations & Coin Gifting Only
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = palette.surface,
                shape = RoundedCornerShape(20.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = strings.friendInvitesTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.textPrimary
                    )
                    Text(
                        text = strings.friendInvitesSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )

                    GlowPrimaryButton(
                        text = strings.inviteViaWhatsapp,
                        icon = Icons.Filled.Share,
                        onClick = {
                            if (state.userProfile.isGuest) {
                                onRequireAccount()
                            } else {
                                val inviteCode = state.userProfile.userId.ifBlank { "INVITE" }
                                val message = when (lang) {
                                    AppLanguage.ARABIC ->
                                        "أهلاً! أدعوك للانضمام إليّ في تطبيق ${strings.appName} عبر رابط الدعوة الشخصي: https://imgntionadvnturs.app/invite/$inviteCode"
                                    AppLanguage.ENGLISH ->
                                        "Hey! Join me on ${strings.appName} using my personal friend invitation link: https://imgntionadvnturs.app/invite/$inviteCode"
                                    AppLanguage.FRENCH ->
                                        "Salut ! Rejoins-moi sur ${strings.appName} via mon lien d'invitation personnel : https://imgntionadvnturs.app/invite/$inviteCode"
                                }
                                val waIntent = Intent(
                                    Intent.ACTION_VIEW,
                                    Uri.parse("https://wa.me/?text=${Uri.encode(message)}")
                                )
                                runCatching { context.startActivity(waIntent) }.onFailure {
                                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_TEXT, message)
                                    }
                                    context.startActivity(Intent.createChooser(shareIntent, strings.inviteViaWhatsapp))
                                }
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("whatsapp_invite_button")
                    )

                    PreviewBannerStrip(text = strings.giftCoinsRuleNote)

                    state.friends.forEach { friend ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(palette.surfaceElevated)
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = friend.displayName,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = palette.textPrimary
                                )
                                Text(
                                    text = friend.invitedViaWhatsappAt,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.textSecondary
                                )
                            }
                            Button(
                                onClick = { onGiftCoinsToFriend(friend, 25) },
                                colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Send,
                                    contentDescription = strings.giftCoinsAction,
                                    tint = palette.onAccent,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text("25", color = palette.onAccent, style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }
        }

        // Supabase Connection Diagnostic Card
        item {
            val diag = state.connectionDiagnostic
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = palette.surface,
                shape = RoundedCornerShape(20.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = if (diag?.success == true) Icons.Filled.CloudDone else Icons.Filled.CloudOff,
                            contentDescription = null,
                            tint = if (diag?.success == true) palette.freeBadge else palette.accent,
                            modifier = Modifier.size(26.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.connectionDiagnosticTitle,
                                style = MaterialTheme.typography.titleSmall,
                                color = palette.textPrimary
                            )
                            Text(
                                text = diag?.summary ?: if (state.isSupabaseConfigured) "Ready" else strings.supabaseNotConfiguredTitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (diag?.success == true) palette.freeBadge else palette.textSecondary
                            )
                        }
                    }
                    if (!diag?.detail.isNullOrBlank()) {
                        Text(
                            text = diag?.detail ?: "",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary
                        )
                    }
                    OutlinedButton(
                        onClick = onTestConnection,
                        enabled = !state.isTestingConnection,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("test_supabase_connection_button")
                    ) {
                        Text(
                            text = if (state.isTestingConnection) strings.testingConnectionLabel else strings.testConnectionLabel,
                            color = palette.accent
                        )
                    }
                }
            }
        }

        // Separate Admin Dashboard Foundation Note
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = palette.surface,
                shape = RoundedCornerShape(20.dp)
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.AdminPanelSettings,
                        contentDescription = null,
                        tint = palette.accent,
                        modifier = Modifier.size(30.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.adminFoundationTitle,
                            style = MaterialTheme.typography.titleSmall,
                            color = palette.textPrimary
                        )
                        Text(
                            text = strings.adminFoundationSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StatTile(
    value: String,
    label: String,
    modifier: Modifier = Modifier
) {
    val palette = LocalQalamPalette.current
    Column(
        modifier = modifier
            .padding(horizontal = 4.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(palette.surfaceElevated)
            .padding(vertical = 12.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            color = palette.accent,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = palette.textSecondary
        )
    }
}
