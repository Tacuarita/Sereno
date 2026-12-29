package com.tacuarita.sereno.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tacuarita.sereno.R

@Composable
fun AppNotificationBadge(
  count: Int,
  showCount: Boolean,
  modifier: Modifier = Modifier,
) {
  // Retain the last positive count while the badge animates out so it never flashes "0".
  var lastVisibleCount by remember { mutableIntStateOf(count.coerceAtLeast(1)) }
  if (count > 0) {
    lastVisibleCount = count
  }

  AnimatedVisibility(
    visible = count > 0,
    enter = fadeIn() + scaleIn(initialScale = 0.6f),
    exit = fadeOut() + scaleOut(targetScale = 0.6f),
    modifier = modifier,
  ) {
    val displayCount = if (count > 0) count else lastVisibleCount
    val cdText = stringResource(R.string.cd_unread_notifications, displayCount)

    if (showCount) {
      val label = if (displayCount > 99) "99+" else displayCount.toString()
      Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.primary,
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.background),
        modifier = Modifier
          .height(19.dp)
          .widthIn(min = 19.dp)
          .semantics { contentDescription = cdText },
      ) {
        Box(
          contentAlignment = Alignment.Center,
          modifier = Modifier.padding(horizontal = if (label.length > 1) 4.dp else 0.dp),
        ) {
          Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
              fontSize = 10.sp,
              lineHeight = 11.sp,
              fontWeight = FontWeight.Bold,
              letterSpacing = (-0.2).sp,
            ),
            color = MaterialTheme.colorScheme.onPrimary,
            maxLines = 1,
            textAlign = TextAlign.Center,
          )
        }
      }
    } else {
      Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.primary,
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.background),
        modifier = Modifier
          .size(10.dp)
          .semantics { contentDescription = cdText },
      ) {}
    }
  }
}
