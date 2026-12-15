package com.kanishk.splits.ui.components

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.kanishk.splits.data.isComposeWeb

/**
 * Bottom padding for screens with a fixed bottom bar and keyboard-aware fields.
 *
 * On the web, [WindowInsets.ime] can report garbage values on iOS Safari and blow past Skia's
 * 16777215px limit. The navigation bar inset is enough to clear the home indicator.
 */
@Composable
fun Modifier.keyboardAndNavigationPadding(): Modifier =
    if (isComposeWeb) {
        navigationBarsPadding()
    } else {
        windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime))
    }