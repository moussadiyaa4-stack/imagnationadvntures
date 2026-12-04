package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.DataLoadState
import com.example.data.model.Novel
import com.example.localization.AppStrings
import com.example.localization.LocalAppLanguage
import com.example.ui.components.ContinueReadingCard
import com.example.ui.components.CurrencyBadgePill
import com.example.ui.components.EmptyNovelsState
import com.example.ui.components.FeaturedNovelCard
import com.example.ui.components.NovelCoverImage
import com.example.ui.components.NovelVerticalCard
import com.example.ui.components.SectionHeaderRow
import com.example.ui.components.SupabaseErrorState
import com.example.ui.state.QalamUiState
import com.example.ui.theme.LocalQalamPalette

@Composable
fun HomeScreen(
    state: QalamUiState,
    strings: AppStrings,
    onSearchChange: (String) -> Unit,
    onSelectGenre: (String) -> Unit,
    onOpenNovel: (String) -> Unit,
    onOpenChapterReader: (String, String) -> Unit,
    onOpenShop: () -> Unit,
    onRetryLoad: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalQalamPalette.current
    val lang = LocalAppLanguage.current

    val filteredNovels = remember(state.novels, state.searchQuery, state.selectedGenreKey, lang) {
        state.novels.filter { novel ->
            val matchesGenre = state.selectedGenreKey == "all" || novel.genreKey == state.selectedGenreKey
            val q = state.searchQuery.trim()
            val matchesQuery = q.isEmpty() ||
                novel.title.get(lang).contains(q, ignoreCase = true) ||
                novel.author.get(lang).contains(q, ignoreCase = true) ||
                novel.genre.get(lang).contains(q, ignoreCase = true)
            matchesGenre && matchesQuery
        }
    }

    val featured = remember(state.novels) { state.novels.filter { it.isFeatured } }
    val recent = remember(state.novels) { state.novels.filter { it.isRecent } }
    val recommended = remember(state.novels) { state.novels.filter { it.isRecommended } }
    val continueList = remember(state.novels, state.readingProgress, state.preferences.lastReadPages) {
        state.novels.filter { novel ->
            state.readingProgress.any { it.novelId == novel.id } ||
                state.preferences.lastReadPages.keys.any { it.startsWith("${novel.id}:") }
        }
    }

    val genres = remember(state.novels, lang) {
        listOf("all" to strings.allGenres) + state.novels.distinctBy { it.genreKey }.map {
            it.genreKey to it.genre.get(lang)
        }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val columns = if (maxWidth > 700.dp) 3 else 2

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(palette.background),
            contentPadding = PaddingValues(top = 12.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // Welcome & Wallet Bar
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.AutoStories,
                                    contentDescription = null,
                                    tint = palette.accent,
                                    modifier = Modifier.size(22.dp)
                                )
                                Text(
                                    text = strings.appName,
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = palette.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (state.userProfile.isGuest) {
                                    Surface(
                                        color = palette.surfaceElevated,
                                        shape = RoundedCornerShape(50)
                                    ) {
                                        Text(
                                            text = strings.guestModeBadge,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = palette.textSecondary,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                            }
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = if (state.userProfile.isGuest) {
                                    strings.welcomeGuest
                                } else {
                                    "${strings.welcomeMemberPrefix} ${state.userProfile.displayName}"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        CurrencyBadgePill(
                            coins = state.userProfile.coinsBalance,
                            diamonds = state.userProfile.diamondsBalance,
                            onClick = onOpenShop
                        )
                    }

                    OutlinedTextField(
                        value = state.searchQuery,
                        onValueChange = onSearchChange,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("home_search_input"),
                        placeholder = {
                            Text(
                                text = strings.searchPlaceholder,
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.textSecondary
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Filled.Search,
                                contentDescription = strings.searchPlaceholder,
                                tint = palette.textSecondary
                            )
                        },
                        trailingIcon = {
                            if (state.searchQuery.isNotEmpty()) {
                                IconButton(onClick = { onSearchChange("") }) {
                                    Icon(
                                        imageVector = Icons.Filled.Close,
                                        contentDescription = strings.cancel,
                                        tint = palette.textSecondary
                                    )
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = palette.surface,
                            unfocusedContainerColor = palette.surface,
                            focusedBorderColor = palette.accent,
                            unfocusedBorderColor = palette.divider,
                            focusedTextColor = palette.textPrimary,
                            unfocusedTextColor = palette.textPrimary
                        )
                    )
                }
            }

            when (val loadState = state.novelsState) {
                DataLoadState.Loading -> {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 48.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(
                                color = palette.accent,
                                modifier = Modifier.testTag("home_loading_indicator")
                            )
                        }
                    }
                }

                is DataLoadState.Error -> {
                    item {
                        SupabaseErrorState(
                            strings = strings,
                            isConfigMissing = loadState.isConfigMissing,
                            errorTitle = loadState.title,
                            errorMessage = loadState.message,
                            onRetry = onRetryLoad,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    }
                }

                DataLoadState.Empty -> {
                    item {
                        EmptyNovelsState(
                            strings = strings,
                            onRetry = onRetryLoad,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    }
                }

                is DataLoadState.Success -> {
                    if (state.searchQuery.isBlank() && featured.isNotEmpty()) {
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                SectionHeaderRow(title = strings.featuredNovels)
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = 16.dp),
                                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    items(featured, key = { it.id }) { novel ->
                                        FeaturedNovelCard(
                                            novel = novel,
                                            strings = strings,
                                            onClick = { onOpenNovel(novel.id) }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (state.searchQuery.isBlank() && continueList.isNotEmpty()) {
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                SectionHeaderRow(title = strings.continueReading)
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = 16.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    items(continueList, key = { it.id }) { novel ->
                                        val remote = state.readingProgress.firstOrNull { it.novelId == novel.id }
                                        val targetChapterId = remote?.chapterId ?: novel.chapters.firstOrNull()?.id
                                        val progress = remote?.readingProgress ?: 0.1f
                                        if (targetChapterId != null) {
                                            ContinueReadingCard(
                                                novel = novel,
                                                progress = progress,
                                                strings = strings,
                                                onClick = { onOpenChapterReader(novel.id, targetChapterId) }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (state.searchQuery.isBlank() && recent.isNotEmpty()) {
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                SectionHeaderRow(title = strings.recentlyAdded)
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = 16.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    items(recent, key = { it.id }) { novel ->
                                        CompactPosterCard(
                                            novel = novel,
                                            onClick = { onOpenNovel(novel.id) }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (state.searchQuery.isBlank() && recommended.isNotEmpty()) {
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                SectionHeaderRow(title = strings.recommendedForYou)
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = 16.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    items(recommended, key = { it.id }) { novel ->
                                        CompactPosterCard(
                                            novel = novel,
                                            onClick = { onOpenNovel(novel.id) }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            SectionHeaderRow(title = strings.novelCatalog)
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(genres, key = { it.first }) { (key, label) ->
                                    val selected = state.selectedGenreKey == key
                                    FilterChip(
                                        selected = selected,
                                        onClick = { onSelectGenre(key) },
                                        label = {
                                            Text(
                                                text = label,
                                                style = MaterialTheme.typography.labelMedium
                                            )
                                        },
                                        shape = CircleShape,
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = palette.accent,
                                            selectedLabelColor = palette.onAccent,
                                            containerColor = palette.surface,
                                            labelColor = palette.textSecondary
                                        ),
                                        border = FilterChipDefaults.filterChipBorder(
                                            enabled = true,
                                            selected = selected,
                                            borderColor = palette.divider,
                                            selectedBorderColor = palette.accent
                                        )
                                    )
                                }
                            }
                        }
                    }

                    if (filteredNovels.isEmpty()) {
                        item {
                            EmptyNovelsState(
                                strings = strings,
                                onRetry = onRetryLoad,
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                        }
                    } else {
                        val chunked = filteredNovels.chunked(columns)
                        items(chunked) { rowItems ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                rowItems.forEach { novel ->
                                    val remote = state.readingProgress.firstOrNull { it.novelId == novel.id }
                                    val progress = remote?.readingProgress ?: 0f

                                    Box(modifier = Modifier.weight(1f)) {
                                        NovelVerticalCard(
                                            novel = novel,
                                            progress = progress,
                                            strings = strings,
                                            onClick = { onOpenNovel(novel.id) }
                                        )
                                    }
                                }
                                repeat(columns - rowItems.size) {
                                    Spacer(modifier = Modifier.weight(1f))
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
private fun CompactPosterCard(
    novel: Novel,
    onClick: () -> Unit
) {
    val palette = LocalQalamPalette.current
    val lang = LocalAppLanguage.current

    Column(
        modifier = Modifier
            .width(128.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(bottom = 4.dp)
    ) {
        NovelCoverImage(
            coverUrl = novel.coverUrl,
            contentDescription = novel.title.get(lang),
            modifier = Modifier
                .fillMaxWidth()
                .height(172.dp)
                .clip(RoundedCornerShape(16.dp))
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = novel.title.get(lang),
            style = MaterialTheme.typography.titleSmall,
            color = palette.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            fontWeight = FontWeight.SemiBold
        )
        Text(
            text = novel.author.get(lang),
            style = MaterialTheme.typography.bodySmall,
            color = palette.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
