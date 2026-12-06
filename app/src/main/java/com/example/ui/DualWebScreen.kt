package com.example.ui

import android.webkit.WebView
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.ui.components.DedicatedWebPane
import com.example.ui.theme.DividerHighlight
import com.example.ui.theme.PureBlack
import kotlin.math.roundToInt

private enum class ActivePane {
  TOP,
  BOTTOM,
}

@Composable
fun DualWebScreen(viewModel: DualViewViewModel, modifier: Modifier = Modifier) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val haptic = LocalHapticFeedback.current
  val density = LocalDensity.current

  var topWebView by remember { mutableStateOf<WebView?>(null) }
  var bottomWebView by remember { mutableStateOf<WebView?>(null) }
  var lastActivePane by remember { mutableStateOf(ActivePane.TOP) }

  BackHandler {
    val primary = if (lastActivePane == ActivePane.TOP) topWebView else bottomWebView
    val secondary = if (lastActivePane == ActivePane.TOP) bottomWebView else topWebView
    when {
      primary?.canGoBack() == true -> primary.goBack()
      secondary?.canGoBack() == true -> secondary.goBack()
      else -> Unit
    }
  }

  BoxWithConstraints(modifier = modifier.fillMaxSize().background(PureBlack)) {
    val totalHeightDp = maxHeight
    val totalHeightPx = with(density) { totalHeightDp.toPx() }.coerceAtLeast(1f)
    val dividerVisualHeight = 3.dp
    val dividerTouchHeight = 48.dp

    Column(modifier = Modifier.fillMaxSize()) {
      DedicatedWebPane(
        url = uiState.topUrl,
        paneTag = "top",
        onTouched = { lastActivePane = ActivePane.TOP },
        onWebViewCreated = { topWebView = it },
        modifier = Modifier.fillMaxWidth().weight(uiState.topRatio),
      )

      Box(
        modifier =
          Modifier.fillMaxWidth()
            .height(dividerVisualHeight)
            .background(PureBlack)
            .testTag("split_divider_line"),
        contentAlignment = Alignment.Center,
      ) {
        if (uiState.isDraggingDivider) {
          Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(DividerHighlight))
        }
      }

      DedicatedWebPane(
        url = uiState.bottomUrl,
        paneTag = "bottom",
        onTouched = { lastActivePane = ActivePane.BOTTOM },
        onWebViewCreated = { bottomWebView = it },
        modifier = Modifier.fillMaxWidth().weight(1f - uiState.topRatio),
      )
    }

    val dividerCenterY =
      (totalHeightDp - dividerVisualHeight) * uiState.topRatio + (dividerVisualHeight / 2f)
    val touchOffsetY = dividerCenterY - (dividerTouchHeight / 2f)
    val dividerDescription = stringResource(R.string.divider_content_description)

    Box(
      modifier =
        Modifier.offset { IntOffset(0, with(density) { touchOffsetY.roundToPx() }) }
          .fillMaxWidth()
          .height(dividerTouchHeight)
          .semantics { contentDescription = dividerDescription }
          .testTag("split_divider_handle")
          .pointerInput(totalHeightPx) {
            detectVerticalDragGestures(
              onDragStart = {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                viewModel.onDividerDragStart()
              },
              onDragEnd = { viewModel.onDividerDragEnd() },
              onDragCancel = { viewModel.onDividerDragEnd() },
              onVerticalDrag = { change, dragAmount ->
                change.consume()
                viewModel.onDividerDragDelta(dragAmount / totalHeightPx)
              },
            )
          }
          .pointerInput(Unit) {
            detectTapGestures(
              onDoubleTap = {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                viewModel.onResetRatio()
              }
            )
          }
    )

    val topPercent = (uiState.topRatio * 100f).roundToInt()
    val bottomPercent = 100 - topPercent
    val badgeOffsetY = (dividerCenterY - 40.dp).coerceAtLeast(16.dp)

    AnimatedVisibility(
      visible = uiState.isDraggingDivider,
      enter = fadeIn(),
      exit = fadeOut(),
      modifier =
        Modifier.align(Alignment.TopCenter).offset {
          IntOffset(0, with(density) { badgeOffsetY.roundToPx() })
        },
    ) {
      Surface(
        shape = RoundedCornerShape(999.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.92f),
        tonalElevation = 4.dp,
      ) {
        Text(
          text = stringResource(R.string.split_ratio_label, topPercent, bottomPercent),
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurface,
          modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
        )
      }
    }
  }
}
