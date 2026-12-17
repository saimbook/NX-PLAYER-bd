package com.example.ui.player

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import android.media.AudioManager
import android.net.Uri
import android.provider.Settings
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode as AnimationRepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.Audiotrack
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.BrightnessHigh
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChildCare
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NightlightRound
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Headset
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import android.os.Build
import com.example.R
import com.example.model.AspectMode
import com.example.model.DecoderMode
import com.example.model.MediaType
import com.example.model.RepeatMode
import com.example.service.PlayerSessionHolder
import com.example.ui.theme.AmberGlow
import com.example.ui.theme.AmberMuted
import com.example.ui.theme.CoralFlame
import com.example.ui.theme.CyanMuted
import com.example.ui.theme.CyanWave
import com.example.ui.theme.ErrorContainerDark
import com.example.ui.theme.ErrorCrimson
import com.example.ui.theme.IvoryText
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SteelText
import com.example.util.VideoScreenshotHelper
import com.example.util.formatDuration
import com.example.util.formatSignedDeltaSeconds
import com.example.util.formatSpeed
import com.example.util.toBengali
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.videolan.libvlc.util.VLCVideoLayout
import kotlin.math.abs
import kotlin.math.roundToInt

private enum class DragGestureMode {
    NONE,
    BRIGHTNESS,
    VOLUME,
    SEEK,
    PINCH,
}

private enum class PlayerSheetType {
    NONE,
    AUDIO,
    SUBTITLE,
    SPEED,
    DECODER,
    EQUALIZER,
    AB_REPEAT,
    BOOKMARKS,
    EYE_COMFORT,
    SLEEP_TIMER,
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlayerScreen(
    controller: VlcPlayerController,
    isInPipMode: Boolean,
    onEnterPip: () -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val audioManager = remember(context) {
        context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    }
    val lifecycleOwner = LocalLifecycleOwner.current
    val state by controller.uiState.collectAsStateWithLifecycle()

    var controlsVisible by remember { mutableStateOf(true) }
    var isLocked by remember { mutableStateOf(false) }
    var isKidsLocked by remember { mutableStateOf(false) }
    var showKidsPinSetupDialog by remember { mutableStateOf(false) }
    var showKidsPinVerifyDialog by remember { mutableStateOf(false) }
    var unlockButtonVisible by remember { mutableStateOf(false) }
    var isLandscape by remember { mutableStateOf(false) }
    var activeSheet by remember { mutableStateOf(PlayerSheetType.NONE) }
    var videoLayoutRef by remember { mutableStateOf<VLCVideoLayout?>(null) }
    var screenshotFlashVisible by remember { mutableStateOf(false) }
    val playerPrefs = remember(context) { com.example.data.local.PlayerPreferences(context) }
    var isMirrored by remember { mutableStateOf(false) }
    var eyeComfortEnabled by remember { mutableStateOf(playerPrefs.isEyeComfortEnabled()) }
    var eyeComfortIntensity by remember { mutableFloatStateOf(playerPrefs.getEyeComfortIntensity()) }
    val coroutineScope = rememberCoroutineScope()

    // Seek scrubbing state
    var isSliderScrubbing by remember { mutableStateOf(false) }
    var sliderPositionMs by remember { mutableLongStateOf(0L) }

    // Gesture HUD states
    var hudBrightnessPercent by remember { mutableStateOf<Int?>(null) }
    var hudVolumePercent by remember { mutableStateOf<Int?>(null) }
    var hudSeekPreview by remember { mutableStateOf<Pair<Long, Long>?>(null) } // targetMs to deltaMs
    var doubleTapForwardVisible by remember { mutableStateOf(false) }
    var doubleTapBackwardVisible by remember { mutableStateOf(false) }
    var pinchZoom by remember { mutableFloatStateOf(1f) }
    var panX by remember { mutableFloatStateOf(0f) }
    var panY by remember { mutableFloatStateOf(0f) }
    var hudZoomLevel by remember { mutableStateOf<Float?>(null) }

    // Brightness state
    var currentBrightness by remember {
        mutableFloatStateOf(readInitialBrightness(activity, context))
    }

    val srtPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri: Uri? ->
        if (uri != null) {
            controller.loadExternalSrt(uri)
        }
    }

    // Keep foreground service in sync with backgroundPlayEnabled
    LaunchedEffect(state.backgroundPlayEnabled, state.currentItem.id, state.errorMessage) {
        PlayerSessionHolder.syncForegroundService(context)
    }

    // Immersive system bars (hide status + navigation bars) & cutout edge-to-edge
    DisposableEffect(activity, controller) {
        val window = activity?.window
        val originalCutoutMode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && window != null) {
            val lp = window.attributes
            val prev = lp.layoutInDisplayCutoutMode
            lp.layoutInDisplayCutoutMode =
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            window.attributes = lp
            prev
        } else {
            0
        }
        if (window != null) {
            val insetsController = WindowCompat.getInsetsController(window, window.decorView)
            insetsController.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            insetsController.hide(WindowInsetsCompat.Type.systemBars())
        }
        onDispose {
            if (window != null) {
                val insetsController = WindowCompat.getInsetsController(window, window.decorView)
                insetsController.show(WindowInsetsCompat.Type.systemBars())
                val lp = window.attributes
                lp.screenBrightness = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    lp.layoutInDisplayCutoutMode = originalCutoutMode
                }
                window.attributes = lp
            }
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            controller.detachVideoLayout()
        }
    }

    LaunchedEffect(controlsVisible, activeSheet, isInPipMode) {
        val window = activity?.window
        if (window != null && !isInPipMode && activeSheet == PlayerSheetType.NONE) {
            val insetsController = WindowCompat.getInsetsController(window, window.decorView)
            insetsController.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            insetsController.hide(WindowInsetsCompat.Type.systemBars())
        }
    }

    // Pause on background unless in PiP or background audio is enabled; keep bars hidden on resume
    val latestPip by rememberUpdatedState(isInPipMode)
    val latestBgEnabled by rememberUpdatedState(state.backgroundPlayEnabled)
    DisposableEffect(lifecycleOwner, controller) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val window = activity?.window
                if (window != null) {
                    val insetsController = WindowCompat.getInsetsController(window, window.decorView)
                    insetsController.systemBarsBehavior =
                        WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                    insetsController.hide(WindowInsetsCompat.Type.systemBars())
                }
            } else if (event == Lifecycle.Event.ON_PAUSE) {
                if (!latestPip && !latestBgEnabled && activity?.isInPictureInPictureMode != true) {
                    controller.pausePlayback()
                } else if (latestBgEnabled) {
                    PlayerSessionHolder.syncForegroundService(context)
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    // Auto-hide controls after 3 seconds while playing
    LaunchedEffect(controlsVisible, state.isPlaying, isLocked, isKidsLocked, activeSheet, isSliderScrubbing) {
        if (controlsVisible && state.isPlaying && !isLocked && !isKidsLocked && activeSheet == PlayerSheetType.NONE && !isSliderScrubbing) {
            delay(3_000L)
            controlsVisible = false
        }
    }

    // Auto-hide unlock prompt after 3 seconds
    LaunchedEffect(unlockButtonVisible, isLocked, isKidsLocked) {
        if (unlockButtonVisible && (isLocked || isKidsLocked)) {
            delay(3_000L)
            unlockButtonVisible = false
        }
    }

    // Auto-hide status toast
    LaunchedEffect(state.statusMessage) {
        if (state.statusMessage != null) {
            delay(2_800L)
            controller.dismissStatusMessage()
        }
    }

    // Auto-hide double-tap overlays
    LaunchedEffect(doubleTapForwardVisible) {
        if (doubleTapForwardVisible) {
            delay(700L)
            doubleTapForwardVisible = false
        }
    }
    LaunchedEffect(doubleTapBackwardVisible) {
        if (doubleTapBackwardVisible) {
            delay(700L)
            doubleTapBackwardVisible = false
        }
    }

    BackHandler {
        when {
            isKidsLocked || isLocked -> {
                unlockButtonVisible = true
            }
            activeSheet != PlayerSheetType.NONE -> {
                activeSheet = PlayerSheetType.NONE
            }
            else -> onBack()
        }
    }

    val latestState by rememberUpdatedState(state)
    val latestIsLocked by rememberUpdatedState(isLocked || isKidsLocked)
    val touchSlop = LocalViewConfiguration.current.touchSlop

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black),
    ) {
        val widthPx = constraints.maxWidth.toFloat().coerceAtLeast(1f)
        val heightPx = constraints.maxHeight.toFloat().coerceAtLeast(1f)

        // LibVLC Video Surface with pinch-to-zoom & pan transform
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clipToBounds()
                .graphicsLayer(
                    scaleX = if (isInPipMode) {
                        if (isMirrored) -1f else 1f
                    } else {
                        if (isMirrored) -pinchZoom else pinchZoom
                    },
                    scaleY = if (isInPipMode) 1f else pinchZoom,
                    translationX = if (isInPipMode) 0f else panX,
                    translationY = if (isInPipMode) 0f else panY,
                ),
        ) {
            AndroidView(
                factory = { ctx ->
                    VLCVideoLayout(ctx).apply {
                        keepScreenOn = true
                        videoLayoutRef = this
                        controller.attachVideoLayout(this)
                    }
                },
                update = { view ->
                    view.keepScreenOn = state.isPlaying
                    videoLayoutRef = view
                    controller.attachVideoLayout(view)
                },
                modifier = Modifier.fillMaxSize(),
            )
        }

        // Audio-only sleek stage
        if (!state.hasVideoOutput || state.currentItem.mediaType == MediaType.AUDIO) {
            AudioStageBackdrop(
                title = state.currentItem.title,
                isPlaying = state.isPlaying,
            )
        }

        // Unified Gesture Surface (Single tap, Double tap 10s, Swipe Volume / Brightness / Seek)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectTapGestures(
                        onTap = {
                            if (latestIsLocked) {
                                unlockButtonVisible = !unlockButtonVisible
                            } else {
                                controlsVisible = !controlsVisible
                            }
                        },
                        onDoubleTap = { offset ->
                            if (latestIsLocked || latestState.errorMessage != null) return@detectTapGestures
                            when {
                                offset.x < widthPx * 0.42f -> {
                                    controller.seekBy(-10_000L)
                                    doubleTapBackwardVisible = true
                                }

                                offset.x > widthPx * 0.58f -> {
                                    controller.seekBy(10_000L)
                                    doubleTapForwardVisible = true
                                }

                                else -> {
                                    controller.togglePlayPause()
                                }
                            }
                        },
                    )
                }
                .pointerInput(widthPx, heightPx) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        if (latestIsLocked || latestState.errorMessage != null) {
                            return@awaitEachGesture
                        }

                        var mode = DragGestureMode.NONE
                        var totalDx = 0f
                        var totalDy = 0f
                        val startX = down.position.x
                        val startBrightness = currentBrightness
                        val maxVolume = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
                        val startVolume = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat()
                        val startPosMs = latestState.positionMs
                        val durationMs = latestState.durationMs
                        var pendingSeekTargetMs = startPosMs

                        while (true) {
                            val event = awaitPointerEvent()
                            val pressedChanges = event.changes.filter { it.pressed }
                            if (pressedChanges.isEmpty()) break

                            if (pressedChanges.size >= 2) {
                                mode = DragGestureMode.PINCH
                                val zoomChange = event.calculateZoom()
                                val panChange = event.calculatePan()
                                val nextZoom = (pinchZoom * zoomChange).coerceIn(1.0f, 3.0f)
                                pinchZoom = nextZoom
                                if (nextZoom <= 1.02f) {
                                    pinchZoom = 1.0f
                                    panX = 0f
                                    panY = 0f
                                } else {
                                    val maxPanX = ((nextZoom - 1f) * widthPx) / 2f
                                    val maxPanY = ((nextZoom - 1f) * heightPx) / 2f
                                    panX = (panX + panChange.x).coerceIn(-maxPanX, maxPanX)
                                    panY = (panY + panChange.y).coerceIn(-maxPanY, maxPanY)
                                }
                                hudZoomLevel = pinchZoom
                                pressedChanges.forEach { it.consume() }
                                continue
                            }

                            if (mode == DragGestureMode.PINCH) {
                                break
                            }

                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) break

                            val delta = change.positionChange()
                            totalDx += delta.x
                            totalDy += delta.y

                            if (mode == DragGestureMode.NONE) {
                                if (abs(totalDx) > touchSlop || abs(totalDy) > touchSlop) {
                                    mode = if (abs(totalDx) > abs(totalDy)) {
                                        if (durationMs > 0L) DragGestureMode.SEEK else DragGestureMode.NONE
                                    } else {
                                        if (startX < widthPx * 0.5f) {
                                            DragGestureMode.BRIGHTNESS
                                        } else {
                                            DragGestureMode.VOLUME
                                        }
                                    }
                                    if (mode == DragGestureMode.NONE) break
                                }
                            }

                            when (mode) {
                                DragGestureMode.BRIGHTNESS -> {
                                    change.consume()
                                    val frac = -totalDy / (heightPx * 0.65f)
                                    val newVal = (startBrightness + frac).coerceIn(0.01f, 1.0f)
                                    currentBrightness = newVal
                                    activity?.window?.let { win ->
                                        val lp = win.attributes
                                        lp.screenBrightness = newVal
                                        win.attributes = lp
                                    }
                                    hudBrightnessPercent = (newVal * 100f).roundToInt().coerceIn(1, 100)
                                }

                                DragGestureMode.VOLUME -> {
                                    change.consume()
                                    val frac = -totalDy / (heightPx * 0.65f)
                                    val newVolFloat = (startVolume + frac * maxVolume).coerceIn(0f, maxVolume.toFloat())
                                    val roundedVol = newVolFloat.roundToInt().coerceIn(0, maxVolume)
                                    audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, roundedVol, 0)
                                    hudVolumePercent = ((newVolFloat / maxVolume.toFloat()) * 100f)
                                        .roundToInt()
                                        .coerceIn(0, 100)
                                }

                                DragGestureMode.SEEK -> {
                                    change.consume()
                                    val maxSpanMs = durationMs.coerceAtMost(120_000L)
                                    val seekDeltaMs = ((totalDx / widthPx) * maxSpanMs).toLong()
                                    pendingSeekTargetMs = (startPosMs + seekDeltaMs).coerceIn(0L, durationMs)
                                    hudSeekPreview = pendingSeekTargetMs to (pendingSeekTargetMs - startPosMs)
                                }

                                DragGestureMode.NONE,
                                DragGestureMode.PINCH -> Unit
                            }
                        }

                        if (mode == DragGestureMode.SEEK) {
                            controller.seekTo(pendingSeekTargetMs)
                        }
                        hudBrightnessPercent = null
                        hudVolumePercent = null
                        hudSeekPreview = null
                        hudZoomLevel = null
                    }
                },
        )

        // Double-Tap Seek Indicators (-10s / +10s)
        AnimatedVisibility(
            visible = doubleTapBackwardVisible,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = 36.dp),
        ) {
            DoubleTapBadge(
                isForward = false,
                label = stringResource(R.string.seek_backward_10s),
            )
        }
        AnimatedVisibility(
            visible = doubleTapForwardVisible,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 36.dp),
        ) {
            DoubleTapBadge(
                isForward = true,
                label = stringResource(R.string.seek_forward_10s),
            )
        }

        // Swipe Gesture HUDs (Brightness / Volume / Seek)
        hudBrightnessPercent?.let { pct ->
            VerticalHudPill(
                icon = Icons.Rounded.BrightnessHigh,
                label = stringResource(R.string.brightness_label),
                percent = pct,
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(bottom = 24.dp),
            )
        }
        hudVolumePercent?.let { pct ->
            VerticalHudPill(
                icon = Icons.AutoMirrored.Rounded.VolumeUp,
                label = stringResource(R.string.volume_label),
                percent = pct,
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(bottom = 24.dp),
            )
        }
        hudSeekPreview?.let { (targetMs, deltaMs) ->
            SeekPreviewHudPill(
                targetMs = targetMs,
                deltaMs = deltaMs,
                modifier = Modifier.align(Alignment.Center),
            )
        }
        hudZoomLevel?.let { zoom ->
            VerticalHudPill(
                icon = Icons.Rounded.AspectRatio,
                label = "জুম",
                percent = (zoom * 100f).roundToInt(),
                modifier = Modifier.align(Alignment.Center),
            )
        }

        // Buffering spinner
        if (state.isBuffering && state.errorMessage == null && hudSeekPreview == null) {
            CircularProgressIndicator(
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(48.dp),
            )
        }

        // Screenshot Shutter Flash
        AnimatedVisibility(
            visible = screenshotFlashVisible,
            enter = fadeIn(animationSpec = tween(70)),
            exit = fadeOut(animationSpec = tween(220)),
            modifier = Modifier.fillMaxSize(),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.White.copy(alpha = 0.45f)),
            )
        }

        // Unlocked Player Controls Overlay (floating lightly translucent over full-screen video)
        AnimatedVisibility(
            visible = !isInPipMode && controlsVisible && !isLocked && !isKidsLocked && state.errorMessage == null,
            enter = fadeIn(animationSpec = tween(180)),
            exit = fadeOut(animationSpec = tween(220)),
            modifier = Modifier.fillMaxSize(),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                ObsidianVoid.copy(alpha = 0.28f),
                                Color.Transparent,
                                Color.Transparent,
                                ObsidianVoid.copy(alpha = 0.34f),
                            ),
                        ),
                    ),
            ) {
                // Floating Translucent Top Bar
                Surface(
                    color = ObsidianVoid.copy(alpha = 0.44f),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                        .windowInsetsPadding(WindowInsets.statusBars)
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                        .border(1.dp, IvoryText.copy(alpha = 0.12f), RoundedCornerShape(18.dp)),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("player_back_button"),
                        ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.go_back),
                            tint = IvoryText,
                        )
                    }

                    Spacer(modifier = Modifier.width(6.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = state.currentItem.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = IvoryText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        val subtitleText = if (state.currentItem.mediaType == MediaType.AUDIO) {
                            listOfNotNull(
                                state.currentItem.artist?.takeIf { it.isNotBlank() },
                                state.currentItem.album?.takeIf { it.isNotBlank() },
                            ).joinToString(" • ").ifBlank { state.currentItem.folderName }
                        } else {
                            state.currentItem.folderName
                        }
                        Text(
                            text = subtitleText,
                            style = MaterialTheme.typography.labelSmall,
                            color = SteelText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && state.currentItem.mediaType == MediaType.VIDEO) {
                        IconButton(
                            onClick = onEnterPip,
                            modifier = Modifier.testTag("pip_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PictureInPictureAlt,
                                contentDescription = stringResource(R.string.pip_mode),
                                tint = IvoryText,
                            )
                        }
                    }

                    IconButton(
                        onClick = { controller.toggleFavorite() },
                        modifier = Modifier.testTag("player_favorite_button"),
                    ) {
                        Icon(
                            imageVector = if (state.isCurrentFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = stringResource(
                                if (state.isCurrentFavorite) R.string.remove_from_favorites else R.string.add_to_favorites,
                            ),
                            tint = if (state.isCurrentFavorite) CoralFlame else IvoryText,
                        )
                    }

                    IconButton(
                        onClick = { controller.toggleBackgroundPlay() },
                        modifier = Modifier.testTag("background_audio_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Headset,
                            contentDescription = stringResource(R.string.background_audio),
                            tint = if (state.backgroundPlayEnabled) MaterialTheme.colorScheme.primary else IvoryText,
                        )
                    }

                    IconButton(
                        onClick = {
                            isLandscape = !isLandscape
                            activity?.requestedOrientation = if (isLandscape) {
                                ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                            } else {
                                ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT
                            }
                        },
                        modifier = Modifier.testTag("rotate_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ScreenRotation,
                            contentDescription = stringResource(R.string.rotate_screen),
                            tint = IvoryText,
                        )
                    }

                        IconButton(
                            onClick = {
                                isLocked = true
                                controlsVisible = false
                                unlockButtonVisible = true
                            },
                            modifier = Modifier.testTag("lock_screen_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = stringResource(R.string.lock_screen),
                                tint = IvoryText,
                            )
                        }
                    }
                }

                // Center Play / Pause / Prev / Next
                Row(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalArrangement = Arrangement.spacedBy(26.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        onClick = { controller.playPrevious() },
                        enabled = state.hasPrevious,
                        shape = CircleShape,
                        color = ObsidianCard.copy(alpha = if (state.hasPrevious) 0.78f else 0.35f),
                        modifier = Modifier
                            .size(54.dp)
                            .testTag("previous_button"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.SkipPrevious,
                                contentDescription = stringResource(R.string.previous_media),
                                tint = if (state.hasPrevious) IvoryText else SteelText.copy(alpha = 0.45f),
                                modifier = Modifier.size(30.dp),
                            )
                        }
                    }

                    Surface(
                        onClick = { controller.togglePlayPause() },
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .size(72.dp)
                            .testTag("play_pause_button"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (state.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = stringResource(R.string.play_pause),
                                tint = ObsidianVoid,
                                modifier = Modifier.size(40.dp),
                            )
                        }
                    }

                    Surface(
                        onClick = { controller.playNext() },
                        enabled = state.hasNext,
                        shape = CircleShape,
                        color = ObsidianCard.copy(alpha = if (state.hasNext) 0.78f else 0.35f),
                        modifier = Modifier
                            .size(54.dp)
                            .testTag("next_button"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.SkipNext,
                                contentDescription = stringResource(R.string.next_media),
                                tint = if (state.hasNext) IvoryText else SteelText.copy(alpha = 0.45f),
                                modifier = Modifier.size(30.dp),
                            )
                        }
                    }
                }

                // Floating Translucent Bottom Controls Bar
                Surface(
                    color = ObsidianVoid.copy(alpha = 0.46f),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                        .windowInsetsPadding(WindowInsets.navigationBars)
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                        .border(1.dp, IvoryText.copy(alpha = 0.12f), RoundedCornerShape(20.dp)),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                    ) {
                        val displayedPos = if (isSliderScrubbing) sliderPositionMs else state.positionMs
                        val totalDur = state.durationMs.coerceAtLeast(1L)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                        Text(
                            text = formatDuration(displayedPos),
                            style = MaterialTheme.typography.labelMedium,
                            color = IvoryText,
                        )
                        Slider(
                            value = (displayedPos.toFloat() / totalDur.toFloat()).coerceIn(0f, 1f),
                            onValueChange = { fraction ->
                                isSliderScrubbing = true
                                sliderPositionMs = (fraction * totalDur).toLong()
                            },
                            onValueChangeFinished = {
                                controller.seekTo(sliderPositionMs)
                                isSliderScrubbing = false
                            },
                            colors = SliderDefaults.colors(
                                thumbColor = MaterialTheme.colorScheme.primary,
                                activeTrackColor = MaterialTheme.colorScheme.primary,
                                inactiveTrackColor = IvoryText.copy(alpha = 0.25f),
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 8.dp)
                                .testTag("seek_slider"),
                        )
                        Text(
                            text = formatDuration(state.durationMs),
                            style = MaterialTheme.typography.labelMedium,
                            color = SteelText,
                        )
                    }

                        Spacer(modifier = Modifier.height(2.dp))

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            val aspectLabel = when (state.aspectMode) {
                                AspectMode.FIT -> stringResource(R.string.aspect_fit)
                                AspectMode.FILL -> stringResource(R.string.aspect_fill)
                                AspectMode.CROP -> stringResource(R.string.aspect_crop)
                            }
                            PlayerActionChip(
                                icon = Icons.Rounded.AspectRatio,
                                label = aspectLabel,
                                isActive = state.aspectMode != AspectMode.FIT,
                                onClick = {
                                    pinchZoom = 1f
                                    panX = 0f
                                    panY = 0f
                                    controller.cycleAspectMode()
                                },
                                testTag = "aspect_mode_button",
                            )
                            PlayerActionChip(
                                icon = Icons.Rounded.Audiotrack,
                                label = stringResource(R.string.audio_tracks),
                                onClick = { activeSheet = PlayerSheetType.AUDIO },
                                testTag = "audio_track_button",
                            )
                            PlayerActionChip(
                                icon = Icons.Rounded.Subtitles,
                                label = stringResource(R.string.subtitles),
                                isActive = state.selectedSubtitleTrackId >= 0,
                                onClick = { activeSheet = PlayerSheetType.SUBTITLE },
                                testTag = "subtitle_button",
                            )
                            PlayerActionChip(
                                icon = Icons.Rounded.Speed,
                                label = "${stringResource(R.string.playback_speed)} (${formatSpeed(state.playbackSpeed)})",
                                isActive = abs(state.playbackSpeed - 1.0f) > 0.01f,
                                onClick = { activeSheet = PlayerSheetType.SPEED },
                                testTag = "speed_button",
                            )
                            val decoderShort = when (state.decoderMode) {
                                DecoderMode.AUTO -> stringResource(R.string.decoder_auto)
                                DecoderMode.HARDWARE -> "HW"
                                DecoderMode.SOFTWARE -> "SW"
                            }
                            PlayerActionChip(
                                icon = Icons.Rounded.Memory,
                                label = "${stringResource(R.string.decoder_label)} ($decoderShort)",
                                isActive = state.decoderMode != DecoderMode.AUTO,
                                onClick = { activeSheet = PlayerSheetType.DECODER },
                                testTag = "decoder_button",
                            )
                            val eqSuffix = if (state.volumeBoostPercent > 100) {
                                " (${state.volumeBoostPercent.toBengali()}%)"
                            } else ""
                            PlayerActionChip(
                                icon = Icons.Rounded.GraphicEq,
                                label = "ইকুয়ালাইজার$eqSuffix",
                                isActive = state.equalizerEnabled || state.volumeBoostPercent > 100,
                                onClick = { activeSheet = PlayerSheetType.EQUALIZER },
                                testTag = "equalizer_button",
                            )
                            PlayerActionChip(
                                icon = Icons.Rounded.Shuffle,
                                label = stringResource(if (state.shuffleEnabled) R.string.shuffle_on else R.string.shuffle_label),
                                isActive = state.shuffleEnabled,
                                onClick = { controller.toggleShuffle() },
                                testTag = "shuffle_button",
                            )
                            val repeatLabelRes = when (state.repeatMode) {
                                RepeatMode.OFF -> R.string.repeat_label
                                RepeatMode.ALL -> R.string.repeat_all
                                RepeatMode.ONE -> R.string.repeat_one
                            }
                            PlayerActionChip(
                                icon = if (state.repeatMode == RepeatMode.ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                                label = stringResource(repeatLabelRes),
                                isActive = state.repeatMode != RepeatMode.OFF,
                                onClick = { controller.cycleRepeatMode() },
                                testTag = "repeat_button",
                            )
                            val abActive = state.abPointAMs != null || state.abPointBMs != null
                            PlayerActionChip(
                                icon = Icons.Rounded.Repeat,
                                label = if (abActive) "${stringResource(R.string.ab_repeat)} ●" else stringResource(R.string.ab_repeat),
                                isActive = abActive,
                                onClick = { activeSheet = PlayerSheetType.AB_REPEAT },
                                testTag = "ab_repeat_button",
                            )
                        val timerLabel = state.sleepTimerRemainingMs?.let { rem ->
                            "${stringResource(R.string.sleep_timer)} (${formatDuration(rem)})"
                        } ?: stringResource(R.string.sleep_timer)
                        if (state.hasVideoOutput && state.currentItem.mediaType == MediaType.VIDEO) {
                            PlayerActionChip(
                                icon = Icons.Rounded.CameraAlt,
                                label = stringResource(R.string.take_screenshot),
                                onClick = {
                                    coroutineScope.launch {
                                        screenshotFlashVisible = true
                                        delay(110L)
                                        screenshotFlashVisible = false
                                        val res = VideoScreenshotHelper.captureAndSave(
                                            context = context,
                                            rootVideoView = videoLayoutRef,
                                            mediaUri = state.currentItem.uri,
                                            positionMs = state.positionMs,
                                            title = state.currentItem.title,
                                        )
                                        controller.showStatusMessage(
                                            context.getString(
                                                if (res.success) R.string.screenshot_saved else R.string.screenshot_failed,
                                            ),
                                        )
                                    }
                                },
                                testTag = "screenshot_button",
                            )
                        }
                        val bookmarkCountSuffix = if (state.bookmarks.isNotEmpty()) {
                            " (${state.bookmarks.size.toBengali()})"
                        } else ""
                        PlayerActionChip(
                            icon = Icons.Rounded.Bookmark,
                            label = "${stringResource(R.string.bookmarks_title)}$bookmarkCountSuffix",
                            onClick = { activeSheet = PlayerSheetType.BOOKMARKS },
                            testTag = "bookmarks_button",
                        )
                        if (state.hasVideoOutput && state.currentItem.mediaType == MediaType.VIDEO) {
                            PlayerActionChip(
                                icon = Icons.Rounded.Flip,
                                label = stringResource(R.string.mirror_mode),
                                isActive = isMirrored,
                                onClick = {
                                    isMirrored = !isMirrored
                                    controller.showStatusMessage(
                                        context.getString(
                                            if (isMirrored) R.string.mirror_on else R.string.mirror_off,
                                        ),
                                    )
                                },
                                testTag = "mirror_button",
                            )
                        }
                        PlayerActionChip(
                            icon = Icons.Rounded.NightlightRound,
                            label = stringResource(R.string.eye_comfort_title),
                            isActive = eyeComfortEnabled,
                            onClick = { activeSheet = PlayerSheetType.EYE_COMFORT },
                            testTag = "eye_comfort_button",
                        )
                        PlayerActionChip(
                            icon = Icons.Rounded.ChildCare,
                            label = stringResource(R.string.kids_lock),
                            isActive = isKidsLocked,
                            onClick = {
                                if (playerPrefs.hasKidsPin()) {
                                    isKidsLocked = true
                                    isLocked = false
                                    controlsVisible = false
                                    activeSheet = PlayerSheetType.NONE
                                    unlockButtonVisible = true
                                    controller.showStatusMessage(context.getString(R.string.kids_lock_active))
                                } else {
                                    showKidsPinSetupDialog = true
                                }
                            },
                            testTag = "kids_lock_button",
                        )
                            PlayerActionChip(
                                icon = Icons.Rounded.Bedtime,
                                label = timerLabel,
                                isActive = state.sleepTimerRemainingMs != null,
                                onClick = { activeSheet = PlayerSheetType.SLEEP_TIMER },
                                testTag = "sleep_timer_button",
                            )
                        }
                    }
                }
            }
        }

        // Screen Lock / Kids Lock Floating Unlock Pill
        AnimatedVisibility(
            visible = (isLocked || isKidsLocked) && unlockButtonVisible && state.errorMessage == null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(bottom = 32.dp),
        ) {
            Surface(
                onClick = {
                    if (isKidsLocked) {
                        showKidsPinVerifyDialog = true
                    } else {
                        isLocked = false
                        unlockButtonVisible = false
                        controlsVisible = true
                    }
                },
                color = ObsidianCard.copy(alpha = 0.92f),
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier
                    .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.7f), RoundedCornerShape(24.dp))
                    .testTag("unlock_screen_button"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = if (isKidsLocked) Icons.Rounded.ChildCare else Icons.Rounded.LockOpen,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(
                            if (isKidsLocked) R.string.kids_lock_unlock else R.string.unlock_screen,
                        ),
                        style = MaterialTheme.typography.labelLarge,
                        color = IvoryText,
                    )
                }
            }
        }

        // Resume Notice Pill
        AnimatedVisibility(
            visible = state.resumedNoticeVisible && state.errorMessage == null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(top = 68.dp),
        ) {
            Surface(
                color = ObsidianCard.copy(alpha = 0.92f),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f), RoundedCornerShape(20.dp)),
            ) {
                Row(
                    modifier = Modifier.padding(start = 14.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.resumed_from_last),
                        style = MaterialTheme.typography.labelMedium,
                        color = IvoryText,
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        onClick = { controller.restartFromBeginning() },
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.start_from_beginning),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        )
                    }
                }
            }
        }

        // Status Feedback Toast (e.g. SRT loaded)
        AnimatedVisibility(
            visible = state.statusMessage != null && state.errorMessage == null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(top = 68.dp),
        ) {
            Surface(
                color = ObsidianCard.copy(alpha = 0.92f),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.border(1.dp, CyanWave.copy(alpha = 0.5f), RoundedCornerShape(18.dp)),
            ) {
                Text(
                    text = state.statusMessage.orEmpty(),
                    style = MaterialTheme.typography.labelMedium,
                    color = IvoryText,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                )
            }
        }

        // Corrupt / Incomplete File Bengali Error Overlay (Crash-Safe)
        if (state.errorMessage != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(ObsidianVoid.copy(alpha = 0.94f)),
                contentAlignment = Alignment.Center,
            ) {
                Surface(
                    color = ObsidianCard,
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier
                        .padding(24.dp)
                        .fillMaxWidth()
                        .border(1.dp, ErrorCrimson.copy(alpha = 0.5f), RoundedCornerShape(24.dp))
                        .testTag("player_error_card"),
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(CircleShape)
                                .background(ErrorContainerDark),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ErrorOutline,
                                contentDescription = null,
                                tint = ErrorCrimson,
                                modifier = Modifier.size(34.dp),
                            )
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = stringResource(R.string.error_corrupt_title),
                            style = MaterialTheme.typography.titleLarge,
                            color = IvoryText,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = state.errorMessage.orEmpty(),
                            style = MaterialTheme.typography.bodyMedium,
                            color = SteelText,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = state.currentItem.title,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(modifier = Modifier.height(20.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            OutlinedButton(
                                onClick = onBack,
                                shape = RoundedCornerShape(12.dp),
                            ) {
                                Text(stringResource(R.string.go_back), color = IvoryText)
                            }
                            Button(
                                onClick = { controller.retryCurrentMedia() },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = ObsidianVoid,
                                ),
                                shape = RoundedCornerShape(12.dp),
                            ) {
                                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(stringResource(R.string.retry))
                            }
                            if (state.hasNext) {
                                Button(
                                    onClick = { controller.playNext() },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = ObsidianElevated,
                                        contentColor = IvoryText,
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                ) {
                                    Text(stringResource(R.string.next_media))
                                }
                            }
                        }
                    }
                }
            }
        }

        // Night Eye-Comfort Warm Filter Overlay (non-blocking)
        if (eyeComfortEnabled) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Color(0xFFFF8C00).copy(
                            alpha = (eyeComfortIntensity * 0.45f).coerceIn(0.06f, 0.36f),
                        ),
                    ),
            )
        }
    }

    // Bottom Sheets for Audio Tracks, Subtitles (SRT), and Speed
    if (activeSheet != PlayerSheetType.NONE) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { activeSheet = PlayerSheetType.NONE },
            sheetState = sheetState,
            containerColor = ObsidianSurface,
            contentColor = IvoryText,
        ) {
            when (activeSheet) {
                PlayerSheetType.AUDIO -> AudioTrackSheetContent(
                    tracks = state.audioTracks,
                    selectedId = state.selectedAudioTrackId,
                    onSelect = { id ->
                        controller.selectAudioTrack(id)
                        activeSheet = PlayerSheetType.NONE
                    },
                )

                PlayerSheetType.SUBTITLE -> SubtitleSheetContent(
                    tracks = state.subtitleTracks,
                    selectedId = state.selectedSubtitleTrackId,
                    fontSize = state.subtitleFontSize,
                    colorRgb = state.subtitleColorRgb,
                    delayMs = state.subtitleDelayMs,
                    onSelect = { id ->
                        controller.selectSubtitleTrack(id)
                        activeSheet = PlayerSheetType.NONE
                    },
                    onPickSrtFile = {
                        activeSheet = PlayerSheetType.NONE
                        srtPickerLauncher.launch(arrayOf("application/x-subrip", "text/plain", "*/*"))
                    },
                    onStyleChange = { size, color ->
                        controller.updateSubtitleStyle(size, color)
                    },
                    onAdjustDelay = { delta ->
                        controller.adjustSubtitleDelay(delta)
                    },
                    onResetDelay = {
                        controller.resetSubtitleDelay()
                    },
                )

                PlayerSheetType.SPEED -> SpeedSheetContent(
                    currentSpeed = state.playbackSpeed,
                    onSelect = { speed ->
                        controller.setPlaybackSpeed(speed)
                        activeSheet = PlayerSheetType.NONE
                    },
                )

                PlayerSheetType.DECODER -> DecoderSheetContent(
                    currentMode = state.decoderMode,
                    onSelect = { mode ->
                        controller.setDecoderMode(mode)
                        activeSheet = PlayerSheetType.NONE
                    },
                )

                PlayerSheetType.EQUALIZER -> EqualizerSheetContent(
                    volumeBoostPercent = state.volumeBoostPercent,
                    equalizerEnabled = state.equalizerEnabled,
                    presets = state.equalizerPresets,
                    selectedPresetIndex = state.equalizerPresetIndex,
                    bandFreqs = state.equalizerBandFreqs,
                    bandAmps = state.equalizerBandAmps,
                    onVolumeBoostChange = controller::setVolumeBoost,
                    onEqualizerToggle = controller::setEqualizerEnabled,
                    onSelectPreset = controller::selectEqualizerPreset,
                    onBandChange = controller::setEqualizerBandAmp,
                )

                PlayerSheetType.AB_REPEAT -> AbRepeatSheetContent(
                    pointAMs = state.abPointAMs,
                    pointBMs = state.abPointBMs,
                    currentPosMs = state.positionMs,
                    onSetA = { controller.setAbPointA() },
                    onSetB = {
                        controller.setAbPointB()
                        activeSheet = PlayerSheetType.NONE
                    },
                    onClear = {
                        controller.clearAbRepeat()
                        activeSheet = PlayerSheetType.NONE
                    },
                )

                PlayerSheetType.BOOKMARKS -> BookmarksSheetContent(
                    bookmarks = state.bookmarks,
                    currentPosMs = state.positionMs,
                    onAddBookmark = { note -> controller.addBookmark(note) },
                    onSeekTo = { posMs ->
                        controller.seekTo(posMs)
                        activeSheet = PlayerSheetType.NONE
                    },
                    onDeleteBookmark = { id -> controller.deleteBookmark(id) },
                )

                PlayerSheetType.EYE_COMFORT -> EyeComfortSheetContent(
                    enabled = eyeComfortEnabled,
                    intensity = eyeComfortIntensity,
                    onToggle = { enabled ->
                        eyeComfortEnabled = enabled
                        playerPrefs.setEyeComfortEnabled(enabled)
                    },
                    onIntensityChange = { level ->
                        eyeComfortIntensity = level
                        playerPrefs.setEyeComfortIntensity(level)
                        if (!eyeComfortEnabled) {
                            eyeComfortEnabled = true
                            playerPrefs.setEyeComfortEnabled(true)
                        }
                    },
                )

                PlayerSheetType.SLEEP_TIMER -> SleepTimerSheetContent(
                    remainingMs = state.sleepTimerRemainingMs,
                    onSelectMinutes = { mins ->
                        controller.setSleepTimer(mins)
                        activeSheet = PlayerSheetType.NONE
                    },
                )

                PlayerSheetType.NONE -> Unit
            }
        }
    }

    if (showKidsPinSetupDialog) {
        KidsPinSetupDialog(
            onDismiss = { showKidsPinSetupDialog = false },
            onSavePin = { pin ->
                playerPrefs.saveKidsPin(pin)
                showKidsPinSetupDialog = false
                isKidsLocked = true
                isLocked = false
                controlsVisible = false
                activeSheet = PlayerSheetType.NONE
                unlockButtonVisible = true
                controller.showStatusMessage(context.getString(R.string.kids_lock_active))
            },
        )
    }

    if (showKidsPinVerifyDialog) {
        KidsPinVerifyDialog(
            onDismiss = { showKidsPinVerifyDialog = false },
            onVerify = { pin -> playerPrefs.verifyKidsPin(pin) },
            onUnlocked = {
                showKidsPinVerifyDialog = false
                isKidsLocked = false
                unlockButtonVisible = false
                controlsVisible = true
            },
        )
    }
}

@Composable
private fun AudioStageBackdrop(
    title: String,
    isPlaying: Boolean,
) {
    val transition = rememberInfiniteTransition(label = "audio_pulse")
    val pulse by transition.animateFloat(
        initialValue = 0.45f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = LinearEasing),
            repeatMode = AnimationRepeatMode.Reverse,
        ),
        label = "pulse_bar",
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        CyanMuted.copy(alpha = 0.65f),
                        ObsidianVoid,
                    ),
                ),
            ),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(horizontal = 32.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(116.dp)
                    .clip(CircleShape)
                    .background(ObsidianCard)
                    .border(2.dp, CyanWave.copy(alpha = 0.5f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.MusicNote,
                    contentDescription = null,
                    tint = CyanWave,
                    modifier = Modifier.size(54.dp),
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
            Surface(
                color = CyanMuted,
                shape = RoundedCornerShape(10.dp),
            ) {
                Text(
                    text = stringResource(R.string.audio_only_badge),
                    style = MaterialTheme.typography.labelMedium,
                    color = CyanWave,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.Bottom,
                modifier = Modifier.height(28.dp),
            ) {
                val multipliers = listOf(0.5f, 0.9f, 0.65f, 1.0f, 0.7f)
                multipliers.forEach { m ->
                    val frac = if (isPlaying) (m * pulse).coerceIn(0.25f, 1f) else 0.25f
                    Box(
                        modifier = Modifier
                            .width(6.dp)
                            .fillMaxHeight(frac)
                            .clip(RoundedCornerShape(3.dp))
                            .background(MaterialTheme.colorScheme.primary),
                    )
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = IvoryText,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun PlayerActionChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
    testTag: String,
    isActive: Boolean = false,
) {
    IconButton(
        onClick = onClick,
        modifier = Modifier.testTag(testTag),
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(
                    if (isActive) {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f)
                    } else {
                        ObsidianVoid.copy(alpha = 0.42f)
                    },
                )
                .border(
                    width = 1.dp,
                    color = if (isActive) MaterialTheme.colorScheme.primary else IvoryText.copy(alpha = 0.16f),
                    shape = CircleShape,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (isActive) MaterialTheme.colorScheme.primary else IvoryText,
                modifier = Modifier.size(19.dp),
            )
            if (isActive) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(5.dp)
                        .size(5.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary),
                )
            }
        }
    }
}

@Composable
private fun DoubleTapBadge(
    isForward: Boolean,
    label: String,
) {
    Surface(
        color = ObsidianCard.copy(alpha = 0.86f),
        shape = RoundedCornerShape(22.dp),
        modifier = Modifier.border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.6f), RoundedCornerShape(22.dp)),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(
                imageVector = if (isForward) Icons.Rounded.FastForward else Icons.Rounded.FastRewind,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(28.dp),
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = IvoryText,
            )
        }
    }
}

@Composable
private fun VerticalHudPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    percent: Int,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = ObsidianCard.copy(alpha = 0.9f),
        shape = RoundedCornerShape(20.dp),
        modifier = modifier.border(1.dp, ObsidianOutline, RoundedCornerShape(20.dp)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(24.dp),
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = "$label ${percent.toBengali()}%",
                style = MaterialTheme.typography.titleMedium,
                color = IvoryText,
            )
        }
    }
}

@Composable
private fun SeekPreviewHudPill(
    targetMs: Long,
    deltaMs: Long,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = ObsidianCard.copy(alpha = 0.92f),
        shape = RoundedCornerShape(20.dp),
        modifier = modifier.border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.6f), RoundedCornerShape(20.dp)),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 22.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = formatDuration(targetMs),
                style = MaterialTheme.typography.headlineMedium,
                color = IvoryText,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = formatSignedDeltaSeconds(deltaMs),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

@Composable
private fun AudioTrackSheetContent(
    tracks: List<com.example.model.TrackOption>,
    selectedId: Int,
    onSelect: (Int) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = stringResource(R.string.audio_tracks),
            style = MaterialTheme.typography.titleLarge,
            color = IvoryText,
        )
        if (tracks.isEmpty()) {
            Text(
                text = stringResource(R.string.no_audio_tracks),
                style = MaterialTheme.typography.bodyMedium,
                color = SteelText,
                modifier = Modifier.padding(vertical = 12.dp),
            )
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                items(tracks, key = { it.id }) { track ->
                    TrackOptionRow(
                        label = track.name,
                        selected = track.id == selectedId,
                        onClick = { onSelect(track.id) },
                    )
                }
            }
        }
    }
}

@Composable
private fun SubtitleSheetContent(
    tracks: List<com.example.model.TrackOption>,
    selectedId: Int,
    fontSize: Int,
    colorRgb: Int,
    delayMs: Long,
    onSelect: (Int) -> Unit,
    onPickSrtFile: () -> Unit,
    onStyleChange: (Int, Int) -> Unit,
    onAdjustDelay: (Long) -> Unit,
    onResetDelay: () -> Unit,
) {
    val subColors = listOf(
        0xFFFFFF to Color(0xFFFFFFFF),
        0xFFB300 to Color(0xFFFFB300),
        0xFFEE58 to Color(0xFFFFEE58),
        0x26C6DA to Color(0xFF26C6DA),
        0x69F0AE to Color(0xFF69F0AE),
        0xFF7043 to Color(0xFFFF7043),
    )
    val subSizes = listOf(
        14 to "ছোট",
        18 to "মাঝারি",
        24 to "বড়",
        30 to "অতি বড়",
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = stringResource(R.string.subtitles),
                style = MaterialTheme.typography.titleLarge,
                color = IvoryText,
            )
            Button(
                onClick = onPickSrtFile,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = ObsidianVoid,
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.testTag("pick_srt_button"),
            ) {
                Text(
                    text = stringResource(R.string.load_srt_file),
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }

        // Subtitle Size, Color, and Delay Controls
        Surface(
            color = ObsidianCard,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, ObsidianOutline, RoundedCornerShape(16.dp)),
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = stringResource(R.string.subtitle_settings),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                )

                // Font Size
                Text(
                    text = "${stringResource(R.string.subtitle_size)} (${fontSize.toBengali()})",
                    style = MaterialTheme.typography.labelMedium,
                    color = SteelText,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    subSizes.forEach { (sz, label) ->
                        val selected = abs(fontSize - sz) <= 2
                        Surface(
                            onClick = { onStyleChange(sz, colorRgb) },
                            color = if (selected) MaterialTheme.colorScheme.primary else ObsidianElevated,
                            contentColor = if (selected) ObsidianVoid else IvoryText,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Box(
                                modifier = Modifier.padding(vertical = 12.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(label, style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }

                // Font Color
                Text(
                    text = stringResource(R.string.subtitle_color),
                    style = MaterialTheme.typography.labelMedium,
                    color = SteelText,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    subColors.forEach { (rgb, swatch) ->
                        val selected = (colorRgb and 0xFFFFFF) == rgb
                        Surface(
                            onClick = { onStyleChange(fontSize, rgb) },
                            color = swatch,
                            shape = CircleShape,
                            modifier = Modifier
                                .size(48.dp)
                                .padding(4.dp)
                                .border(
                                    width = if (selected) 3.dp else 1.dp,
                                    color = if (selected) MaterialTheme.colorScheme.primary else ObsidianOutline,
                                    shape = CircleShape,
                                ),
                        ) {
                            if (selected) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = null,
                                        tint = ObsidianVoid,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                // Subtitle Timing Sync
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    val secText = String.format(
                        java.util.Locale.US,
                        "%+.1f সে.",
                        delayMs / 1000.0,
                    )
                    Text(
                        text = "${stringResource(R.string.subtitle_delay)}: $secText",
                        style = MaterialTheme.typography.labelMedium,
                        color = IvoryText,
                    )
                    Surface(
                        onClick = onResetDelay,
                        color = ObsidianElevated,
                        shape = RoundedCornerShape(8.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.subtitle_delay_reset),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf(
                        -500L to "-০.৫",
                        -100L to "-০.১",
                        100L to "+০.১",
                        500L to "+০.৫",
                    ).forEach { (delta, lbl) ->
                        Surface(
                            onClick = { onAdjustDelay(delta) },
                            color = ObsidianElevated,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Box(
                                modifier = Modifier.padding(vertical = 12.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(lbl, style = MaterialTheme.typography.labelMedium, color = IvoryText)
                            }
                        }
                    }
                }
            }
        }

        TrackOptionRow(
            label = stringResource(R.string.subtitle_off),
            selected = selectedId == -1,
            onClick = { onSelect(-1) },
        )

        val visibleTracks = tracks.filter { it.id != -1 }
        if (visibleTracks.isEmpty()) {
            Text(
                text = stringResource(R.string.no_subtitles),
                style = MaterialTheme.typography.bodyMedium,
                color = SteelText,
                modifier = Modifier.padding(vertical = 8.dp),
            )
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                items(visibleTracks, key = { it.id }) { track ->
                    TrackOptionRow(
                        label = track.name,
                        selected = track.id == selectedId,
                        onClick = { onSelect(track.id) },
                    )
                }
            }
        }
    }
}

@Composable
private fun SpeedSheetContent(
    currentSpeed: Float,
    onSelect: (Float) -> Unit,
) {
    val speeds = listOf(0.25f, 0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 1.75f, 2.0f)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = stringResource(R.string.playback_speed),
            style = MaterialTheme.typography.titleLarge,
            color = IvoryText,
        )
        speeds.chunked(4).forEach { rowSpeeds ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                rowSpeeds.forEach { spd ->
                    val selected = abs(currentSpeed - spd) < 0.01f
                    Surface(
                        onClick = { onSelect(spd) },
                        color = if (selected) MaterialTheme.colorScheme.primary else ObsidianCard,
                        contentColor = if (selected) ObsidianVoid else IvoryText,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .border(
                                width = 1.dp,
                                color = if (selected) MaterialTheme.colorScheme.primary else ObsidianOutline,
                                shape = RoundedCornerShape(12.dp),
                            ),
                    ) {
                        Box(
                            modifier = Modifier.padding(vertical = 14.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = formatSpeed(spd),
                                style = MaterialTheme.typography.labelLarge,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EqualizerSheetContent(
    volumeBoostPercent: Int,
    equalizerEnabled: Boolean,
    presets: List<String>,
    selectedPresetIndex: Int,
    bandFreqs: List<Float>,
    bandAmps: List<Float>,
    onVolumeBoostChange: (Int) -> Unit,
    onEqualizerToggle: (Boolean) -> Unit,
    onSelectPreset: (Int) -> Unit,
    onBandChange: (Int, Float) -> Unit,
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Text(
                text = stringResource(R.string.equalizer_title),
                style = MaterialTheme.typography.titleLarge,
                color = IvoryText,
            )
        }

        // Volume Boost up to 200%
        item {
            Surface(
                color = ObsidianCard,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, ObsidianOutline, RoundedCornerShape(16.dp)),
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(R.string.volume_boost),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = "${volumeBoostPercent.toBengali()}%",
                            style = MaterialTheme.typography.titleMedium,
                            color = IvoryText,
                        )
                    }
                    Slider(
                        value = volumeBoostPercent.toFloat(),
                        onValueChange = { onVolumeBoostChange(it.roundToInt()) },
                        valueRange = 0f..200f,
                        colors = SliderDefaults.colors(
                            thumbColor = MaterialTheme.colorScheme.primary,
                            activeTrackColor = if (volumeBoostPercent > 100) CoralFlame else MaterialTheme.colorScheme.primary,
                            inactiveTrackColor = ObsidianOutline,
                        ),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        listOf(100, 150, 200).forEach { pct ->
                            val selected = volumeBoostPercent == pct
                            Surface(
                                onClick = { onVolumeBoostChange(pct) },
                                color = if (selected) MaterialTheme.colorScheme.primary else ObsidianElevated,
                                contentColor = if (selected) ObsidianVoid else IvoryText,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1f),
                            ) {
                                Box(
                                    modifier = Modifier.padding(vertical = 12.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text("${pct.toBengali()}%", style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Equalizer Enable Toggle & Presets
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.equalizer_enable),
                    style = MaterialTheme.typography.titleMedium,
                    color = IvoryText,
                )
                Switch(
                    checked = equalizerEnabled,
                    onCheckedChange = onEqualizerToggle,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = ObsidianVoid,
                        checkedTrackColor = MaterialTheme.colorScheme.primary,
                    ),
                )
            }
        }

        if (presets.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    presets.forEachIndexed { idx, name ->
                        val selected = equalizerEnabled && idx == selectedPresetIndex
                        Surface(
                            onClick = { onSelectPreset(idx) },
                            color = if (selected) MaterialTheme.colorScheme.primary else ObsidianCard,
                            contentColor = if (selected) ObsidianVoid else IvoryText,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.border(
                                1.dp,
                                if (selected) MaterialTheme.colorScheme.primary else ObsidianOutline,
                                RoundedCornerShape(12.dp),
                            ),
                        ) {
                            Text(
                                text = name,
                                style = MaterialTheme.typography.labelMedium,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                            )
                        }
                    }
                }
            }
        }

        items(bandFreqs.size) { index ->
            val freq = bandFreqs[index]
            val amp = bandAmps.getOrElse(index) { 0f }
            val freqLabel = if (freq >= 1000f) {
                "${(freq / 1000f).toInt()}kHz"
            } else {
                "${freq.toInt()}Hz"
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = freqLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = SteelText,
                    modifier = Modifier.width(58.dp),
                )
                Slider(
                    value = amp,
                    onValueChange = { onBandChange(index, it) },
                    enabled = equalizerEnabled,
                    valueRange = -20f..20f,
                    colors = SliderDefaults.colors(
                        thumbColor = MaterialTheme.colorScheme.primary,
                        activeTrackColor = MaterialTheme.colorScheme.primary,
                        inactiveTrackColor = ObsidianOutline,
                    ),
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = String.format(java.util.Locale.US, "%+.0f", amp),
                    style = MaterialTheme.typography.labelMedium,
                    color = IvoryText,
                    textAlign = TextAlign.End,
                    modifier = Modifier.width(36.dp),
                )
            }
        }
    }
}

@Composable
private fun AbRepeatSheetContent(
    pointAMs: Long?,
    pointBMs: Long?,
    currentPosMs: Long,
    onSetA: () -> Unit,
    onSetB: () -> Unit,
    onClear: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = stringResource(R.string.ab_repeat),
            style = MaterialTheme.typography.titleLarge,
            color = IvoryText,
        )
        Surface(
            color = ObsidianCard,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, ObsidianOutline, RoundedCornerShape(14.dp)),
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = "বর্তমান সময়: ${formatDuration(currentPosMs)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = SteelText,
                )
                Text(
                    text = "A: ${pointAMs?.let { formatDuration(it) } ?: "—"}   •   B: ${pointBMs?.let { formatDuration(it) } ?: "—"}",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Button(
                onClick = onSetA,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = ObsidianVoid,
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f),
            ) {
                Text(stringResource(R.string.ab_set_a), style = MaterialTheme.typography.labelLarge)
            }
            Button(
                onClick = onSetB,
                enabled = pointAMs != null && currentPosMs > pointAMs + 500L,
                colors = ButtonDefaults.buttonColors(
                    containerColor = CyanWave,
                    contentColor = ObsidianVoid,
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f),
            ) {
                Text(stringResource(R.string.ab_set_b), style = MaterialTheme.typography.labelLarge)
            }
        }
        if (pointAMs != null || pointBMs != null) {
            OutlinedButton(
                onClick = onClear,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(stringResource(R.string.ab_clear), color = CoralFlame)
            }
        }
    }
}

@Composable
private fun BookmarksSheetContent(
    bookmarks: List<com.example.data.local.VideoBookmarkEntity>,
    currentPosMs: Long,
    onAddBookmark: (String) -> Unit,
    onSeekTo: (Long) -> Unit,
    onDeleteBookmark: (Long) -> Unit,
) {
    var noteInput by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.bookmarks_title),
                style = MaterialTheme.typography.titleLarge,
                color = IvoryText,
            )
            Text(
                text = formatDuration(currentPosMs),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedTextField(
                value = noteInput,
                onValueChange = { noteInput = it },
                placeholder = {
                    Text(
                        text = stringResource(R.string.bookmark_note_hint),
                        color = SteelText,
                        maxLines = 1,
                    )
                },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = ObsidianOutline,
                    focusedTextColor = IvoryText,
                    unfocusedTextColor = IvoryText,
                    cursorColor = MaterialTheme.colorScheme.primary,
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("bookmark_note_input"),
            )
            Button(
                onClick = {
                    onAddBookmark(noteInput)
                    noteInput = ""
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = ObsidianVoid,
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .height(52.dp)
                    .testTag("add_bookmark_confirm_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.BookmarkAdd,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.add_bookmark_here),
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                )
            }
        }

        if (bookmarks.isEmpty()) {
            Text(
                text = stringResource(R.string.no_bookmarks_desc),
                style = MaterialTheme.typography.bodyMedium,
                color = SteelText,
                modifier = Modifier.padding(vertical = 12.dp),
            )
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height((bookmarks.size * 68).coerceAtMost(280).dp),
            ) {
                items(bookmarks, key = { it.id }) { bm ->
                    Surface(
                        onClick = { onSeekTo(bm.positionMs) },
                        color = ObsidianCard,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, ObsidianOutline, RoundedCornerShape(14.dp))
                            .testTag("bookmark_item_${bm.id}"),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer,
                                shape = RoundedCornerShape(8.dp),
                            ) {
                                Text(
                                    text = formatDuration(bm.positionMs),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = bm.label,
                                style = MaterialTheme.typography.bodyLarge,
                                color = IvoryText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            IconButton(
                                onClick = { onDeleteBookmark(bm.id) },
                                modifier = Modifier.testTag("delete_bookmark_${bm.id}"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = stringResource(R.string.delete_bookmark),
                                    tint = CoralFlame,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EyeComfortSheetContent(
    enabled: Boolean,
    intensity: Float,
    onToggle: (Boolean) -> Unit,
    onIntensityChange: (Float) -> Unit,
) {
    val pct = ((intensity - 0.15f) / 0.60f * 100f).roundToInt().coerceIn(0, 100)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.eye_comfort_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = IvoryText,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.eye_comfort_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = SteelText,
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Switch(
                checked = enabled,
                onCheckedChange = onToggle,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = ObsidianVoid,
                    checkedTrackColor = MaterialTheme.colorScheme.primary,
                ),
                modifier = Modifier.testTag("eye_comfort_switch"),
            )
        }

        Surface(
            color = ObsidianCard,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, ObsidianOutline, RoundedCornerShape(14.dp)),
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = stringResource(R.string.eye_comfort_intensity),
                        style = MaterialTheme.typography.labelLarge,
                        color = IvoryText,
                    )
                    Text(
                        text = "${pct.toBengali()}%",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                Slider(
                    value = intensity,
                    onValueChange = onIntensityChange,
                    valueRange = 0.15f..0.75f,
                    colors = SliderDefaults.colors(
                        thumbColor = MaterialTheme.colorScheme.primary,
                        activeTrackColor = MaterialTheme.colorScheme.primary,
                        inactiveTrackColor = ObsidianOutline,
                    ),
                )
            }
        }
    }
}

@Composable
private fun SleepTimerSheetContent(
    remainingMs: Long?,
    onSelectMinutes: (Int) -> Unit,
) {
    val presets = listOf(10, 20, 30, 45, 60, 90)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.sleep_timer),
                style = MaterialTheme.typography.titleLarge,
                color = IvoryText,
            )
            if (remainingMs != null) {
                Text(
                    text = formatDuration(remainingMs),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
        presets.chunked(3).forEach { rowMins ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                rowMins.forEach { mins ->
                    Surface(
                        onClick = { onSelectMinutes(mins) },
                        color = ObsidianCard,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .border(1.dp, ObsidianOutline, RoundedCornerShape(12.dp)),
                    ) {
                        Box(
                            modifier = Modifier.padding(vertical = 14.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "${mins.toBengali()} মি.",
                                style = MaterialTheme.typography.labelLarge,
                                color = IvoryText,
                            )
                        }
                    }
                }
            }
        }
        if (remainingMs != null) {
            OutlinedButton(
                onClick = { onSelectMinutes(0) },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(stringResource(R.string.sleep_timer_off), color = CoralFlame)
            }
        }
    }
}

@Composable
private fun DecoderSheetContent(
    currentMode: DecoderMode,
    onSelect: (DecoderMode) -> Unit,
) {
    val options = listOf(
        DecoderMode.AUTO to stringResource(R.string.decoder_auto),
        DecoderMode.HARDWARE to stringResource(R.string.decoder_hw),
        DecoderMode.SOFTWARE to stringResource(R.string.decoder_sw),
    )
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = stringResource(R.string.decoder_label),
            style = MaterialTheme.typography.titleLarge,
            color = IvoryText,
        )
        options.forEach { (mode, label) ->
            TrackOptionRow(
                label = label,
                selected = mode == currentMode,
                onClick = { onSelect(mode) },
            )
        }
    }
}

@Composable
private fun TrackOptionRow(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else ObsidianCard,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = 1.dp,
                color = if (selected) MaterialTheme.colorScheme.primary else ObsidianOutline,
                shape = RoundedCornerShape(14.dp),
            ),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleMedium,
                color = if (selected) MaterialTheme.colorScheme.primary else IvoryText,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (selected) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}

@Composable
private fun KidsPinSetupDialog(
    onDismiss: () -> Unit,
    onSavePin: (String) -> Unit,
) {
    var pin1 by remember { mutableStateOf("") }
    var pin2 by remember { mutableStateOf("") }
    var errorRes by remember { mutableStateOf<Int?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianCard,
        titleContentColor = IvoryText,
        textContentColor = IvoryText,
        title = {
            Text(
                text = stringResource(R.string.kids_pin_setup_title),
                style = MaterialTheme.typography.titleLarge,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = stringResource(R.string.kids_pin_setup_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = SteelText,
                )
                OutlinedTextField(
                    value = pin1,
                    onValueChange = { input ->
                        if (input.length <= 4 && input.all { it.isDigit() }) {
                            pin1 = input
                            errorRes = null
                        }
                    },
                    placeholder = { Text(stringResource(R.string.pin_hint), color = SteelText) },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = ObsidianOutline,
                        focusedTextColor = IvoryText,
                        unfocusedTextColor = IvoryText,
                        cursorColor = MaterialTheme.colorScheme.primary,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("kids_pin_setup_input"),
                )
                OutlinedTextField(
                    value = pin2,
                    onValueChange = { input ->
                        if (input.length <= 4 && input.all { it.isDigit() }) {
                            pin2 = input
                            errorRes = null
                        }
                    },
                    placeholder = { Text(stringResource(R.string.kids_pin_confirm_hint), color = SteelText) },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = ObsidianOutline,
                        focusedTextColor = IvoryText,
                        unfocusedTextColor = IvoryText,
                        cursorColor = MaterialTheme.colorScheme.primary,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("kids_pin_confirm_input"),
                )
                if (errorRes != null) {
                    Text(
                        text = stringResource(errorRes!!),
                        style = MaterialTheme.typography.labelMedium,
                        color = CoralFlame,
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    when {
                        pin1.length != 4 -> errorRes = R.string.kids_pin_length_error
                        pin1 != pin2 -> errorRes = R.string.pin_mismatch
                        else -> onSavePin(pin1)
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = ObsidianVoid,
                ),
                modifier = Modifier.testTag("kids_pin_save_button"),
            ) {
                Text(stringResource(R.string.save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel), color = SteelText)
            }
        },
    )
}

@Composable
private fun KidsPinVerifyDialog(
    onDismiss: () -> Unit,
    onVerify: (String) -> Boolean,
    onUnlocked: () -> Unit,
) {
    var pin by remember { mutableStateOf("") }
    var wrongPin by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianCard,
        titleContentColor = IvoryText,
        textContentColor = IvoryText,
        title = {
            Text(
                text = stringResource(R.string.kids_pin_verify_title),
                style = MaterialTheme.typography.titleLarge,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = pin,
                    onValueChange = { input ->
                        if (input.length <= 4 && input.all { it.isDigit() }) {
                            pin = input
                            wrongPin = false
                            if (input.length == 4 && onVerify(input)) {
                                onUnlocked()
                            }
                        }
                    },
                    placeholder = { Text(stringResource(R.string.pin_hint), color = SteelText) },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = ObsidianOutline,
                        focusedTextColor = IvoryText,
                        unfocusedTextColor = IvoryText,
                        cursorColor = MaterialTheme.colorScheme.primary,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("kids_pin_verify_input"),
                )
                if (wrongPin) {
                    Text(
                        text = stringResource(R.string.pin_wrong),
                        style = MaterialTheme.typography.labelMedium,
                        color = CoralFlame,
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (onVerify(pin)) {
                        onUnlocked()
                    } else {
                        wrongPin = true
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = ObsidianVoid,
                ),
                modifier = Modifier.testTag("kids_pin_unlock_confirm_button"),
            ) {
                Text(stringResource(R.string.confirm))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel), color = SteelText)
            }
        },
    )
}

private fun readInitialBrightness(activity: Activity?, context: Context): Float {
    val currentAttr = activity?.window?.attributes?.screenBrightness ?: -1f
    if (currentAttr in 0.01f..1.0f) return currentAttr
    return runCatching {
        val sys = Settings.System.getInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS)
        (sys / 255f).coerceIn(0.05f, 1.0f)
    }.getOrDefault(0.5f)
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
