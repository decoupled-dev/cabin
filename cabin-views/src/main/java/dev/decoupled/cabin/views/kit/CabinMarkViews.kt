/*
 * Copyright (C) 2026 The Cabin Authors
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package dev.decoupled.cabin.views.kit

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.util.AttributeSet
import android.view.Gravity
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import dev.decoupled.cabin.foundation.kit.CabinKitDimens
import dev.decoupled.cabin.views.R
import dev.decoupled.cabin.tokens.R as TokensR

/** Kind of selection mark a list row draws at its end edge. */
internal enum class MarkKind { Switch, Checkbox, Radio }

/**
 * Decorative switch, checkbox or radio mark for list rows. The row owns the
 * click and the accessibility semantics; this view only draws.
 */
// Created in code by CabinListItemView only; never inflated from XML.
@android.annotation.SuppressLint("ViewConstructor")
internal class SelectionMarkView(context: Context, val kind: MarkKind) : View(context) {
    var checked: Boolean = false
        set(value) {
            field = value
            invalidate()
        }

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val rect = RectF()
    private val clip = Path()
    private val palette = PaletteCache(this)
    private var checkIcon: android.graphics.drawable.Drawable? = null

    init {
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
    }

    private fun onPaletteChanged() {
        checkIcon = null
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        palette.invalidate()
        onPaletteChanged()
    }

    override fun onConfigurationChanged(newConfig: android.content.res.Configuration) {
        super.onConfigurationChanged(newConfig)
        palette.invalidate()
        onPaletteChanged()
        invalidate()
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val mark = px(CabinKitDimens.selectionMark)
        val width = if (kind == MarkKind.Switch) mark * 2 else mark
        setMeasuredDimension(width, mark)
    }

    override fun onDraw(canvas: Canvas) {
        val p = palette.get()
        val stroke = px(CabinKitDimens.SELECTION_MARK_STROKE).toFloat()
        val on = p.colors.primary
        val off = p.look.onSurfaceVariant
        // Checkbox and radio follow the look's active style, like the Compose marks.
        val state = p.active(checked, Color.TRANSPARENT, off)
        // Tonal, Solid and Invert fills carry the state alone; rest and Underline keep the outline.
        val outlined = !checked || state.indicator != null
        rect.set(stroke / 2, stroke / 2, width - stroke / 2, height - stroke / 2)
        when (kind) {
            MarkKind.Checkbox -> {
                val corner = px(CabinKitDimens.selectionMarkCorner).toFloat()
                if (checked) {
                    paint.style = Paint.Style.FILL
                    paint.color = state.container
                    canvas.drawRoundRect(rect, corner, corner, paint)
                    state.indicator?.let { bar ->
                        canvas.save()
                        clip.reset()
                        clip.addRoundRect(rect, corner, corner, Path.Direction.CW)
                        canvas.clipPath(clip)
                        paint.color = bar
                        canvas.drawRect(
                            rect.left,
                            rect.bottom - px(CabinKitDimens.activeIndicator),
                            rect.right,
                            rect.bottom,
                            paint,
                        )
                        canvas.restore()
                    }
                    val check = checkIcon ?: context.kitIcon(R.drawable.cabin_ic_check, state.content).also { checkIcon = it }
                    val icon = px(CabinKitDimens.iconSm)
                    val left = (width - icon) / 2
                    val top = (height - icon) / 2
                    check.setBounds(left, top, left + icon, top + icon)
                    check.draw(canvas)
                }
                if (outlined) {
                    paint.style = Paint.Style.STROKE
                    paint.strokeWidth = stroke
                    paint.color = off
                    canvas.drawRoundRect(rect, corner, corner, paint)
                }
            }
            MarkKind.Radio -> {
                if (checked) {
                    paint.style = Paint.Style.FILL
                    paint.color = state.container
                    canvas.drawOval(rect, paint)
                    // No room for a bar in a circle: in Underline the dot takes the accent.
                    paint.color = state.indicator ?: state.content
                    canvas.drawCircle(width / 2f, height / 2f, px(CabinKitDimens.selectionMarkDot) / 2f, paint)
                }
                if (outlined) {
                    paint.style = Paint.Style.STROKE
                    paint.strokeWidth = stroke
                    paint.color = off
                    canvas.drawOval(rect, paint)
                }
            }
            MarkKind.Switch -> {
                val radius = rect.height() / 2
                paint.style = Paint.Style.FILL
                paint.color = if (checked) on else p.look.surfaceContainerHigh
                canvas.drawRoundRect(rect, radius, radius, paint)
                if (!checked) {
                    paint.style = Paint.Style.STROKE
                    paint.strokeWidth = stroke
                    paint.color = p.colors.outline
                    canvas.drawRoundRect(rect, radius, radius, paint)
                }
                // Thumb sits at the end edge when on; mirrors in right-to-left.
                val atEnd = checked xor (layoutDirection == LAYOUT_DIRECTION_RTL)
                val cx = if (atEnd) rect.right - radius else rect.left + radius
                paint.style = Paint.Style.FILL
                paint.color = if (checked) p.colors.onPrimary else off
                canvas.drawCircle(cx, rect.centerY(), radius - stroke * 2, paint)
            }
        }
    }
}

/**
 * The single way to say "not while driving" in Views: a lock and a short
 * muted line ("Available when parked"). Matches the Compose `CabinRestrictedHint`.
 */
class CabinRestrictedHintView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : LinearLayout(context, attrs, defStyleAttr) {

    private val icon = ImageView(context).apply { importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO }
    private val label = TextView(context)

    /** The hint text. */
    var text: CharSequence
        get() = label.text
        set(value) {
            label.text = value
        }

    init {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER
        val muted = KitPalette(context).look.onSurfaceMuted
        icon.setImageDrawable(context.kitIcon(R.drawable.cabin_ic_lock, muted))
        label.setTextColor(muted)
        label.textSizeFrom(TokensR.dimen.cabin_type_role_body_size)
        label.text = context.getString(R.string.cabin_views_kit_when_parked)
        val iconPx = px(CabinKitDimens.iconSm)
        addView(icon, LayoutParams(iconPx, iconPx).apply { marginEnd = px(CabinKitDimens.gapSm) })
        addView(label, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT))
    }
}

/**
 * Determinate progress line in the look's primary on a raised track.
 * [fraction] is clamped to 0..1. Thickness defaults to
 * [CabinKitDimens.PROGRESS_THIN]. Reports itself to accessibility as a
 * progress bar.
 */
class CabinProgressBarView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : View(context, attrs, defStyleAttr) {

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val rect = RectF()
    private val palette = PaletteCache(this)

    private fun onPaletteChanged() = Unit

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        palette.invalidate()
        onPaletteChanged()
    }

    override fun onConfigurationChanged(newConfig: android.content.res.Configuration) {
        super.onConfigurationChanged(newConfig)
        palette.invalidate()
        onPaletteChanged()
        invalidate()
    }

    var fraction: Float = 0f
        set(value) {
            field = value.coerceIn(0f, 1f)
            invalidate()
        }

    /** Line thickness in dp. */
    var thicknessDp: Float = CabinKitDimens.PROGRESS_THIN
        set(value) {
            field = value
            requestLayout()
        }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val width = getDefaultSize(suggestedMinimumWidth, widthMeasureSpec)
        setMeasuredDimension(width, resolveSize(px(thicknessDp), heightMeasureSpec))
    }

    override fun onDraw(canvas: Canvas) {
        val p = palette.get()
        val corner = minOf(p.shape.cornerControlPx, height / 2f)
        paint.color = p.look.surfaceContainerHigh
        rect.set(0f, 0f, width.toFloat(), height.toFloat())
        canvas.drawRoundRect(rect, corner, corner, paint)
        if (fraction > 0f) {
            paint.color = p.colors.primary
            val filled = width * fraction
            if (layoutDirection == LAYOUT_DIRECTION_RTL) {
                rect.set(width - filled, 0f, width.toFloat(), height.toFloat())
            } else {
                rect.set(0f, 0f, filled, height.toFloat())
            }
            canvas.drawRoundRect(rect, corner, corner, paint)
        }
    }

    override fun onInitializeAccessibilityNodeInfo(info: android.view.accessibility.AccessibilityNodeInfo) {
        super.onInitializeAccessibilityNodeInfo(info)
        info.className = android.widget.ProgressBar::class.java.name
        info.rangeInfo = android.view.accessibility.AccessibilityNodeInfo.RangeInfo.obtain(
            android.view.accessibility.AccessibilityNodeInfo.RangeInfo.RANGE_TYPE_PERCENT,
            0f,
            PercentMax,
            fraction * PercentMax,
        )
    }
}

private const val PercentMax = 100f
