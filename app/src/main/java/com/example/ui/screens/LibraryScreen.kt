package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.DataLoadState
import com.example.localization.AppStrings
import com.example.localization.LocalAppLanguage
import com.example.ui.components.GlowPrimaryButton
import com.example.ui.components.NovelCoverImage
import com.example.ui.components.SupabaseErrorState
import com.example.ui.state.QalamUiState
import com.example.ui.theme.LocalQalamPalette

@Composable
fun LibraryScreen(
    state: QalamUiState,
    strings: AppStrings,
    onOpenNovel: (String) -> Unit,
    onResumeChapter: (String, String) -> Unit,
    onOpenLocalPdf: (Uri, String) -> Unit,
    onRetryLoad: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalQalamPalette.current
    val lang = LocalAppLanguage.current

    val pdfPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            onOpenLocalPdf(uri, uri.lastPathSegment ?: "Document.pdf")
        }
    }

    val libraryNovels = remember(state.novels, state.preferences.libraryNovelIds, state.readingProgress) {
        val progressIds = state.readingProgress.map { it.novelId }.toSet()
        state.novels.filter { it.id in state.preferences.libraryNovelIds || it.id in progressIds }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(palette.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                text = strings.myLibraryTitle,
                style = MaterialTheme.typography.headlineSmall,
                color = palette.textPrimary
            )
        }

        item {
            OutlinedButton(
                onClick = { pdfPickerLauncher.launch(arrayOf("application/pdf")) },
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("open_local_pdf_button"),
                shape = RoundedCornerShape(16.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.PictureAsPdf,
                    contentDescription = strings.openLocalPdf,
                    tint = palette.accent
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = strings.openLocalPdf,
                    style = MaterialTheme.typography.labelLarge,
                    color = palette.textPrimary
                )
            }
        }

        when (val loadState = state.novelsState) {
            DataLoadState.Loading -> {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 36.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = palette.accent)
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
                        onRetry = onRetryLoad
                    )
                }
            }

            DataLoadState.Empty, is DataLoadState.Success -> {
                if (libraryNovels.isEmpty()) {
                    item {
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
                                    imageVector = Icons.Outlined.AutoStories,
                                    contentDescription = null,
                                    tint = palette.accent,
                                    modifier = Modifier.size(44.dp)
                                )
                                Text(
                                    text = strings.emptyLibraryTitle,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = palette.textPrimary
                                )
                                Text(
                                    text = strings.emptyLibrarySubtitle,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = palette.textSecondary
                                )
                            }
                        }
                    }
                } else {
                    items(libraryNovels, key = { it.id }) { novel ->
                        val remote = state.readingProgress.firstOrNull { it.novelId == novel.id }
                        val targetCh = novel.chapters.find { it.id == remote?.chapterId } ?: novel.chapters.firstOrNull()
                        val progress = remote?.readingProgress ?: 0f

                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .clickable { onOpenNovel(novel.id) },
                            shape = RoundedCornerShape(18.dp),
                            color = palette.surface,
                            tonalElevation = 2.dp
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                NovelCoverImage(
                                    coverUrl = novel.coverUrl,
                                    contentDescription = novel.title.get(lang),
                                    modifier = Modifier
                                        .width(76.dp)
                                        .height(106.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                )
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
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
                                                .fillMaxWidth(progress.coerceIn(0f, 1f))
                                                .clip(CircleShape)
                                                .background(palette.accent)
                                        )
                                    }
                                    if (targetCh != null) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "${targetCh.title.get(lang)} • ${(progress * 100).toInt()}%",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = palette.textSecondary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Spacer(Modifier.width(8.dp))
                                            GlowPrimaryButton(
                                                text = strings.resumeReading,
                                                onClick = { onResumeChapter(novel.id, targetCh.id) }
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
}
