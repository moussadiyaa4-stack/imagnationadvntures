package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.LibraryAddCheck
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.LibraryAdd
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Chapter
import com.example.data.model.ChapterAccess
import com.example.data.model.Novel
import com.example.data.model.NovelStatus
import com.example.localization.AppStrings
import com.example.localization.LocalAppLanguage
import com.example.ui.components.GlowPrimaryButton
import com.example.ui.components.NovelCoverImage
import com.example.ui.state.QalamUiState
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.LocalQalamPalette

@Composable
fun NovelDetailsScreen(
    novel: Novel,
    state: QalamUiState,
    strings: AppStrings,
    onBack: () -> Unit,
    onToggleSave: () -> Unit,
    onToggleLibrary: () -> Unit,
    onOpenChapter: (Chapter) -> Unit,
    onUnlockPaidChapter: (Chapter) -> Unit,
    onRequireAccount: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val palette = LocalQalamPalette.current
    val lang = LocalAppLanguage.current
    val isSaved = novel.id in state.preferences.savedNovelIds
    val inLibrary = novel.id in state.preferences.libraryNovelIds
    var pendingUnlockChapter by remember { mutableStateOf<Chapter?>(null) }

    val unlockedCount = novel.chapters.count { ch ->
        ch.access == ChapterAccess.FREE || "${novel.id}:${ch.id}" in state.unlockedChapterKeys
    }
    val progress = if (novel.chapters.isEmpty()) 0f
    else (unlockedCount.toFloat() / novel.chapters.size.coerceAtLeast(1)).coerceIn(0f, 1f)

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(palette.background),
        contentPadding = PaddingValues(bottom = 32.dp)
    ) {
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(340.dp)
            ) {
                NovelCoverImage(
                    coverUrl = novel.coverUrl,
                    contentDescription = novel.title.get(lang),
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color.Black.copy(alpha = 0.45f),
                                    Color.Black.copy(alpha = 0.25f),
                                    palette.background
                                )
                            )
                        )
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = Color.Black.copy(alpha = 0.55f),
                        shape = CircleShape
                    ) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("details_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = strings.cancel,
                                tint = Color.White
                            )
                        }
                    }
                    Surface(
                        color = Color.Black.copy(alpha = 0.55f),
                        shape = CircleShape
                    ) {
                        IconButton(
                            onClick = onToggleSave,
                            modifier = Modifier.testTag("details_save_button")
                        ) {
                            Icon(
                                imageVector = if (isSaved) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                                contentDescription = strings.saveNovel,
                                tint = if (isSaved) palette.accent else Color.White
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(color = palette.accent, shape = RoundedCornerShape(50)) {
                            Text(
                                text = novel.genre.get(lang),
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        Surface(color = palette.surfaceElevated, shape = RoundedCornerShape(50)) {
                            Text(
                                text = if (novel.status == NovelStatus.COMPLETED) strings.statusCompleted else strings.statusOngoing,
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textPrimary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Star,
                                contentDescription = strings.ratingLabel,
                                tint = palette.coinGold,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = novel.rating.toString(),
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.textPrimary
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = novel.title.get(lang),
                        fontFamily = AmiriFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 28.sp,
                        color = palette.textPrimary
                    )
                    Text(
                        text = novel.author.get(lang),
                        style = MaterialTheme.typography.titleSmall,
                        color = palette.textSecondary
                    )
                }
            }
        }

        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val firstReadable = novel.chapters.firstOrNull {
                        it.access == ChapterAccess.FREE || "${novel.id}:${it.id}" in state.unlockedChapterKeys
                    }
                    GlowPrimaryButton(
                        text = strings.readNow,
                        icon = Icons.Filled.PlayArrow,
                        enabled = firstReadable != null,
                        onClick = { firstReadable?.let(onOpenChapter) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("details_read_now_button")
                    )
                    OutlinedButton(
                        onClick = onToggleLibrary,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Icon(
                            imageVector = if (inLibrary) Icons.Filled.LibraryAddCheck else Icons.Outlined.LibraryAdd,
                            contentDescription = strings.addToLibrary,
                            tint = if (inLibrary) palette.accent else palette.textPrimary
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (inLibrary) strings.inLibrary else strings.addToLibrary,
                            color = palette.textPrimary,
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(CircleShape)
                        .background(palette.surfaceElevated)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(progress)
                            .clip(CircleShape)
                            .background(palette.accent)
                    )
                }

                Surface(
                    color = palette.surface,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = strings.synopsisTitle,
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.textPrimary
                        )
                        Text(
                            text = novel.description.get(lang),
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textSecondary
                        )
                    }
                }

                Text(
                    text = "${strings.chaptersTitle} (${novel.chapters.size})",
                    style = MaterialTheme.typography.titleLarge,
                    color = palette.textPrimary
                )
            }
        }

        if (novel.chapters.isEmpty()) {
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    color = palette.surface,
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text(
                        text = strings.noChaptersYet,
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textSecondary,
                        modifier = Modifier.padding(18.dp)
                    )
                }
            }
        } else {
            items(novel.chapters, key = { it.id }) { chapter ->
                val isUnlockedPaid = "${novel.id}:${chapter.id}" in state.unlockedChapterKeys
                val effectiveAccess = if (chapter.access == ChapterAccess.PAID && isUnlockedPaid) {
                    ChapterAccess.FREE
                } else chapter.access

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 5.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable {
                            when (effectiveAccess) {
                                ChapterAccess.FREE -> onOpenChapter(chapter)
                                ChapterAccess.PAID -> {
                                    if (state.userProfile.isGuest) {
                                        onRequireAccount()
                                    } else {
                                        pendingUnlockChapter = chapter
                                    }
                                }
                                ChapterAccess.LOCKED -> Unit
                            }
                        }
                        .testTag("chapter_row_${chapter.id}"),
                    shape = RoundedCornerShape(16.dp),
                    color = palette.surface,
                    tonalElevation = 2.dp
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${chapter.number}. ${chapter.title.get(lang)}",
                                style = MaterialTheme.typography.titleSmall,
                                color = if (effectiveAccess == ChapterAccess.LOCKED) palette.textSecondary else palette.textPrimary
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = "${chapter.pageCount} ${strings.pagesUnit}",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        when (effectiveAccess) {
                            ChapterAccess.FREE -> {
                                Surface(
                                    color = palette.freeBadge.copy(alpha = 0.16f),
                                    shape = RoundedCornerShape(50)
                                ) {
                                    Text(
                                        text = strings.chapterFree,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = palette.freeBadge,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                }
                            }

                            ChapterAccess.PAID -> {
                                Surface(
                                    color = palette.diamondBlue.copy(alpha = 0.16f),
                                    shape = RoundedCornerShape(50)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Diamond,
                                            contentDescription = strings.chapterPaid,
                                            tint = palette.diamondBlue,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Text(
                                            text = "${chapter.diamondPrice}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = palette.diamondBlue,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }

                            ChapterAccess.LOCKED -> {
                                Surface(
                                    color = palette.lockedSlate.copy(alpha = 0.18f),
                                    shape = RoundedCornerShape(50)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Lock,
                                            contentDescription = strings.chapterLocked,
                                            tint = palette.lockedSlate,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = strings.chapterLocked,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = palette.lockedSlate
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

    pendingUnlockChapter?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingUnlockChapter = null },
            containerColor = palette.surface,
            title = {
                Text(
                    text = strings.unlockConfirmTitle,
                    color = palette.textPrimary
                )
            },
            text = {
                Text(
                    text = strings.unlockConfirmBody.format(target.diamondPrice),
                    color = palette.textSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUnlockPaidChapter(target)
                        pendingUnlockChapter = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent)
                ) {
                    Text(strings.unlockWithDiamonds, color = palette.onAccent)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingUnlockChapter = null }) {
                    Text(strings.cancel, color = palette.textSecondary)
                }
            }
        )
    }
}
