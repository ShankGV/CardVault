package com.cardvault.app.ui.common

import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalHapticFeedback
import kotlinx.coroutines.delay

class TypewriterEasterEggState(
    val isActive: Boolean,
    val displayedText: String,
    val opacityAlpha: Float,
    val trigger: () -> Unit
)

@Composable
fun rememberTypewriterEasterEgg(hapticsEnabled: Boolean): TypewriterEasterEggState {
    val haptic = LocalHapticFeedback.current
    var isEasterEggActive by remember { mutableStateOf(false) }
    var visibleCharCount by remember { mutableIntStateOf(0) }
    var opacityAlpha by remember { mutableFloatStateOf(1f) }

    val fullText = "Developed with ♥ by Shank"

    LaunchedEffect(isEasterEggActive) {
        if (isEasterEggActive) {
            opacityAlpha = 1f
            for (i in 1..fullText.length) {
                visibleCharCount = i
                delay(50)
            }
            delay(1800)
            val fadeSteps = 10
            for (f in fadeSteps downTo 0) {
                opacityAlpha = f / fadeSteps.toFloat()
                delay(40)
            }
            isEasterEggActive = false
            visibleCharCount = 0
        }
    }

    val trigger = {
        if (!isEasterEggActive) {
            performCardVaultHaptic(haptic, CardVaultHaptic.LongPress, hapticsEnabled)
            isEasterEggActive = true
        }
    }

    return remember(isEasterEggActive, visibleCharCount, opacityAlpha) {
        TypewriterEasterEggState(
            isActive = isEasterEggActive && visibleCharCount > 0,
            displayedText = fullText.take(visibleCharCount),
            opacityAlpha = opacityAlpha,
            trigger = trigger
        )
    }
}
