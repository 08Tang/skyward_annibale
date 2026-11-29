package com.tkexig.skyward.ui.component.miuix.modifier

import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll

/**
 * 不让横向滚动传给外层。
 *
 * 上一版在指针层消费拖拽，滑块还是拖不动——因为翻页不是从指针事件来的。
 * 主题把 `pagerInterceptionMode` 设成 `CrossAxisInterceptor` 后，
 * `MainActivity` 把 pager 的 `pageNestedScrollConnection` 换成了
 * `PagerGestureNestedScrollConnection`，它读的是**嵌套滚动**这条通道：
 * 滑块拖一下，位移作为横向滚动上报给父级，pager 就翻页了。
 *
 * 所以要在嵌套滚动这一层截住：横向的偏移全部吃掉，纵向原样放过，这样
 * 这一页里上下滚动照旧，而左右拖只在滑块内部生效。
 *
 * 只挂在滑块上，不挂整页：整页截了的话，从空白处左右划也翻不了页。
 */
fun Modifier.blockHorizontalNestedScroll(): Modifier = nestedScroll(object : NestedScrollConnection {
    override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset =
        if (available.x != 0f) Offset(available.x, 0f) else Offset.Zero

    override fun onPostScroll(
        consumed: Offset,
        available: Offset,
        source: NestedScrollSource,
    ): Offset = if (available.x != 0f) Offset(available.x, 0f) else Offset.Zero
})
