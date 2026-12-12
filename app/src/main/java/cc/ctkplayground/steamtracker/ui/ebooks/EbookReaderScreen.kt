package cc.ctkplayground.steamtracker.ui.ebooks

import android.app.Activity
import android.os.SystemClock
import android.provider.Settings
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.NavigateBefore
import androidx.compose.material.icons.automirrored.filled.NavigateNext
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import cc.ctkplayground.steamtracker.R
import cc.ctkplayground.steamtracker.ui.components.ErrorText
import coil.ImageLoader
import coil.compose.AsyncImage
import coil.request.ImageRequest
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

private const val MIN_SCALE = 1f
private const val MAX_SCALE = 5f
private const val DOUBLE_TAP_ZOOM = 2.5f
private const val SNAP_SCALE = 1.05f
private const val PAGE_SWIPE_THRESHOLD_PX = 120f
private const val HOLD_TO_ADJUST_MS = 400L
private const val MIN_BRIGHTNESS = 0.02f

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun EbookReaderScreen(
    state: EbookReaderUiState,
    onBack: () -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onGoToPage: (Int) -> Unit,
    imageUrl: (Int) -> String,
    imageLoader: ImageLoader,
    keepScreenOn: Boolean,
    onToggleKeepScreenOn: () -> Unit,
) {
    val ebook = state.ebook
    val title = ebook?.title?.ifBlank { ebook.originalFilename } ?: "Reader"
    var goToPageOpen by remember { mutableStateOf(false) }
    var barsVisible by remember { mutableStateOf(true) }
    val toggleBars: () -> Unit = { barsVisible = !barsVisible }
    val activity = LocalContext.current as? Activity
    val setInteracting: (Boolean) -> Unit = { active ->
        activity?.let { ReaderRefreshRate.apply(it, interacting = active) }
    }
    var brightnessLevel by remember {
        mutableFloatStateOf(activity?.let { ReaderBrightness.current(it) } ?: 0.5f)
    }
    var brightnessDragging by remember { mutableStateOf(false) }
    val onBrightnessDelta: (Float) -> Unit = { delta ->
        brightnessLevel = (brightnessLevel + delta).coerceIn(MIN_BRIGHTNESS, 1f)
        activity?.let { ReaderBrightness.set(it, brightnessLevel) }
    }
    val setBrightnessDragging: (Boolean) -> Unit = { brightnessDragging = it }
    val latestOnPrev by rememberUpdatedState(onPrev)
    val latestOnNext by rememberUpdatedState(onNext)
    // Volume up = next page, volume down = previous page.
    DisposableEffect(Unit) {
        ReaderVolumeKeys.register(
            onPrev = { latestOnPrev() },
            onNext = { latestOnNext() },
        )
        onDispose { ReaderVolumeKeys.unregister() }
    }
    DisposableEffect(activity) {
        activity?.let { ReaderRefreshRate.apply(it, interacting = false) }
        onDispose {
            activity?.let {
                ReaderRefreshRate.reset(it)
                ReaderBrightness.reset(it)
            }
        }
    }

    Scaffold { padding ->
        Box(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .background(Color.Black),
        ) {
            when {
                state.loading -> {
                    Column(
                        Modifier.align(Alignment.Center),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        CircularProgressIndicator(color = Color.White)
                        state.loadPercent?.let {
                            LinearProgressIndicator(
                                progress = { it / 100f },
                                modifier = Modifier
                                    .fillMaxWidth(0.5f)
                                    .padding(horizontal = 24.dp),
                            )
                            Text("Loading $it%", color = Color.White)
                        }
                    }
                }
                state.error != null && ebook == null -> {
                    ErrorText(state.error, Modifier.align(Alignment.Center))
                }
                ebook?.isAlbum == true -> {
                    AlbumPager(
                        state = state,
                        imageUrl = imageUrl,
                        imageLoader = imageLoader,
                        onPageChange = onGoToPage,
                        onPrev = onPrev,
                        onNext = onNext,
                        onTap = toggleBars,
                        onInteractingChange = setInteracting,
                        onBrightnessDelta = onBrightnessDelta,
                        onBrightnessDragging = setBrightnessDragging,
                    )
                }
                state.pageBitmap != null -> {
                    val bitmap = state.pageBitmap
                    ZoomableContent(
                        pageKey = state.currentPage,
                        onSwipePrev = onPrev,
                        onSwipeNext = onNext,
                        onTap = toggleBars,
                        onInteractingChange = setInteracting,
                        onBrightnessDelta = onBrightnessDelta,
                        onBrightnessDragging = setBrightnessDragging,
                    ) {
                        Image(
                            bitmap = bitmap.asImageBitmap(),
                            contentDescription = "Page ${state.currentPage}",
                            modifier = Modifier
                                .fillMaxWidth()
                                .wrapContentHeight(),
                            contentScale = ContentScale.FillWidth,
                        )
                    }
                    if (state.rendering) {
                        CircularProgressIndicator(
                            Modifier.align(Alignment.Center),
                            color = Color.White,
                        )
                    }
                }
            }
            if (brightnessDragging) {
                Text(
                    "Brightness ${(brightnessLevel * 100).roundToInt()}%",
                    color = Color.White,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 16.dp)
                        .background(Color.Black.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                )
            }

            // Bars float over the page so they never shrink the reading area.
            AnimatedVisibility(
                visible = barsVisible,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.align(Alignment.TopCenter),
            ) {
                TopAppBar(
                    // Scaffold's padding already clears the status bar.
                    windowInsets = WindowInsets(0, 0, 0, 0),
                    title = {
                        Column {
                            Text(title, maxLines = 1)
                            if (state.pageCount > 0) {
                                Text(
                                    "${state.currentPage} / ${state.pageCount}",
                                    style = MaterialTheme.typography.bodySmall,
                                )
                            }
                        }
                    },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                    },
                    actions = {
                        IconButton(onClick = onToggleKeepScreenOn) {
                            Icon(
                                Icons.Default.Lightbulb,
                                contentDescription = stringResource(R.string.nav_keep_screen_on),
                                tint = if (keepScreenOn) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                            )
                        }
                    },
                )
            }
            if (state.pageCount > 0) {
                AnimatedVisibility(
                    visible = barsVisible,
                    enter = fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier.align(Alignment.BottomCenter),
                ) {
                    ReaderBottomBar(
                        currentPage = state.currentPage,
                        pageCount = state.pageCount,
                        onPrev = onPrev,
                        onNext = onNext,
                        onOpenGoToPage = { goToPageOpen = true },
                    )
                }
            }
        }
    }

    if (goToPageOpen && state.pageCount > 0) {
        GoToPageDialog(
            currentPage = state.currentPage,
            pageCount = state.pageCount,
            onDismiss = { goToPageOpen = false },
            onConfirm = { page ->
                goToPageOpen = false
                onGoToPage(page)
            },
        )
    }
}

@Composable
private fun GoToPageDialog(
    currentPage: Int,
    pageCount: Int,
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit,
) {
    var text by remember(currentPage) { mutableStateOf(currentPage.toString()) }
    var error by remember { mutableStateOf<String?>(null) }
    val focusRequester = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current

    fun submit() {
        val page = text.trim().toIntOrNull()
        if (page == null || page < 1 || page > pageCount) {
            error = "Enter a page between 1 and $pageCount"
            return
        }
        keyboard?.hide()
        onConfirm(page)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Go to page") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Page 1 – $pageCount")
                OutlinedTextField(
                    value = text,
                    onValueChange = {
                        text = it.filter { ch -> ch.isDigit() }.take(6)
                        error = null
                    },
                    singleLine = true,
                    isError = error != null,
                    supportingText = error?.let { { Text(it) } },
                    label = { Text("Page number") },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number,
                        imeAction = ImeAction.Go,
                    ),
                    keyboardActions = KeyboardActions(onGo = { submit() }),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester),
                )
            }
        },
        confirmButton = {
            TextButton(onClick = ::submit) { Text("Go") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }
}

@Composable
private fun ReaderBottomBar(
    currentPage: Int,
    pageCount: Int,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onOpenGoToPage: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface)
            .padding(8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onPrev, enabled = currentPage > 1) {
            Icon(Icons.AutoMirrored.Filled.NavigateBefore, contentDescription = "Previous")
        }
        Text(
            "$currentPage / $pageCount",
            modifier = Modifier
                .clickable(onClick = onOpenGoToPage)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary,
        )
        IconButton(onClick = onNext, enabled = currentPage < pageCount) {
            Icon(Icons.AutoMirrored.Filled.NavigateNext, contentDescription = "Next")
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AlbumPager(
    state: EbookReaderUiState,
    imageUrl: (Int) -> String,
    imageLoader: ImageLoader,
    onPageChange: (Int) -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onTap: () -> Unit,
    onInteractingChange: (Boolean) -> Unit,
    onBrightnessDelta: (Float) -> Unit,
    onBrightnessDragging: (Boolean) -> Unit,
) {
    val images = state.albumImages
    if (images.isEmpty()) {
        Text("Empty album", color = Color.White, modifier = Modifier.padding(24.dp))
        return
    }
    val pagerState = rememberPagerState(
        initialPage = (state.currentPage - 1).coerceIn(0, images.lastIndex),
        pageCount = { images.size },
    )
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var currentZoom by remember { mutableFloatStateOf(1f) }
    var pageOverflows by remember { mutableStateOf(false) }

    fun goPrev() {
        scope.launch {
            if (pagerState.currentPage > 0) {
                pagerState.animateScrollToPage(pagerState.currentPage - 1)
            } else {
                onPrev()
            }
        }
    }

    fun goNext() {
        scope.launch {
            if (pagerState.currentPage < images.lastIndex) {
                pagerState.animateScrollToPage(pagerState.currentPage + 1)
            } else {
                onNext()
            }
        }
    }

    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.currentPage }.distinctUntilChanged().collect { index ->
            currentZoom = 1f
            pageOverflows = false
            onPageChange(index + 1)
        }
    }

    LaunchedEffect(state.currentPage) {
        val target = (state.currentPage - 1).coerceIn(0, images.lastIndex)
        if (pagerState.currentPage != target) {
            pagerState.scrollToPage(target)
        }
    }

    HorizontalPager(
        state = pagerState,
        modifier = Modifier.fillMaxSize(),
        userScrollEnabled = currentZoom <= SNAP_SCALE && !pageOverflows,
    ) { page ->
        val image = images[page]
        ZoomableContent(
            pageKey = page,
            onSwipePrev = ::goPrev,
            onSwipeNext = ::goNext,
            onTap = onTap,
            canSwipePages = true,
            onScaleChange = { scale ->
                if (page == pagerState.currentPage) currentZoom = scale
            },
            onOverflowChange = { overflows ->
                if (page == pagerState.currentPage) pageOverflows = overflows
            },
            onInteractingChange = onInteractingChange,
            onBrightnessDelta = onBrightnessDelta,
            onBrightnessDragging = onBrightnessDragging,
        ) {
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data(imageUrl(image.id))
                    .crossfade(true)
                    .build(),
                imageLoader = imageLoader,
                contentDescription = image.originalFilename,
                modifier = Modifier
                    .fillMaxWidth()
                    .wrapContentHeight(),
                contentScale = ContentScale.FillWidth,
            )
        }
    }
}

@Composable
private fun ZoomableContent(
    pageKey: Any,
    onSwipePrev: () -> Unit,
    onSwipeNext: () -> Unit,
    canSwipePages: Boolean = true,
    onScaleChange: (Float) -> Unit = {},
    onOverflowChange: (Boolean) -> Unit = {},
    onTap: () -> Unit = {},
    onInteractingChange: (Boolean) -> Unit = {},
    onBrightnessDelta: (Float) -> Unit = {},
    onBrightnessDragging: (Boolean) -> Unit = {},
    content: @Composable BoxScope.() -> Unit,
) {
    val currentOnTap by rememberUpdatedState(onTap)
    val currentOnInteractingChange by rememberUpdatedState(onInteractingChange)
    val currentOnBrightnessDelta by rememberUpdatedState(onBrightnessDelta)
    val currentOnBrightnessDragging by rememberUpdatedState(onBrightnessDragging)
    val touchSlop = LocalViewConfiguration.current.touchSlop
    var scale by remember(pageKey) { mutableFloatStateOf(1f) }
    var offset by remember(pageKey) { mutableStateOf(Offset.Zero) }
    var containerSize by remember { mutableStateOf(Size.Zero) }
    var contentSize by remember { mutableStateOf(Size.Zero) }

    LaunchedEffect(pageKey) {
        scale = 1f
        offset = Offset.Zero
        onScaleChange(1f)
    }

    LaunchedEffect(contentSize, containerSize, scale) {
        onOverflowChange(contentOverflows(contentSize, containerSize, scale))
        offset = clampOffset(offset, scale, contentSize, containerSize)
    }

    fun toggleZoomAt(tap: Offset) {
        if (containerSize.width <= 0f || containerSize.height <= 0f) return
        if (scale > SNAP_SCALE) {
            scale = MIN_SCALE
            offset = Offset.Zero
        } else {
            val target = DOUBLE_TAP_ZOOM.coerceIn(MIN_SCALE, MAX_SCALE)
            offset = zoomOffsetAtPoint(
                tap = tap,
                fromScale = scale,
                toScale = target,
                currentOffset = offset,
                container = containerSize,
            ).let { clampOffset(it, target, contentSize, containerSize) }
            scale = target
        }
        onScaleChange(scale)
    }

    Box(
        Modifier
            .fillMaxSize()
            .clipToBounds()
            .onSizeChanged { containerSize = it.toSize() }
            .pointerInput(pageKey) {
                detectTapGestures(
                    onTap = { currentOnTap() },
                    onDoubleTap = ::toggleZoomAt,
                )
            }
            .pointerInput(pageKey, containerSize, contentSize) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    currentOnInteractingChange(true)
                    var zoom = scale
                    var pan = offset
                    var multiTouch = false
                    var horizontalTravel = 0f
                    var verticalTravel = 0f
                    var movedBeyondSlop = false
                    var brightnessMode = false
                    val holdDeadline = down.uptimeMillis + HOLD_TO_ADJUST_MS

                    do {
                        // Until the finger moves, wait for the hold deadline. Holding still
                        // switches this gesture to brightness; moving first keeps pan/zoom/swipe.
                        val event = if (!brightnessMode && !movedBeyondSlop) {
                            withTimeoutOrNull(holdDeadline - SystemClock.uptimeMillis()) {
                                awaitPointerEvent()
                            }
                        } else {
                            awaitPointerEvent()
                        }
                        if (event == null) {
                            brightnessMode = true
                            currentOnBrightnessDragging(true)
                            continue
                        }
                        val pressed = event.changes.filter { it.pressed }
                        if (pressed.isEmpty()) break
                        if (pressed.size >= 2) multiTouch = true
                        if (!movedBeyondSlop &&
                            event.changes.any { (it.position - down.position).getDistance() > touchSlop }
                        ) {
                            movedBeyondSlop = true
                        }

                        val zoomChange = event.calculateZoom()
                        val panChange = event.calculatePan()
                        val moved = event.changes.any { it.positionChanged() }
                        if (!moved) continue

                        if (brightnessMode) {
                            if (!multiTouch && containerSize.height > 0f) {
                                currentOnBrightnessDelta(-panChange.y / containerSize.height)
                            }
                            pressed.forEach { it.consume() }
                            continue
                        }

                        val overflows = contentOverflows(contentSize, containerSize, zoom)
                        val zooming = multiTouch || zoomChange != 1f
                        val primarilyVertical = abs(panChange.y) >= abs(panChange.x)

                        when {
                            zooming || zoom > SNAP_SCALE -> {
                                zoom = (zoom * zoomChange).coerceIn(MIN_SCALE, MAX_SCALE)
                                if (zoom <= SNAP_SCALE &&
                                    !contentOverflows(contentSize, containerSize, MIN_SCALE)
                                ) {
                                    zoom = MIN_SCALE
                                    pan = Offset.Zero
                                } else {
                                    pan = clampOffset(pan + panChange, zoom, contentSize, containerSize)
                                }
                                scale = zoom
                                offset = pan
                                onScaleChange(scale)
                                pressed.forEach { it.consume() }
                            }
                            overflows && primarilyVertical -> {
                                pan = clampOffset(pan + panChange, zoom, contentSize, containerSize)
                                offset = pan
                                verticalTravel += panChange.y
                                pressed.forEach { it.consume() }
                            }
                            canSwipePages -> {
                                horizontalTravel += panChange.x
                                verticalTravel += panChange.y
                                pressed.forEach { it.consume() }
                            }
                        }
                    } while (true)

                    currentOnBrightnessDragging(false)
                    currentOnInteractingChange(false)

                    if (scale < SNAP_SCALE && !contentOverflows(contentSize, containerSize, MIN_SCALE)) {
                        scale = MIN_SCALE
                        offset = Offset.Zero
                        onScaleChange(scale)
                    }

                    // Swipe left → next, swipe right → previous
                    if (
                        canSwipePages &&
                        !multiTouch &&
                        scale <= SNAP_SCALE &&
                        abs(horizontalTravel) > PAGE_SWIPE_THRESHOLD_PX &&
                        abs(horizontalTravel) > abs(verticalTravel)
                    ) {
                        if (horizontalTravel > 0f) onSwipePrev() else onSwipeNext()
                    }
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .wrapContentHeight()
                .onSizeChanged { contentSize = it.toSize() }
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    translationX = offset.x
                    translationY = offset.y
                    transformOrigin = TransformOrigin.Center
                },
            content = content,
        )
    }
}

/** Screen brightness for this window only; reset to the system level when the reader leaves. */
private object ReaderBrightness {
    fun current(activity: Activity): Float {
        val windowLevel = activity.window.attributes.screenBrightness
        if (windowLevel >= 0f) return windowLevel
        return try {
            Settings.System.getInt(activity.contentResolver, Settings.System.SCREEN_BRIGHTNESS) / 255f
        } catch (e: Settings.SettingNotFoundException) {
            0.5f
        }
    }

    fun set(activity: Activity, level: Float) {
        val window = activity.window
        val params = window.attributes
        params.screenBrightness = level.coerceIn(MIN_BRIGHTNESS, 1f)
        window.attributes = params
    }

    fun reset(activity: Activity) {
        val window = activity.window
        val params = window.attributes
        if (params.screenBrightness >= 0f) {
            params.screenBrightness = -1f
            window.attributes = params
        }
    }
}

/**
 * Keep the tapped viewport point fixed while changing scale (center transform origin).
 */
private fun zoomOffsetAtPoint(
    tap: Offset,
    fromScale: Float,
    toScale: Float,
    currentOffset: Offset,
    container: Size,
): Offset {
    val from = fromScale.coerceAtLeast(0.01f)
    val center = Offset(container.width / 2f, container.height / 2f)
    val focus = tap - center - currentOffset
    return tap - center - focus * (toScale / from)
}

private fun contentOverflows(content: Size, container: Size, scale: Float): Boolean {
    if (content.width <= 0f || content.height <= 0f) return false
    if (container.width <= 0f || container.height <= 0f) return false
    return content.width * scale > container.width + 1f ||
        content.height * scale > container.height + 1f
}

/** Clamp pan for center transform origin. */
private fun clampOffset(
    offset: Offset,
    scale: Float,
    content: Size,
    container: Size,
): Offset {
    if (content.width <= 0f || content.height <= 0f || container.width <= 0f || container.height <= 0f) {
        return Offset.Zero
    }
    val scaledW = content.width * scale
    val scaledH = content.height * scale
    val maxX = ((scaledW - container.width) / 2f).coerceAtLeast(0f)
    val maxY = ((scaledH - container.height) / 2f).coerceAtLeast(0f)
    return Offset(
        x = offset.x.coerceIn(-maxX, maxX),
        y = offset.y.coerceIn(-maxY, maxY),
    )
}
