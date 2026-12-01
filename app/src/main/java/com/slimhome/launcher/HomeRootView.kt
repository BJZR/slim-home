package com.slimhome.launcher

import android.content.Context
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import android.widget.FrameLayout
import kotlin.math.hypot

/**
 * Root que detecta gestos ANTES de que los RecyclerViews consuman el toque.
 * No intercepta el evento: los clics normales siguen funcionando.
 */
class HomeRootView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : FrameLayout(context, attrs) {

    var onSwipe: ((dx: Float, dy: Float) -> Unit)? = null
    var onDoubleTapEmpty: (() -> Unit)? = null
    var gesturesEnabled: Boolean = true

    private var downX = 0f
    private var downY = 0f
    private var downAt = 0L
    private var lastTapAt = 0L

    override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
        when (ev.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downX = ev.x
                downY = ev.y
                downAt = System.currentTimeMillis()
            }

            MotionEvent.ACTION_UP -> {
                val dx = ev.x - downX
                val dy = ev.y - downY
                val elapsed = System.currentTimeMillis() - downAt
                val distance = hypot(dx, dy)

                val child = childUnder(ev.x, ev.y)
                val fromDragArea = isInside(R.id.favoritesGrid, child) ||
                    isInside(R.id.dock, child)

                if (gesturesEnabled && !fromDragArea && elapsed < 900 && distance > 110f) {
                    onSwipe?.invoke(dx, dy)
                } else if (gesturesEnabled && !fromDragArea && distance < 24f && isEmptyTarget(child)) {
                    val now = System.currentTimeMillis()
                    if (now - lastTapAt < 320L) {
                        onDoubleTapEmpty?.invoke()
                        lastTapAt = 0L
                    } else {
                        lastTapAt = now
                    }
                }
            }
        }
        return super.dispatchTouchEvent(ev)
    }

    private fun isEmptyTarget(target: Any?): Boolean {
        if (target !is View) return false
        return target === this ||
            target.id == R.id.homeView ||
            target.id == R.id.favoritesGrid ||
            target.id == R.id.drawerView ||
            target.id == R.id.drawerList
    }

    private fun childUnder(x: Float, y: Float): View? {
        for (i in childCount - 1 downTo 0) {
            val child = getChildAt(i) ?: continue
            if (child.visibility != View.VISIBLE) continue
            if (x >= child.left && x <= child.right && y >= child.top && y <= child.bottom) {
                return child
            }
        }
        return null
    }

    private fun isInside(viewId: Int, target: Any?): Boolean {
        var view = target as? View ?: return false
        while (true) {
            if (view.id == viewId) return true
            view = view.parent as? View ?: return false
        }
    }

    init {
        // Evita que el framework retrase el gesto por considerar el root "clicable".
        isClickable = false
    }
}
