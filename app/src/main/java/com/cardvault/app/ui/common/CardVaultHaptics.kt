package com.cardvault.app.ui.common

import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType

enum class CardVaultHaptic {
    LongPress,
    Selection,
    Reveal,
    Copy,
    Success,
    Destructive
}

fun performCardVaultHaptic(
    hapticFeedback: HapticFeedback,
    hapticType: CardVaultHaptic,
    enabled: Boolean
) {
    if (!enabled) return
    runCatching {
        when (hapticType) {
            CardVaultHaptic.LongPress -> hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
            CardVaultHaptic.Selection -> hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            CardVaultHaptic.Reveal -> hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            CardVaultHaptic.Copy -> hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
            CardVaultHaptic.Success -> hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
            CardVaultHaptic.Destructive -> hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
        }
    }
}
