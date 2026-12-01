package com.cak3d.biscuitmesh.ui

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * The dashboard's page selector, generalised. The SELECTED option shows as a full
 * monospace pill-label while the others are small tappable dots; a dot smoothly expands
 * into its label when picked (and the old label collapses back to a dot). Lifted verbatim
 * from [DashboardScreen]'s pager indicator so the exact feel can be reused for any small
 * set of mutually-exclusive options.
 *
 * @param labels   the option labels, left to right
 * @param selected index of the currently-selected option
 * @param accent   colour of the selected label (the dashboard passes `colorScheme.primary`)
 * @param onSelect called with the tapped option's index
 */
@Composable
fun DotTabs(
    labels: List<String>,
    selected: Int,
    accent: Color,
    modifier: Modifier = Modifier,
    onSelect: (Int) -> Unit,
) {
    Row(
        modifier,
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        labels.forEachIndexed { i, label ->
            Box(
                Modifier
                    .clip(CircleShape)
                    .clickable { onSelect(i) }
                    .animateContentSize(),
                contentAlignment = Alignment.Center,
            ) {
                if (i == selected) {
                    Text(
                        label,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.5.sp,
                        color = accent,
                        modifier = Modifier.padding(horizontal = 6.dp),
                    )
                } else {
                    Box(
                        Modifier
                            .padding(horizontal = 4.dp)
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.25f)),
                    )
                }
            }
        }
    }
}
