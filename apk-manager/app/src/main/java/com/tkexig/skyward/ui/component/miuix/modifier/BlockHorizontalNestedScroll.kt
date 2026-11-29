package com.tkexig.skyward.ui.component.miuix.modifier

import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll

/**
 * 让这一块自己收下横向滚动，不往外交。
 *
 * 主题把 `pagerInterceptionMode` 设成 `CrossAxisInterceptor` 之后，
 * `MainActivity` 给 pager 换上了 `PagerGestureNestedScrollConnection`，它读
 * 的是嵌套滚动：滑块一拖，横向位移作为滚动上报给父级，pager 就翻页，滑块
 * 自己反而没动。指针层怎么消费都没用——那条路根本没被走到。
 *
 * 所以在这里截住：横向的偏移算作已消费，纵向原样放过。只挂在滑块上，不挂
 * 整页，否则从空白处左右划也翻不了页。
 */
fun Modifier.blockHorizontalNestedScroll(): Modifier = nestedScroll(
    object : NestedScrollConnection {
        override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset =
            if (available.x != 0f) Offset(available.x, 0f) else Offset.Zero

        override fun onPostScroll(
            consumed: Offset,
            available: Offset,
            source: NestedScrollSource,
        ): Offset = if (available.x != 0f) Offset(available.x, 0f) else Offset.Zero
    },
)
