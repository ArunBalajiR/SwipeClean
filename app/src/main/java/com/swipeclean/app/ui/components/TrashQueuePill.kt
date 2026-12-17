package com.swipeclean.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.swipeclean.app.ui.theme.SwipeColors
import com.swipeclean.app.util.FormatUtils

@Composable
fun TrashQueuePill(
    count: Int,
    totalBytes: Long,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val hasItems = count > 0
    val containerColor by animateColorAsState(
        targetValue = if (hasItems) SwipeColors.TrashRed.copy(alpha = 0.18f) else SwipeColors.SurfaceElevated,
        label = "trashPillBg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (hasItems) SwipeColors.TrashRed.copy(alpha = 0.65f) else SwipeColors.Border,
        label = "trashPillBorder"
    )
    val contentColor: Color = if (hasItems) Color(0xFFFCA5A5) else SwipeColors.TextSecondary

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(999.dp),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        tonalElevation = 4.dp,
        shadowElevation = if (hasItems) 6.dp else 0.dp,
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.DeleteOutline,
                contentDescription = "Trash Queue",
                tint = if (hasItems) SwipeColors.TrashRed else SwipeColors.TextSecondary,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            val label = if (count == 1) "1 item" else "$count items"
            Text(
                text = "Trash Queue ($label • ${FormatUtils.formatBytes(totalBytes)})",
                color = contentColor,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
        }
    }
}
