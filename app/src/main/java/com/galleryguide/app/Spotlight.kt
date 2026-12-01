package com.galleryguide.app

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.dp

/** 연습 화면에서 지금 눌러야 할 단추들의 위치 */
class Spots {
    val areas = mutableStateMapOf<Any, Rect>()
}

val LocalSpots = compositionLocalOf<Spots?> { null }

/** [active]이면 이 단추를 눌러야 할 단추로 알립니다. */
fun Modifier.spot(active: Boolean): Modifier = if (!active) this else composed {
    val spots = LocalSpots.current
    val key = remember { Any() }
    DisposableEffect(spots) { onDispose { spots?.areas?.remove(key) } }
    onGloballyPositioned { spots?.areas?.set(key, it.boundsInRoot()) }
}

/**
 * 눌러야 할 단추에 빨간 테두리를 두르고, [black]이면 나머지를 까맣게 덮습니다.
 * 눌러야 할 단추가 없으면 아무것도 그리지 않습니다. 터치는 아래 화면으로 전달됩니다.
 */
@Composable
fun SpotlightLayer(spots: Spots, modifier: Modifier, black: Boolean = true) {
    var origin by remember { mutableStateOf(Offset.Zero) }
    Canvas(modifier.onGloballyPositioned { origin = it.positionInRoot() }) {
        if (spots.areas.isEmpty()) return@Canvas
        val radius = CornerRadius(14.dp.toPx())
        val holes = spots.areas.values.map { it.translate(-origin) }
        var shade = Path().apply { addRect(Rect(Offset.Zero, size)) }
        holes.forEach { hole ->
            val cut = Path().apply { addRoundRect(RoundRect(hole, radius)) }
            shade = Path.combine(PathOperation.Difference, shade, cut)
        }
        if (black) drawPath(shade, Color(0xE6000000))
        holes.forEach { hole ->
            drawRoundRect(Red, hole.topLeft, hole.size, radius, style = Stroke(5.dp.toPx()))
        }
    }
}
