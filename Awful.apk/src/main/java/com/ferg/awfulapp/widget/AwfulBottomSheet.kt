package com.ferg.awfulapp.widget

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.material.ModalBottomSheetLayout
import androidx.compose.material.ModalBottomSheetValue
import androidx.compose.material.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.ferg.awfulapp.provider.ColorProvider
import kotlinx.coroutines.flow.distinctUntilChanged

@Composable
fun AwfulBottomSheet(
    visible: Boolean,
    onDismiss: () -> Unit,
    sheetContent: @Composable ColumnScope.() -> Unit,
    modifier: Modifier = Modifier,
    backgroundColor: Color = Color(ColorProvider.BACKGROUND.color),
    content: @Composable () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(
        initialValue = ModalBottomSheetValue.Hidden,
        skipHalfExpanded = true
    )
    val currentVisible by rememberUpdatedState(visible)
    val currentOnDismiss by rememberUpdatedState(onDismiss)
    var hasBeenShown by remember { mutableStateOf(false) }
    var dismissalReported by remember { mutableStateOf(false) }
    var programmaticHidePending by remember { mutableStateOf(false) }
    var openingPending by remember { mutableStateOf(false) }

    LaunchedEffect(visible) {
        if (visible) {
            dismissalReported = false
            openingPending = true
            sheetState.show()
        } else {
            openingPending = false
            programmaticHidePending = true
            sheetState.hide()
        }
    }

    LaunchedEffect(sheetState) {
        snapshotFlow { sheetState.currentValue to sheetState.targetValue }
            .distinctUntilChanged()
            .collect { (currentValue, targetValue) ->
                if (targetValue != ModalBottomSheetValue.Hidden) {
                    hasBeenShown = true
                    openingPending = false
                    programmaticHidePending = false
                } else if (currentValue == ModalBottomSheetValue.Hidden) {
                    when {
                        openingPending -> Unit
                        programmaticHidePending -> programmaticHidePending = false
                        hasBeenShown && currentVisible && !dismissalReported -> {
                            dismissalReported = true
                            currentOnDismiss()
                        }
                    }
                }
            }
    }

    ModalBottomSheetLayout(
        modifier = modifier,
        sheetState = sheetState,
        sheetBackgroundColor = backgroundColor,
        sheetContent = sheetContent,
        content = content
    )
}
