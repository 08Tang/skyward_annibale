package com.tkexig.skyward.ui.component.miuix.modifier

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChangeIgnoreConsumed
import androidx.compose.ui.util.fastFirstOrNull

/**
 * 让这一块自己吃掉横向拖拽，不让外层的翻页把它抢走。
 *
 * 为什么需要：主题里的 `pagerInterceptionMode` 设成 `CrossAxisInterceptor`
 * 之后，`MainActivity` 把 pager 的 `pageNestedScrollConnection` 换成了
 * `PagerGestureNestedScrollConnection`，它会把页面里任何横向拖拽都当成翻页。
 * 滑块用的正是横向拖拽，于是拖不动——手一按上去，事件就归翻页了。
 *
 * 为什么在 [PointerEventPass.Main] 消费：嵌套滚动在 Main 阶段由子向父传，
 * 子节点先消费就能赢过 pager；换成 Initial（父到子）反而会先被 pager 拿走。
 *
 * 只吃横向、且超过触摸阈值的移动：竖直滚动照旧交给外层，轻点也不会被当成
 * 拖拽，滑块的点击仍然有效。
 */
fun Modifier.consumeHorizontalDrags(): Modifier = pointerInput(Unit) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Main)
        // 阈值按系统给的触摸坡度算：手指没真的移动之前不抢，否则轻点也会
        // 被当作拖拽，滑块的点击就没了。
        val slop = viewConfiguration.touchSlop
        var total = Offset.Zero
        var claimed = false
        while (true) {
            val event = awaitPointerEvent(PointerEventPass.Main)
            val change = event.changes.fastFirstOrNull { it.id == down.id } ?: break
            if (!change.pressed) break
            val delta = change.positionChangeIgnoreConsumed()
            total += delta
            if (!claimed && kotlin.math.abs(total.x) > slop &&
                kotlin.math.abs(total.x) > kotlin.math.abs(total.y)
            ) {
                claimed = true
            }
            if (claimed) {
                // 消费掉，pager 的嵌套滚动就看不到这次移动了。
                change.consume()
            }
        }
    }
}
