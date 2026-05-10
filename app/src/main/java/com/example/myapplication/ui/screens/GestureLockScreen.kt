package com.example.myapplication.ui.screens

import android.widget.Toast
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapplication.data.AppBiometricManager
import com.example.myapplication.data.GestureLockManager
import com.example.myapplication.data.GestureVerifyResult
import com.example.myapplication.ui.theme.Brand500
import com.example.myapplication.ui.theme.BrandGreen500
import com.example.myapplication.ui.theme.Slate400
import com.example.myapplication.ui.theme.Slate600
import com.example.myapplication.Strings
import kotlinx.coroutines.delay
import kotlin.math.hypot

private val CANVAS_SIZE = 300.dp
private val DOT_RADIUS = 10.dp
private val DOT_SELECTED_RADIUS = 18.dp
private val GRID_SPACING = 75.dp
private val TOUCH_THRESHOLD_DP = 40.dp
private const val THROTTLE_MS = 16L

enum class GestureLockMode {
    SETUP_FIRST,
    SETUP_CONFIRM,
    VERIFY
}

@Composable
fun GestureLockScreen(
    manager: GestureLockManager,
    onUnlocked: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val activity = context as? androidx.fragment.app.FragmentActivity

    var mode by remember {
        mutableStateOf(
            if (GestureLockManager.isGestureSet) GestureLockMode.VERIFY
            else GestureLockMode.SETUP_FIRST
        )
    }

    LaunchedEffect(GestureLockManager.isGestureSet) {
        if (GestureLockManager.isGestureSet && mode == GestureLockMode.SETUP_FIRST) {
            mode = GestureLockMode.VERIFY
        }
    }

    var firstGesture by remember { mutableStateOf<List<Int>?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var selectedDots by remember { mutableStateOf(emptyList<Int>()) }
    var displayPosition by remember { mutableStateOf(Offset.Unspecified) }
    var isDragging by remember { mutableStateOf(false) }
    var attemptsRemaining by remember { mutableStateOf(GestureLockManager.getAttemptsRemaining()) }
    var showForgotDialog by remember { mutableStateOf(false) }
    var isLockedOut by remember { mutableStateOf(GestureLockManager.isLockedOut) }

    // Whether to show fingerprint-first mode (no gesture pattern visible)
    var showBiometricFirst by remember {
        mutableStateOf(
            GestureLockManager.isGestureSet &&
            AppBiometricManager.isBiometricEnabled &&
            activity != null &&
            AppBiometricManager.canAuthenticate(activity) &&
            !GestureLockManager.isLockedOut
        )
    }

    LaunchedEffect(isLockedOut) {
        while (isLockedOut) {
            delay(1000L)
            isLockedOut = GestureLockManager.isLockedOut
        }
        GestureLockManager.resetFailedAttempts()
        attemptsRemaining = GestureLockManager.getAttemptsRemaining()
    }

    val onUnlockedRef by rememberUpdatedState(onUnlocked)

    if (showBiometricFirst) {
        BiometricFirstView(
            activity = activity!!,
            onUnlocked = onUnlockedRef,
            onUseGesture = { showBiometricFirst = false }
        )
    } else {
        GestureLockView(
            modifier = modifier,
            manager = manager,
            context = context,
            activity = activity,
            mode = mode,
            errorMessage = errorMessage,
            onErrorMessageChange = { errorMessage = it },
            selectedDots = selectedDots,
            onSelectedDotsChange = { selectedDots = it },
            displayPosition = displayPosition,
            onDisplayPositionChange = { displayPosition = it },
            isDragging = isDragging,
            onIsDraggingChange = { isDragging = it },
            attemptsRemaining = attemptsRemaining,
            isLockedOut = isLockedOut,
            showForgotDialog = showForgotDialog,
            onShowForgotDialogChange = { showForgotDialog = it },
            onModeChange = { mode = it },
            onFirstGestureChange = { firstGesture = it },
            firstGesture = firstGesture,
            onUnlocked = onUnlockedRef
        )
    }

    if (showForgotDialog) {
        ForgotGestureDialog(
            onDismiss = { showForgotDialog = false },
            onReset = {
                manager.clearGesture()
                showForgotDialog = false
                mode = GestureLockMode.SETUP_FIRST
                firstGesture = null
                errorMessage = null
            }
        )
    }
}

@Composable
private fun BiometricFirstView(
    activity: androidx.fragment.app.FragmentActivity,
    onUnlocked: () -> Unit,
    onUseGesture: () -> Unit
) {
    val context = LocalContext.current

    // Auto-trigger biometric auth when this view appears
    LaunchedEffect(Unit) {
        if (AppBiometricManager.canAuthenticate(activity)) {
            AppBiometricManager.authenticate(
                activity = activity,
                title = Strings.get(context, "gesture_biometric_title"),
                subtitle = Strings.get(context, "gesture_biometric_subtitle"),
                negativeButtonText = Strings.get(context, "action_close"),
                onSuccess = { onUnlocked() },
                onError = {
                    // Biometric dialog dismissed (user tapped close/back) → switch to gesture
                    onUseGesture()
                },
                onFailed = {
                    Toast.makeText(context, Strings.get(context, "gesture_biometric_failed"), Toast.LENGTH_SHORT).show()
                }
            )
        }
    }

    // Pure solid background with fingerprint icon and "使用手势" button
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFE8F5E9)),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            // Large fingerprint icon
            Box(
                modifier = Modifier
                    .size(96.dp)
                    .clip(CircleShape)
                    .background(Color.White)
                    .clickable {
                        if (AppBiometricManager.canAuthenticate(activity)) {
                            AppBiometricManager.authenticate(
                                activity = activity,
                                title = Strings.get(context, "gesture_biometric_title"),
                                subtitle = Strings.get(context, "gesture_biometric_subtitle"),
                                negativeButtonText = Strings.get(context, "action_close"),
                                onSuccess = { onUnlocked() },
                                onError = {
                                    onUseGesture()
                                },
                                onFailed = {
                                    Toast.makeText(context, Strings.get(context, "gesture_biometric_failed"), Toast.LENGTH_SHORT).show()
                                }
                            )
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Fingerprint,
                    contentDescription = Strings.get(context, "settings_biometric_unlock"),
                    tint = Brand500,
                    modifier = Modifier.size(56.dp)
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            // "使用手势" button to switch to gesture lock view
            TextButton(onClick = onUseGesture) {
                Text(
                    text = Strings.get(context, "gesture_biometric_use_gesture"),
                    color = Slate400,
                    fontSize = 14.sp
                )
            }
        }
    }
}

@Composable
private fun GestureLockView(
    modifier: Modifier,
    manager: GestureLockManager,
    context: android.content.Context,
    activity: androidx.fragment.app.FragmentActivity?,
    mode: GestureLockMode,
    errorMessage: String?,
    onErrorMessageChange: (String?) -> Unit,
    selectedDots: List<Int>,
    onSelectedDotsChange: (List<Int>) -> Unit,
    displayPosition: Offset,
    onDisplayPositionChange: (Offset) -> Unit,
    isDragging: Boolean,
    onIsDraggingChange: (Boolean) -> Unit,
    attemptsRemaining: Int,
    isLockedOut: Boolean,
    showForgotDialog: Boolean,
    onShowForgotDialogChange: (Boolean) -> Unit,
    onModeChange: (GestureLockMode) -> Unit,
    onFirstGestureChange: (List<Int>?) -> Unit,
    firstGesture: List<Int>?,
    onUnlocked: () -> Unit
) {
    var firstGestureLocal by remember { mutableStateOf<List<Int>?>(null) }

    val modeText = when (mode) {
        GestureLockMode.SETUP_FIRST -> Strings.get(context, "gesture_setup_first")
        GestureLockMode.SETUP_CONFIRM -> Strings.get(context, "gesture_setup_confirm")
        GestureLockMode.VERIFY -> Strings.get(context, "gesture_verify")
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFFE8F5E9)),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = modeText,
            fontSize = 18.sp,
            fontWeight = FontWeight.SemiBold,
            color = Slate600
        )

        val currentSelectedDots by rememberUpdatedState(selectedDots)
        val currentOnSelectedDotsChange by rememberUpdatedState(onSelectedDotsChange)
        val currentOnDisplayPositionChange by rememberUpdatedState(onDisplayPositionChange)
        val currentOnIsDraggingChange by rememberUpdatedState(onIsDraggingChange)
        val currentOnErrorMessageChange by rememberUpdatedState(onErrorMessageChange)
        val currentOnModeChange by rememberUpdatedState(onModeChange)
        val currentOnFirstGestureChange by rememberUpdatedState(onFirstGestureChange)
        val currentFirstGesture by rememberUpdatedState(firstGesture)
        val currentMode by rememberUpdatedState(mode)
        val currentContext by rememberUpdatedState(context)
        val currentManager by rememberUpdatedState(manager)
        val currentOnUnlocked by rememberUpdatedState(onUnlocked)

        Spacer(modifier = Modifier.height(12.dp))

        if (errorMessage != null) {
            Text(
                text = errorMessage,
                fontSize = 13.sp,
                color = Color(0xFFFF4B4B),
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 32.dp)
            )
        } else {
            Spacer(modifier = Modifier.height(13.dp))
        }

        if (mode == GestureLockMode.VERIFY && attemptsRemaining < GestureLockManager.maxAttempts && !isLockedOut) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = Strings.get(context, "gesture_attempts_remaining", attemptsRemaining),
                fontSize = 12.sp,
                color = Slate400
            )
        }

        if (isLockedOut) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = Strings.get(context, "gesture_locked_out", GestureLockManager.remainingLockoutSeconds.toInt()),
                fontSize = 12.sp,
                color = Color(0xFFFF4B4B)
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        Box(
            modifier = Modifier
                .size(CANVAS_SIZE)
                .pointerInput(Unit) {
                    val cSizePx = CANVAS_SIZE.toPx()
                    val centerX = cSizePx / 2f
                    val centerY = cSizePx / 2f
                    val spacingPx = with(density) { GRID_SPACING.toPx() }
                    val touchPx = with(density) { TOUCH_THRESHOLD_DP.toPx() }

                    val centers = List(9) { index ->
                        val row = index / 3
                        val col = index % 3
                        val x = centerX + (col - 1) * spacingPx
                        val y = centerY + (row - 1) * spacingPx
                        index to Offset(x, y)
                    }

                    fun findDotAt(pos: Offset): Int? {
                        for ((idx, center) in centers) {
                            if (hypot((pos.x - center.x).toDouble(), (pos.y - center.y).toDouble()) < touchPx) {
                                return idx
                            }
                        }
                        return null
                    }

                    var lastFrameTime = 0L

                    detectDragGestures(
                        onDragStart = { offset ->
                            if (GestureLockManager.isLockedOut) return@detectDragGestures
                            currentOnIsDraggingChange(true)
                            lastFrameTime = 0L
                            val dot = findDotAt(offset)
                            if (dot != null && !currentSelectedDots.contains(dot)) {
                                currentOnSelectedDotsChange(currentSelectedDots + dot)
                            }
                        },
                        onDrag = { change, _ ->
                            if (GestureLockManager.isLockedOut) return@detectDragGestures
                            val pos = change.position
                            val now = System.currentTimeMillis()
                            if (now - lastFrameTime >= THROTTLE_MS) {
                                lastFrameTime = now
                                currentOnDisplayPositionChange(pos)
                            }
                            val dot = findDotAt(pos)
                            if (dot != null && !currentSelectedDots.contains(dot)) {
                                currentOnSelectedDotsChange(currentSelectedDots + dot)
                            }
                        },
                        onDragEnd = {
                            currentOnIsDraggingChange(false)
                            val dots = currentSelectedDots
                            currentOnSelectedDotsChange(emptyList())

                            if (GestureLockManager.isLockedOut) {
                                currentOnErrorMessageChange(Strings.get(currentContext, "gesture_locked_out", GestureLockManager.remainingLockoutSeconds.toInt()))
                                return@detectDragGestures
                            }

                            if (dots.size < 4) {
                                currentOnErrorMessageChange(Strings.get(currentContext, "gesture_too_short"))
                                return@detectDragGestures
                            }
                            currentOnErrorMessageChange(null)

                            when (currentMode) {
                                GestureLockMode.SETUP_FIRST -> {
                                    currentOnModeChange(GestureLockMode.SETUP_CONFIRM)
                                    firstGestureLocal = dots
                                    currentOnFirstGestureChange(dots)
                                }
                                GestureLockMode.SETUP_CONFIRM -> {
                                    val first = currentFirstGesture ?: firstGestureLocal
                                    if (first != null && dots == first) {
                                        currentManager.saveGesture(dots)
                                        currentOnUnlocked()
                                    } else {
                                        currentOnModeChange(GestureLockMode.SETUP_FIRST)
                                        firstGestureLocal = null
                                        currentOnFirstGestureChange(null)
                                        currentOnErrorMessageChange(Strings.get(currentContext, "gesture_mismatch"))
                                    }
                                }
                                GestureLockMode.VERIFY -> {
                                    when (currentManager.verifyGesture(dots)) {
                                        GestureVerifyResult.SUCCESS -> {
                                            currentOnUnlocked()
                                        }
                                        GestureVerifyResult.WRONG -> {
                                            currentOnErrorMessageChange(null)
                                            val remaining = GestureLockManager.getAttemptsRemaining()
                                            if (remaining > 0) {
                                                currentOnErrorMessageChange(Strings.get(currentContext, "gesture_wrong_attempts", remaining))
                                            } else {
                                                currentOnErrorMessageChange(Strings.get(currentContext, "gesture_wrong"))
                                            }
                                        }
                                        GestureVerifyResult.LOCKED_OUT -> {
                                            currentOnErrorMessageChange(Strings.get(currentContext, "gesture_locked_out", GestureLockManager.remainingLockoutSeconds.toInt()))
                                        }
                                    }
                                }
                            }
                        },
                        onDragCancel = {
                            currentOnIsDraggingChange(false)
                            currentOnSelectedDotsChange(emptyList())
                        }
                    )
                }
        ) {
            GestureLockCanvas(
                selectedDots = selectedDots,
                isDragging = isDragging,
                displayPosition = displayPosition,
                centers = null
            )
        }

        if (mode == GestureLockMode.VERIFY) {
            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center
            ) {
                TextButton(onClick = { onShowForgotDialogChange(true) }) {
                    Text(
                        text = Strings.get(context, "gesture_forgot_gesture"),
                        color = Slate400,
                        fontSize = 13.sp
                    )
                }
            }
        }

        if (AppBiometricManager.isBiometricEnabled && activity != null && mode == GestureLockMode.VERIFY && !isLockedOut) {
            Spacer(modifier = Modifier.height(8.dp))
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(Color.White)
                    .clickable {
                        if (AppBiometricManager.canAuthenticate(activity)) {
                            AppBiometricManager.authenticate(
                                activity = activity,
                                title = Strings.get(context, "gesture_biometric_title"),
                                subtitle = Strings.get(context, "gesture_biometric_subtitle"),
                                negativeButtonText = Strings.get(context, "action_close"),
                                onSuccess = { onUnlocked() },
                                onError = { err ->
                                    Toast.makeText(context, err, Toast.LENGTH_SHORT).show()
                                },
                                onFailed = {
                                    Toast.makeText(context, Strings.get(context, "gesture_biometric_failed"), Toast.LENGTH_SHORT).show()
                                }
                            )
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Fingerprint,
                    contentDescription = Strings.get(context, "settings_biometric_unlock"),
                    tint = Brand500,
                    modifier = Modifier.size(32.dp)
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = Strings.get(context, "action_use_biometric"),
                fontSize = 12.sp,
                color = Slate400
            )
        }
    }
}

@Composable
private fun ForgotGestureDialog(
    onDismiss: () -> Unit,
    onReset: () -> Unit
) {
    val context = LocalContext.current

    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Filled.Lock,
                contentDescription = null,
                tint = Color(0xFFFF4B4B),
                modifier = Modifier.size(32.dp)
            )
        },
        title = {
            Text(
                text = Strings.get(context, "gesture_forgot_dialog_title"),
                fontWeight = FontWeight.SemiBold
            )
        },
        text = {
            Text(
                text = Strings.get(context, "gesture_forgot_dialog_message"),
                color = Slate600,
                fontSize = 14.sp
            )
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onReset()
                }
            ) {
                Text(
                    text = Strings.get(context, "gesture_forgot_reset"),
                    color = Color(0xFFFF4B4B)
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(Strings.get(context, "action_close"))
            }
        }
    )
}

@Composable
private fun GestureLockCanvas(
    selectedDots: List<Int>,
    isDragging: Boolean,
    displayPosition: Offset,
    @Suppress("UNUSED_PARAMETER") centers: List<Pair<Int, Offset>>?
) {
    val selectedSet = remember(selectedDots) { selectedDots.toSet() }

    Canvas(modifier = Modifier.size(CANVAS_SIZE)) {
        val centerX = size.width / 2f
        val centerY = size.height / 2f
        val spacingPx = with(density) { GRID_SPACING.toPx() }
        val dRadius = with(density) { DOT_RADIUS.toPx() }
        val sRadius = with(density) { DOT_SELECTED_RADIUS.toPx() }
        val strokeWidth = with(density) { 4.dp.toPx() }

        val centers = buildList(capacity = 9) {
            for (row in 0..2) {
                for (col in 0..2) {
                    val index = row * 3 + col
                    val x = centerX + (col - 1) * spacingPx
                    val y = centerY + (row - 1) * spacingPx
                    add(index to Offset(x, y))
                }
            }
        }

        centers.forEach { (index, center) ->
            val isSelected = selectedSet.contains(index)
            drawCircle(
                color = if (isSelected) BrandGreen500 else Slate400.copy(alpha = 0.35f),
                radius = if (isSelected) sRadius else dRadius,
                center = center
            )
            if (!isSelected) {
                drawCircle(
                    color = Slate400.copy(alpha = 0.25f),
                    radius = dRadius * 0.4f,
                    center = center
                )
            }
        }

        for (i in 0 until selectedDots.size - 1) {
            val fromIdx = selectedDots[i]
            val toIdx = selectedDots[i + 1]
            val from = centers[fromIdx].second
            val to = centers[toIdx].second
            drawLine(
                color = BrandGreen500,
                start = from,
                end = to,
                strokeWidth = strokeWidth,
                cap = StrokeCap.Round
            )
        }

        if (isDragging && selectedDots.isNotEmpty() && displayPosition != Offset.Unspecified) {
            val lastCenter = centers[selectedDots.last()].second
            drawLine(
                color = BrandGreen500.copy(alpha = 0.5f),
                start = lastCenter,
                end = displayPosition,
                strokeWidth = strokeWidth,
                cap = StrokeCap.Round
            )
        }
    }
}
