package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.localization.AppStrings
import com.example.localization.LocalAppLanguage
import com.example.ui.components.NovelCoverImage
import com.example.ui.state.QalamUiState
import com.example.ui.theme.LocalQalamPalette

@Composable
fun SavedScreen(
    state: QalamUiState,
    strings: AppStrings,
    onOpenNovel: (String) -> Unit,
    onOpenChapter: (String, String) -> Unit,
    onToggleSaveNovel: (String) -> Unit,
    onRemoveBookmark: (String, String, Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalQalamPalette.current
    val lang = LocalAppLanguage.current
    var selectedSubTab by remember { mutableIntStateOf(0) }

    val savedNovels = remember(state.novels, state.preferences.savedNovelIds) {
        state.novels.filter { it.id in state.preferences.savedNovelIds }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(palette.background)
    ) {
        Text(
            text = strings.savedTitle,
            style = MaterialTheme.typography.headlineSmall,
            color = palette.textPrimary,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)
        )

        TabRow(
            selectedTabIndex = selectedSubTab,
            containerColor = palette.surface,
            contentColor = palette.accent,
            indicator = { tabPositions ->
                TabRowDefaults.SecondaryIndicator(
                    modifier = Modifier.tabIndicatorOffset(tabPositions[selectedSubTab]),
                    color = palette.accent
                )
            }
        ) {
            Tab(
                selected = selectedSubTab == 0,
                onClick = { selectedSubTab = 0 },
                text = { Text(strings.savedNovelsTab) }
            )
            Tab(
                selected = selectedSubTab == 1,
                onClick = { selectedSubTab = 1 },
                text = { Text(strings.savedBookmarksTab) }
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (selectedSubTab == 0) {
                if (savedNovels.isEmpty()) {
                    item { EmptySavedCard(strings) }
                } else {
                    items(savedNovels, key = { it.id }) { novel ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .clickable { onOpenNovel(novel.id) },
                            shape = RoundedCornerShape(18.dp),
                            color = palette.surface
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                NovelCoverImage(
                                    coverUrl = novel.coverUrl,
                                    contentDescription = novel.title.get(lang),
                                    modifier = Modifier
                                        .width(62.dp)
                                        .height(86.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = novel.title.get(lang),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = palette.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = novel.author.get(lang),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.textSecondary
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = novel.genre.get(lang),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.accent
                                    )
                                }
                                IconButton(onClick = { onToggleSaveNovel(novel.id) }) {
                                    Icon(
                                        imageVector = Icons.Filled.Bookmark,
                                        contentDescription = strings.savedNovel,
                                        tint = palette.accent
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                if (state.bookmarks.isEmpty()) {
                    item { EmptySavedCard(strings) }
                } else {
                    items(state.bookmarks, key = { "${it.novelId}:${it.chapterId}" }) { bookmark ->
                        val novel = state.novels.find { it.id == bookmark.novelId }
                        val chapter = novel?.chapters?.find { it.id == bookmark.chapterId }
                        if (novel != null && chapter != null) {
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable { onOpenChapter(novel.id, chapter.id) },
                                shape = RoundedCornerShape(16.dp),
                                color = palette.surface
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = novel.title.get(lang),
                                            style = MaterialTheme.typography.titleSmall,
                                            color = palette.textPrimary
                                        )
                                        Text(
                                            text = "${chapter.title.get(lang)} • ${strings.pageOfFormat.format(bookmark.pageIndex, chapter.pageCount)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = palette.textSecondary
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            onRemoveBookmark(bookmark.novelId, bookmark.chapterId, bookmark.pageIndex)
                                        }
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.DeleteOutline,
                                            contentDescription = strings.cancel,
                                            tint = palette.textSecondary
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
private fun EmptySavedCard(strings: AppStrings) {
    val palette = LocalQalamPalette.current
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = palette.surface,
        shape = RoundedCornerShape(20.dp)
    ) {
        Column(
            modifier = Modifier.padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.Bookmarks,
                contentDescription = null,
                tint = palette.accent,
                modifier = Modifier.size(44.dp)
            )
            Text(
                text = strings.emptySavedTitle,
                style = MaterialTheme.typography.titleMedium,
                color = palette.textPrimary
            )
            Text(
                text = strings.emptySavedSubtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textSecondary
            )
        }
    }
}
