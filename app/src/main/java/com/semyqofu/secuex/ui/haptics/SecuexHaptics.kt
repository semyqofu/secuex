package com.semyqofu.secuex.ui.haptics

import android.content.Context
import android.media.AudioAttributes
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import com.semyqofu.secuex.matrix.MAX_SCROLL_HAPTIC_STEP_DP
import com.semyqofu.secuex.matrix.MIN_SCROLL_HAPTIC_STEP_DP
import kotlin.math.abs

enum class HapticStrength(val scale: Float) {
    SUBTLE(0.60f),
    BALANCED(0.82f),
    CRISP(1.0f)
}

@Immutable
class SecuexHaptics(
    private val vibrator: Vibrator?,
    private val hostView: View?,
    val enabled: Boolean,
    val strength: HapticStrength
) {
    val hasHardwareVibrator: Boolean = vibrator?.hasVibrator() == true

    private val supportsCompositionApi: Boolean =
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && hasHardwareVibrator

    private val hasClickPrimitive: Boolean =
        supportsPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK)

    private val hasTickPrimitive: Boolean =
        supportsPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK)

    private val hasLowTickPrimitive: Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            supportsPrimitive(VibrationEffect.Composition.PRIMITIVE_LOW_TICK)
        } else {
            false
        }

    private val hasThudPrimitive: Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            supportsPrimitive(VibrationEffect.Composition.PRIMITIVE_THUD)
        } else {
            false
        }

    private val hasQuickRisePrimitive: Boolean =
        supportsPrimitive(VibrationEffect.Composition.PRIMITIVE_QUICK_RISE)

    val supportsRichPrimitives: Boolean = hasClickPrimitive && hasTickPrimitive

    val supportsAmplitudeControl: Boolean =
        hasHardwareVibrator && vibrator?.hasAmplitudeControl() == true

    val supportsHardwarePredefined: Boolean =
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && hasHardwareVibrator && (
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE ||
                supportsEffect(VibrationEffect.EFFECT_TICK)
            )

    private var lastPlayedAtMs: Long = 0L
    private val previewHandler = Handler(Looper.getMainLooper())
    private val previewToken = Any()

    private fun supportsEffect(effectId: Int): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return false
        val v = vibrator ?: return false
        if (!v.hasVibrator()) return false
        return runCatching {
            v.areEffectsSupported(effectId).firstOrNull() == Vibrator.VIBRATION_EFFECT_SUPPORT_YES
        }.getOrDefault(false)
    }

    private fun supportsPrimitive(primitiveId: Int): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return false
        val v = vibrator ?: return false
        if (!v.hasVibrator()) return false
        return runCatching { v.areAllPrimitivesSupported(primitiveId) }.getOrDefault(false)
    }

    /** Ultra-light detent for category pills, filter chips, switches, and quick toggles. */
    fun tick(forcePlay: Boolean = false) = play(forcePlay = forcePlay, minGapMs = 18L) { scale ->
        when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && hasLowTickPrimitive -> {
                VibrationEffect.startComposition()
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_LOW_TICK, (0.68f * scale).clamp())
                    .compose()
            }
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && hasTickPrimitive -> {
                VibrationEffect.startComposition()
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, (0.58f * scale).clamp())
                    .compose()
            }
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q -> {
                VibrationEffect.createPredefined(VibrationEffect.EFFECT_TICK)
            }
            else -> fallbackViewTick()
        }
    }

    /** Crisp, actively-braked micro-detent for chat scroll and fling deceleration. */
    fun scrollTick(velocityFactor: Float = 0.5f, forcePlay: Boolean = false) {
        if (!forcePlay && !enabled) return
        val v = vibrator ?: return
        if (!v.hasVibrator()) return

        val minGapMs = when (strength) {
            HapticStrength.SUBTLE -> 88L
            HapticStrength.BALANCED -> 74L
            HapticStrength.CRISP -> 68L
        }
        val now = SystemClock.elapsedRealtime()
        if (!forcePlay && now - lastPlayedAtMs < minGapMs) return
        lastPlayedAtMs = now

        val vel = velocityFactor.coerceIn(0f, 1f)
        when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && hasLowTickPrimitive -> {
                val amp = (0.28f + 0.36f * vel) * strength.scale
                val effect = VibrationEffect.startComposition()
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_LOW_TICK, amp.clamp())
                    .compose()
                vibrateWithTouchAttrs(v, effect)
            }
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && hasTickPrimitive -> {
                val amp = (0.24f + 0.34f * vel) * strength.scale
                val effect = VibrationEffect.startComposition()
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, amp.clamp())
                    .compose()
                vibrateWithTouchAttrs(v, effect)
            }
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE -> {
                // On Sony Xperia 5 IV (API 34, mSupportedBraking=[]), raw createOneShot rattles.
                // SEGMENT_FREQUENT_TICK routes to Sony's hardware-baked TEXTURE_TICK envelope,
                // and CRISP upgrades to hardware-baked EFFECT_TICK.
                if (strength == HapticStrength.CRISP) {
                    vibrateWithTouchAttrs(v, VibrationEffect.createPredefined(VibrationEffect.EFFECT_TICK))
                } else {
                    val fired = hostView?.performHapticFeedback(HapticFeedbackConstants.SEGMENT_FREQUENT_TICK) == true
                    if (!fired) {
                        vibrateWithTouchAttrs(v, VibrationEffect.createPredefined(VibrationEffect.EFFECT_TICK))
                    }
                }
            }
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q -> {
                vibrateWithTouchAttrs(v, VibrationEffect.createPredefined(VibrationEffect.EFFECT_TICK))
            }
            else -> fallbackViewTick()
        }
    }

    /** Decelerating sequence of discrete, hardware-braked ticks to preview chat scroll feel. */
    fun scrollDecelPreview(forcePlay: Boolean = true) {
        if (!forcePlay && !enabled) return
        val v = vibrator ?: return
        if (!v.hasVibrator()) return
        previewHandler.removeCallbacksAndMessages(previewToken)

        val primitive = when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && hasLowTickPrimitive ->
                VibrationEffect.Composition.PRIMITIVE_LOW_TICK
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && hasTickPrimitive ->
                VibrationEffect.Composition.PRIMITIVE_TICK
            else -> null
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && primitive != null) {
            val scale = strength.scale
            val effect = VibrationEffect.startComposition()
                .addPrimitive(primitive, (0.70f * scale).clamp(), 0)
                .addPrimitive(primitive, (0.58f * scale).clamp(), 72)
                .addPrimitive(primitive, (0.46f * scale).clamp(), 108)
                .addPrimitive(primitive, (0.34f * scale).clamp(), 160)
                .addPrimitive(primitive, (0.24f * scale).clamp(), 230)
                .compose()
            vibrateWithTouchAttrs(v, effect)
            return
        }

        // Fire spaced hardware-baked TEXTURE_TICK / EFFECT_TICK pulses so each detent fully settles
        val offsetsMs = longArrayOf(0L, 84L, 206L, 386L, 646L)
        offsetsMs.forEachIndexed { idx, delayMs ->
            val vel = (1f - idx * 0.22f).coerceIn(0.1f, 1f)
            if (delayMs == 0L) {
                scrollTick(velocityFactor = vel, forcePlay = true)
            } else {
                previewHandler.postAtTime(
                    { scrollTick(velocityFactor = vel, forcePlay = true) },
                    previewToken,
                    SystemClock.uptimeMillis() + delayMs
                )
            }
        }
    }

    /** Crisp mechanical tap for primary actions, opening rooms, and saving dialogs. */
    fun click(forcePlay: Boolean = false, overrideStrength: HapticStrength? = null) =
        play(forcePlay = forcePlay, minGapMs = 20L, overrideStrength = overrideStrength) { scale ->
            when {
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && hasClickPrimitive -> {
                    VibrationEffect.startComposition()
                        .addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, (0.72f * scale).clamp())
                        .compose()
                }
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q -> {
                    VibrationEffect.createPredefined(VibrationEffect.EFFECT_CLICK)
                }
                else -> fallbackViewClick()
            }
        }

    /** Subtle upward pop when dispatching a message. */
    fun messageSent(forcePlay: Boolean = false) = play(forcePlay = forcePlay, minGapMs = 30L) { scale ->
        when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && hasQuickRisePrimitive && hasClickPrimitive -> {
                VibrationEffect.startComposition()
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_QUICK_RISE, (0.34f * scale).clamp())
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, (0.68f * scale).clamp(), 14)
                    .compose()
            }
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && hasClickPrimitive -> {
                VibrationEffect.startComposition()
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, (0.75f * scale).clamp())
                    .compose()
            }
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q -> {
                VibrationEffect.createPredefined(VibrationEffect.EFFECT_CLICK)
            }
            else -> fallbackViewClick()
        }
    }

    /** Crisp latch snap when crossing the swipe-to-reply threshold. */
    fun swipeLatch(forcePlay: Boolean = false) = play(forcePlay = forcePlay, minGapMs = 35L) { scale ->
        when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && hasThudPrimitive && hasTickPrimitive -> {
                VibrationEffect.startComposition()
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_THUD, (0.58f * scale).clamp())
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, (0.80f * scale).clamp(), 10)
                    .compose()
            }
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && hasClickPrimitive -> {
                VibrationEffect.startComposition()
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, (0.88f * scale).clamp())
                    .compose()
            }
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q -> {
                VibrationEffect.createPredefined(VibrationEffect.EFFECT_HEAVY_CLICK)
            }
            else -> fallbackViewLongPress()
        }
    }

    /** Distinct deep pop when long-pressing a message to open the action sheet. */
    fun longPress(forcePlay: Boolean = false) = play(forcePlay = forcePlay, minGapMs = 35L) { scale ->
        when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && hasThudPrimitive && hasClickPrimitive -> {
                VibrationEffect.startComposition()
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_THUD, (0.64f * scale).clamp())
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, (0.74f * scale).clamp(), 14)
                    .compose()
            }
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && hasClickPrimitive -> {
                VibrationEffect.startComposition()
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, (0.86f * scale).clamp())
                    .compose()
            }
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q -> {
                VibrationEffect.createPredefined(VibrationEffect.EFFECT_HEAVY_CLICK)
            }
            else -> fallbackViewLongPress()
        }
    }

    /** Elastic micro-rise when opening the M3E attach dock. */
    fun attachToggle(opening: Boolean, forcePlay: Boolean = false) = play(forcePlay = forcePlay, minGapMs = 24L) { scale ->
        when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && opening && hasQuickRisePrimitive && hasTickPrimitive -> {
                VibrationEffect.startComposition()
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_QUICK_RISE, (0.36f * scale).clamp())
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, (0.58f * scale).clamp(), 14)
                    .compose()
            }
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && hasTickPrimitive -> {
                VibrationEffect.startComposition()
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, (0.48f * scale).clamp())
                    .compose()
            }
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q -> {
                VibrationEffect.createPredefined(VibrationEffect.EFFECT_TICK)
            }
            else -> fallbackViewTick()
        }
    }

    /** Crisp single pulse (or well-spaced dual primitive) for toggling reactions. */
    fun reaction(forcePlay: Boolean = false) = play(forcePlay = forcePlay, minGapMs = 45L) { scale ->
        when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && hasTickPrimitive && hasClickPrimitive -> {
                VibrationEffect.startComposition()
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, (0.50f * scale).clamp())
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, (0.66f * scale).clamp(), 48)
                    .compose()
            }
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q -> {
                // Single crisp click avoids muddy buzz from EFFECT_DOUBLE_CLICK on non-braking LRAs (e.g. Xperia 5 IV)
                VibrationEffect.createPredefined(VibrationEffect.EFFECT_CLICK)
            }
            else -> fallbackViewClick()
        }
    }

    /** Confident double click for confirmations (save folder, rename chat, key upload). */
    fun confirm(forcePlay: Boolean = false) = play(forcePlay = forcePlay, minGapMs = 30L) { scale ->
        when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && hasClickPrimitive -> {
                VibrationEffect.startComposition()
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, (0.58f * scale).clamp())
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, (0.86f * scale).clamp(), 48)
                    .compose()
            }
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q -> {
                VibrationEffect.createPredefined(VibrationEffect.EFFECT_DOUBLE_CLICK)
            }
            else -> fallbackViewClick()
        }
    }

    /** Crisp triple tick pattern for warnings / errors. */
    fun error(forcePlay: Boolean = false) = play(forcePlay = forcePlay, minGapMs = 45L) { scale ->
        when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && hasTickPrimitive -> {
                VibrationEffect.startComposition()
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, (0.78f * scale).clamp())
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, (0.62f * scale).clamp(), 36)
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, (0.44f * scale).clamp(), 36)
                    .compose()
            }
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q -> {
                VibrationEffect.createPredefined(VibrationEffect.EFFECT_DOUBLE_CLICK)
            }
            else -> fallbackViewLongPress()
        }
    }

    private fun vibrateWithTouchAttrs(v: Vibrator, effect: VibrationEffect) {
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val attrs = VibrationAttributes.Builder()
                    .setUsage(VibrationAttributes.USAGE_TOUCH)
                    .build()
                v.vibrate(effect, attrs)
            } else {
                @Suppress("DEPRECATION")
                val audioAttrs = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
                @Suppress("DEPRECATION")
                v.vibrate(effect, audioAttrs)
            }
        }
    }

    private inline fun play(
        forcePlay: Boolean,
        minGapMs: Long,
        overrideStrength: HapticStrength? = null,
        buildEffect: (Float) -> VibrationEffect?
    ) {
        if (!forcePlay && !enabled) return
        val v = vibrator ?: return
        if (!v.hasVibrator()) return
        val now = SystemClock.elapsedRealtime()
        if (!forcePlay && now - lastPlayedAtMs < minGapMs) return
        lastPlayedAtMs = now

        val activeScale = (overrideStrength ?: strength).scale
        val effect = runCatching { buildEffect(activeScale) }.getOrNull() ?: return
        vibrateWithTouchAttrs(v, effect)
    }

    private fun fallbackViewTick(): VibrationEffect? {
        hostView?.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
        return null
    }

    private fun fallbackViewClick(): VibrationEffect? {
        hostView?.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
        return null
    }

    private fun fallbackViewLongPress(): VibrationEffect? {
        hostView?.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
        return null
    }

    private fun Float.clamp(): Float = coerceIn(0.1f, 1.0f)

    companion object {
        val Disabled = SecuexHaptics(
            vibrator = null,
            hostView = null,
            enabled = false,
            strength = HapticStrength.BALANCED
        )

        fun resolveVibrator(context: Context): Vibrator? {
            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                manager?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
        }
    }
}

val LocalSecuexHaptics = staticCompositionLocalOf { SecuexHaptics.Disabled }

@Composable
fun rememberSecuexHaptics(
    enabled: Boolean,
    strength: HapticStrength
): SecuexHaptics {
    val context = LocalContext.current
    val view = LocalView.current
    val vibrator = remember(context) { SecuexHaptics.resolveVibrator(context) }
    return remember(vibrator, view, enabled, strength) {
        SecuexHaptics(
            vibrator = vibrator,
            hostView = view,
            enabled = enabled,
            strength = strength
        )
    }
}

@Composable
fun rememberScrollHapticConnection(
    enabled: Boolean,
    stepDp: Int
): NestedScrollConnection {
    val haptics = LocalSecuexHaptics.current
    val density = LocalDensity.current
    val clampedStepDp = stepDp.coerceIn(MIN_SCROLL_HAPTIC_STEP_DP, MAX_SCROLL_HAPTIC_STEP_DP)
    val scrollDetentStepPx = with(density) { clampedStepDp.dp.toPx() }
    return remember(haptics, enabled, scrollDetentStepPx) {
        object : NestedScrollConnection {
            private var accumulatedPx = 0f
            private var lastDirection = 0f
            private var lastFrameMs = 0L
            private var userInitiatedScroll = false

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                if (!enabled || !haptics.enabled) return Offset.Zero
                val dy = consumed.y
                if (abs(dy) < 0.5f) return Offset.Zero

                if (source == NestedScrollSource.UserInput) {
                    userInitiatedScroll = true
                } else if (!userInitiatedScroll) {
                    return Offset.Zero
                }

                val dir = if (dy > 0f) 1f else -1f
                if (lastDirection != 0f && dir != lastDirection) {
                    accumulatedPx = 0f
                }
                lastDirection = dir

                val nowMs = SystemClock.elapsedRealtime()
                val dtMs = (nowMs - lastFrameMs).coerceIn(8L, 120L)
                lastFrameMs = nowMs

                // Velocity-coupled amplitude; position-based step naturally slows ticks as fling decelerates
                val speedPxPerSec = abs(dy) / (dtMs / 1000f)
                val velocityFactor = ((speedPxPerSec - 220f) / 3_600f).coerceIn(0f, 1f)

                accumulatedPx += abs(dy)
                if (accumulatedPx >= scrollDetentStepPx) {
                    accumulatedPx %= scrollDetentStepPx
                    haptics.scrollTick(velocityFactor = velocityFactor)
                }
                return Offset.Zero
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                accumulatedPx = 0f
                lastDirection = 0f
                lastFrameMs = 0L
                userInitiatedScroll = false
                return Velocity.Zero
            }
        }
    }
}
