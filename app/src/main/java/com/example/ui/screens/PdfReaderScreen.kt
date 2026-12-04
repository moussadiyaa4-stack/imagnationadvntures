package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.FitScreen
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.Chapter
import com.example.data.model.Novel
import com.example.data.model.PdfFitMode
import com.example.data.model.ReadingBackground
import com.example.localization.AppStrings
import com.example.localization.LocalAppLanguage
import com.example.ui.components.StateMessageCard
import com.example.ui.theme.LocalQalamPalette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PdfReaderScreen(
    novel: Novel?,
    chapter: Chapter?,
    localPdfUri: Uri?,
    localPdfTitle: String?,
    remotePdfUrl: String?,
    isResolvingPdf: Boolean,
    pdfResolutionError: String?,
    initialPage: Int,
    readingBackground: ReadingBackground,
    nightReadingMode: Boolean,
    isBookmarked: Boolean,
    strings: AppStrings,
    onBack: () -> Unit,
    onPageChanged: (Int, Int) -> Unit,
    onToggleBookmark: (Int) -> Unit,
    onSelectBackground: (ReadingBackground) -> Unit,
    onToggleNightMode: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val palette = LocalQalamPalette.current
    val lang = LocalAppLanguage.current

    var showControls by remember { mutableStateOf(true) }
    var showAppearanceSheet by remember { mutableStateOf(false) }
    var fitMode by remember { mutableStateOf(PdfFitMode.FIT_WIDTH) }
    var zoomScale by remember { mutableFloatStateOf(1f) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }
    var currentPageIndex by remember { mutableIntStateOf((initialPage - 1).coerceAtLeast(0)) }
    var totalPages by remember { mutableIntStateOf(1) }
    var renderedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    var loadError by remember { mutableStateOf<String?>(null) }

    var pfdHolder by remember { mutableStateOf<ParcelFileDescriptor?>(null) }
    var rendererHolder by remember { mutableStateOf<PdfRenderer?>(null) }

    LaunchedEffect(localPdfUri, remotePdfUrl, isResolvingPdf, pdfResolutionError) {
        if (isResolvingPdf) {
            isLoading = true
            loadError = null
            return@LaunchedEffect
        }
        if (pdfResolutionError != null) {
            isLoading = false
            loadError = pdfResolutionError
            return@LaunchedEffect
        }

        isLoading = true
        loadError = null
        rendererHolder?.close()
        pfdHolder?.close()
        rendererHolder = null
        pfdHolder = null

        val pfd: ParcelFileDescriptor? = withContext(Dispatchers.IO) {
            runCatching {
                when {
                    localPdfUri != null -> context.contentResolver.openFileDescriptor(localPdfUri, "r")
                    !remotePdfUrl.isNullOrBlank() -> {
                        val cacheDir = File(context.cacheDir, "supabase_pdfs").apply { mkdirs() }
                        val cacheFile = File(cacheDir, "${chapter?.id ?: "remote"}.pdf")
                        val connection = URL(remotePdfUrl).openConnection() as HttpURLConnection
                        connection.connectTimeout = 15000
                        connection.readTimeout = 20000
                        connection.inputStream.use { input ->
                            FileOutputStream(cacheFile).use { output ->
                                input.copyTo(output)
                            }
                        }
                        ParcelFileDescriptor.open(cacheFile, ParcelFileDescriptor.MODE_READ_ONLY)
                    }
                    else -> null
                }
            }.onFailure { err ->
                loadError = err.message ?: strings.openLocalPdfHint
            }.getOrNull()
        }

        if (pfd != null) {
            val renderer = PdfRenderer(pfd)
            pfdHolder = pfd
            rendererHolder = renderer
            totalPages = renderer.pageCount.coerceAtLeast(1)
            currentPageIndex = currentPageIndex.coerceIn(0, totalPages - 1)
        } else if (loadError == null) {
            loadError = strings.openLocalPdfHint
        }
        isLoading = false
    }

    DisposableEffect(Unit) {
        onDispose {
            rendererHolder?.close()
            pfdHolder?.close()
        }
    }

    LaunchedEffect(rendererHolder, currentPageIndex) {
        val renderer = rendererHolder ?: return@LaunchedEffect
        val safeIdx = currentPageIndex.coerceIn(0, renderer.pageCount - 1)
        val bmp = withContext(Dispatchers.IO) {
            renderer.openPage(safeIdx).use { page ->
                val scale = 2.2f
                val w = (page.width * scale).roundToInt().coerceAtLeast(1)
                val h = (page.height * scale).roundToInt().coerceAtLeast(1)
                val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                bitmap.eraseColor(android.graphics.Color.WHITE)
                page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                bitmap
            }
        }
        renderedBitmap = bmp
        onPageChanged(safeIdx + 1, totalPages)
    }

    val containerBgColor = when {
        nightReadingMode -> Color(0xFF0E1013)
        readingBackground == ReadingBackground.THEME_DEFAULT -> palette.background
        readingBackground == ReadingBackground.WARM_PARCHMENT -> Color(0xFFF6EEDF)
        readingBackground == ReadingBackground.PURE_WHITE -> Color(0xFFFFFFFF)
        readingBackground == ReadingBackground.SEPIA_DARK -> Color(0xFF2B231B)
        readingBackground == ReadingBackground.OBSIDIAN_NIGHT -> Color(0xFF121418)
        else -> palette.background
    }

    val pageColorFilter = remember(nightReadingMode, readingBackground) {
        when {
            nightReadingMode || readingBackground == ReadingBackground.OBSIDIAN_NIGHT -> {
                ColorFilter.colorMatrix(
                    ColorMatrix(
                        floatArrayOf(
                            -0.92f, 0f, 0f, 0f, 238f,
                            0f, -0.92f, 0f, 0f, 238f,
                            0f, 0f, -0.92f, 0f, 238f,
                            0f, 0f, 0f, 1f, 0f
                        )
                    )
                )
            }
            readingBackground == ReadingBackground.WARM_PARCHMENT -> {
                ColorFilter.colorMatrix(
                    ColorMatrix(
                        floatArrayOf(
                            0.98f, 0f, 0f, 0f, 0f,
                            0f, 0.94f, 0f, 0f, 0f,
                            0f, 0f, 0.85f, 0f, 0f,
                            0f, 0f, 0f, 1f, 0f
                        )
                    )
                )
            }
            readingBackground == ReadingBackground.SEPIA_DARK -> {
                ColorFilter.colorMatrix(
                    ColorMatrix(
                        floatArrayOf(
                            -0.85f, 0f, 0f, 0f, 235f,
                            0f, -0.87f, 0f, 0f, 224f,
                            0f, 0f, -0.90f, 0f, 200f,
                            0f, 0f, 0f, 1f, 0f
                        )
                    )
                )
            }
            else -> null
        }
    }

    val transformState = rememberTransformableState { zoomChange, offsetChange, _ ->
        val nextScale = (zoomScale * zoomChange).coerceIn(1f, 3.0f)
        zoomScale = nextScale
        panOffset = if (nextScale > 1.02f) panOffset + offsetChange else Offset.Zero
    }

    val headerTitle = localPdfTitle ?: chapter?.title?.get(lang) ?: strings.pdfReaderTitle

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(containerBgColor)
            .pointerInput(Unit) {
                detectTapGestures(onTap = { showControls = !showControls })
            }
            .testTag("pdf_reader_surface")
    ) {
        when {
            isLoading -> {
                CircularProgressIndicator(
                    color = palette.accent,
                    modifier = Modifier.align(Alignment.Center)
                )
            }

            loadError != null || renderedBitmap == null -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    StateMessageCard(
                        icon = Icons.Filled.PictureAsPdf,
                        title = strings.pdfUnavailableTitle,
                        subtitle = loadError ?: strings.openLocalPdfHint
                    )
                }
            }

            else -> {
                val bmp = renderedBitmap!!
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxSize()
                        .transformable(state = transformState)
                        .verticalScroll(rememberScrollState()),
                    contentAlignment = Alignment.Center
                ) {
                    val imageModifier = if (fitMode == PdfFitMode.FIT_WIDTH) {
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 72.dp)
                    } else {
                        Modifier
                            .height((maxHeight * 0.86f).coerceAtLeast(360.dp))
                            .padding(horizontal = 12.dp, vertical = 40.dp)
                    }

                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = headerTitle,
                        contentScale = if (fitMode == PdfFitMode.FIT_WIDTH) ContentScale.FillWidth else ContentScale.Fit,
                        colorFilter = pageColorFilter,
                        modifier = imageModifier
                            .graphicsLayer(
                                scaleX = zoomScale,
                                scaleY = zoomScale,
                                translationX = panOffset.x,
                                translationY = panOffset.y
                            )
                            .clip(RoundedCornerShape(8.dp))
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = showControls,
            enter = fadeIn() + slideInVertically { -it },
            exit = fadeOut() + slideOutVertically { -it },
            modifier = Modifier.align(Alignment.TopCenter)
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = palette.surface.copy(alpha = 0.94f),
                shadowElevation = 8.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("reader_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = strings.cancel,
                            tint = palette.textPrimary
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = headerTitle,
                            style = MaterialTheme.typography.titleSmall,
                            color = palette.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = strings.lastPageSavedHint,
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textSecondary,
                            maxLines = 1
                        )
                    }
                    if (novel != null && chapter != null) {
                        IconButton(onClick = { onToggleBookmark(currentPageIndex + 1) }) {
                            Icon(
                                imageVector = if (isBookmarked) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                                contentDescription = strings.saveNovel,
                                tint = if (isBookmarked) palette.accent else palette.textPrimary
                            )
                        }
                    }
                    IconButton(
                        onClick = { onToggleNightMode(!nightReadingMode) },
                        modifier = Modifier.testTag("reader_night_mode_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DarkMode,
                            contentDescription = strings.nightMode,
                            tint = if (nightReadingMode) palette.accent else palette.textPrimary
                        )
                    }
                    IconButton(
                        onClick = { showAppearanceSheet = true },
                        modifier = Modifier.testTag("reader_appearance_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Palette,
                            contentDescription = strings.readerBackground,
                            tint = palette.textPrimary
                        )
                    }
                }
            }
        }

        if (renderedBitmap != null) {
            AnimatedVisibility(
                visible = showControls,
                enter = fadeIn() + slideInVertically { it },
                exit = fadeOut() + slideOutVertically { it },
                modifier = Modifier.align(Alignment.BottomCenter)
            ) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = palette.surface.copy(alpha = 0.95f),
                    shadowElevation = 10.dp
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            IconButton(
                                onClick = { if (currentPageIndex > 0) currentPageIndex-- },
                                enabled = currentPageIndex > 0
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                    contentDescription = "Previous",
                                    tint = if (currentPageIndex > 0) palette.textPrimary else palette.textSecondary.copy(alpha = 0.4f)
                                )
                            }

                            Text(
                                text = strings.pageOfFormat.format(currentPageIndex + 1, totalPages),
                                style = MaterialTheme.typography.titleSmall,
                                color = palette.textPrimary
                            )

                            IconButton(
                                onClick = { if (currentPageIndex < totalPages - 1) currentPageIndex++ },
                                enabled = currentPageIndex < totalPages - 1
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                    contentDescription = "Next",
                                    tint = if (currentPageIndex < totalPages - 1) palette.textPrimary else palette.textSecondary.copy(alpha = 0.4f)
                                )
                            }
                        }

                        if (totalPages > 1) {
                            Slider(
                                value = currentPageIndex.toFloat(),
                                onValueChange = { currentPageIndex = it.roundToInt().coerceIn(0, totalPages - 1) },
                                valueRange = 0f..(totalPages - 1).toFloat(),
                                steps = (totalPages - 2).coerceAtLeast(0),
                                colors = SliderDefaults.colors(
                                    thumbColor = palette.accent,
                                    activeTrackColor = palette.accent,
                                    inactiveTrackColor = palette.surfaceElevated
                                )
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                IconButton(
                                    onClick = {
                                        zoomScale = (zoomScale - 0.25f).coerceAtLeast(1f)
                                        if (zoomScale <= 1.02f) panOffset = Offset.Zero
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.ZoomOut,
                                        contentDescription = "Zoom Out",
                                        tint = palette.textPrimary
                                    )
                                }
                                Text(
                                    text = "${(zoomScale * 100).roundToInt()}%",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = palette.textSecondary,
                                    modifier = Modifier.align(Alignment.CenterVertically)
                                )
                                IconButton(
                                    onClick = { zoomScale = (zoomScale + 0.25f).coerceAtMost(3f) }
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.ZoomIn,
                                        contentDescription = "Zoom In",
                                        tint = palette.textPrimary
                                    )
                                }
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilterChip(
                                    selected = fitMode == PdfFitMode.FIT_WIDTH,
                                    onClick = {
                                        fitMode = PdfFitMode.FIT_WIDTH
                                        zoomScale = 1f
                                        panOffset = Offset.Zero
                                    },
                                    label = { Text(strings.fitWidth, style = MaterialTheme.typography.labelSmall) },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Filled.FitScreen,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                )
                                FilterChip(
                                    selected = fitMode == PdfFitMode.FIT_PAGE,
                                    onClick = {
                                        fitMode = PdfFitMode.FIT_PAGE
                                        zoomScale = 1f
                                        panOffset = Offset.Zero
                                    },
                                    label = { Text(strings.fitPage, style = MaterialTheme.typography.labelSmall) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAppearanceSheet) {
        ModalBottomSheet(
            onDismissRequest = { showAppearanceSheet = false },
            containerColor = palette.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp)
                    .navigationBarsPadding(),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = strings.readerBackground,
                    style = MaterialTheme.typography.titleLarge,
                    color = palette.textPrimary
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = strings.nightMode,
                        style = MaterialTheme.typography.titleSmall,
                        color = palette.textPrimary
                    )
                    Switch(
                        checked = nightReadingMode,
                        onCheckedChange = onToggleNightMode
                    )
                }

                val options = listOf(
                    ReadingBackground.THEME_DEFAULT to Pair(strings.bgFollowTheme, palette.background),
                    ReadingBackground.WARM_PARCHMENT to Pair(strings.bgWarmParchment, Color(0xFFF6EEDF)),
                    ReadingBackground.PURE_WHITE to Pair(strings.bgPureWhite, Color(0xFFFFFFFF)),
                    ReadingBackground.SEPIA_DARK to Pair(strings.bgSepiaDark, Color(0xFF2B231B)),
                    ReadingBackground.OBSIDIAN_NIGHT to Pair(strings.bgObsidianNight, Color(0xFF121418))
                )

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    options.forEach { (bg, pair) ->
                        val (label, swatch) = pair
                        val selected = readingBackground == bg
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (selected) palette.accentSoft else palette.surfaceElevated)
                                .clickable { onSelectBackground(bg) }
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(24.dp)
                                        .clip(CircleShape)
                                        .background(swatch)
                                        .border(1.dp, palette.divider, CircleShape)
                                )
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = palette.textPrimary
                                )
                            }
                            if (selected) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(palette.accent)
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
            }
        }
    }
}
