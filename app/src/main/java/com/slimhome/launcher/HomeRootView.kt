package com.slimhome.launcher

import android.content.Context
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.CompoundButton
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.SeekBar
import android.widget.Spinner
import androidx.recyclerview.widget.RecyclerView
import kotlin.math.abs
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
    var dragActive: Boolean = false

    private var downX = 0f
    private var downY = 0f
    private var downAt = 0L
    private var startView: View? = null
    private var lastTapAt = 0L

    override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
        when (ev.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downX = ev.x
                downY = ev.y
                downAt = System.currentTimeMillis()
                startView = deepChildUnder(this, ev.x, ev.y)
            }

            MotionEvent.ACTION_UP -> {
                val dx = ev.x - downX
                val dy = ev.y - downY
                val elapsed = (System.currentTimeMillis() - downAt).coerceAtLeast(1L)
                val distance = hypot(dx, dy)
                val velocity = distance / elapsed
                val dominantX = abs(dx) / abs(dy).coerceAtLeast(1f)
                val dominantY = abs(dy) / abs(dx).coerceAtLeast(1f)
                val startIsControl = startView?.let { isInteractive(it) } ?: false
                val inScrollable = startView?.let { isInsideScrollable(it) } ?: false

                if (gesturesEnabled && !dragActive && !startIsControl && !inScrollable &&
                    distance > 150f && velocity > 0.45f && elapsed < 550L &&
                    (dominantX > 1.6f || dominantY > 1.6f)
                ) {
                    onSwipe?.invoke(dx, dy)
                } else if (gesturesEnabled && !startIsControl && distance < 16f) {
                    val now = System.currentTimeMillis()
                    if (now - lastTapAt < 280L) {
                        onDoubleTapEmpty?.invoke()
                        lastTapAt = 0L
                    } else {
                        lastTapAt = now
                    }
                }
                startView = null
            }

            MotionEvent.ACTION_CANCEL -> startView = null
        }
        return super.dispatchTouchEvent(ev)
    }

    private fun deepChildUnder(view: View, x: Float, y: Float): View? {
        if (x < view.left || x > view.right || y < view.top || y > view.bottom) return null
        val group = view as? ViewGroup ?: return view
        for (i in group.childCount - 1 downTo 0) {
            val child = group.getChildAt(i) ?: continue
            if (child.visibility != View.VISIBLE) continue
            val found = deepChildUnder(child, x - group.left, y - group.top)
            if (found != null) return found
        }
        return view
    }

    private fun isInsideScrollable(view: View): Boolean {
        var current: View? = view
        while (current != null && current !== this) {
            if (current is RecyclerView) return true
            current = current.parent as? View
        }
        return false
    }

    private fun isInteractive(view: View): Boolean {
        var current: View? = view
        while (current != null && current !== this) {
            if (current is EditText || current is Spinner || current is SeekBar ||
                current is CompoundButton || current is Button
            ) {
                return true
            }
            current = current.parent as? View
        }
        return false
    }
}
