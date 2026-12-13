package com.bhakti.app.core.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.bhakti.app.data.model.Deity

/**
 * Three overlapping deity portraits fanned out like cards - the same motif
 * as the Play Store feature graphic. Uses bundled art so it shows instantly.
 */
@Composable
fun DeityFan(
    modifier: Modifier = Modifier,
    deities: List<Deity> = listOf(Deity.KRISHNA, Deity.GANESH, Deity.SHIVA),
    cardWidth: Dp = 112.dp,
    borderColor: Color = Color(0xFFFFB870)
) {
    val cardHeight = cardWidth * 1.4f
    val spread = cardWidth * 0.62f
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        // Draw the side cards first so the middle one sits on top.
        listOf(0 to -1, 2 to 1, 1 to 0).forEach { (index, side) ->
            val deity = deities.getOrNull(index) ?: return@forEach
            val shape = RoundedCornerShape(18.dp)
            Image(
                painter = painterResource(imageFor(deity)),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                alignment = Alignment.TopCenter,
                modifier = Modifier
                    .offset(x = spread * side, y = if (side == 0) 0.dp else 14.dp)
                    .rotate(8f * side)
                    .size(width = cardWidth, height = cardHeight)
                    .shadow(if (side == 0) 18.dp else 10.dp, shape)
                    .clip(shape)
                    .border(3.dp, borderColor, shape)
            )
        }
    }
}
