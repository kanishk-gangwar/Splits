package com.kanishk.splits.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import kotlinx.coroutines.flow.Flow

/**
 * Collects [Flow] updates for UI state.
 *
 * On Android and iOS this respects lifecycle (no work while the app is in the background). On
 * the web, Safari does not wire [androidx.lifecycle.compose.collectAsStateWithLifecycle] the
 * same way — flows often never emit and lists look empty until you navigate away and back.
 */
@Composable
expect fun <T> Flow<T>.collectAsStateInApp(initial: T): State<T>