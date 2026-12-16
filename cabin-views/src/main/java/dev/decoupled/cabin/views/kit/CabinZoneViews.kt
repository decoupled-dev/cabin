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
import android.text.TextUtils
import android.util.AttributeSet
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import androidx.annotation.VisibleForTesting
import dev.decoupled.cabin.foundation.kit.CabinDriverSide
import dev.decoupled.cabin.foundation.kit.CabinKitDimens
import dev.decoupled.cabin.views.R
import dev.decoupled.cabin.tokens.R as TokensR

/**
 * Driving zone: the pinned driver-side column for speed, a warning and the
 * assistance state, high on the display. It sits on the driver's side
 * whatever the text direction (absolute gravity), and nothing the host lays
 * out may cover it. Read-only (`Glance`). The Views twin of the Compose
 * `CabinDrivingZone`.
 */
class CabinDrivingZoneView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : LinearLayout(context, attrs, defStyleAttr) {

    private val speedBlock = LinearLayout(context)
    private val speed = TextView(context)
    private val unit = TextView(context)

    /** Holds the most urgent warning, such as a [CabinBannerView]. */
    val warningSlot = FrameLayout(context)

    /** Holds the driver assistance state. */
    val assistanceSlot = FrameLayout(context)

    init {
        orientation = VERTICAL
        val p = KitPalette(context)
        setBackgroundColor(p.look.background)
        val pad = px(CabinKitDimens.gapLg)
        setPadding(pad, pad, pad, pad)
        speedBlock.orientation = VERTICAL
        speedBlock.importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_YES
        speed.typeface = MediumTypeface
        speed.textSizeFrom(TokensR.dimen.cabin_type_role_display_size)
        speed.setTextColor(p.colors.onSurface)
        unit.textSizeFrom(TokensR.dimen.cabin_type_role_body_size)
        unit.setTextColor(p.look.onSurfaceVariant)
        listOf(speed, unit).forEach {
            it.importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
            speedBlock.addView(it)
        }
        val gap = px(CabinKitDimens.gapLg)
        listOf<View>(speedBlock, warningSlot, assistanceSlot).forEachIndexed { index, view ->
            val params = LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT)
            if (index > 0) params.topMargin = gap
            addView(view, params)
        }
        bind("", "")
    }

    /** @param speedText the speed as the vehicle reports it, already formatted */
    @JvmOverloads
    fun bind(speedText: CharSequence, unitLabel: CharSequence, driverSide: CabinDriverSide = CabinDriverSide.Left) {
        speed.text = speedText
        unit.text = unitLabel
        speedBlock.contentDescription = context.getString(R.string.cabin_views_kit_driving_speed, speedText, unitLabel)
        val side = if (driverSide == CabinDriverSide.Left) Gravity.LEFT else Gravity.RIGHT
        gravity = side or Gravity.TOP
        speedBlock.gravity = side
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val width = MeasureSpec.makeMeasureSpec(px(CabinKitDimens.DRIVING_ZONE_WIDTH), MeasureSpec.EXACTLY)
        super.onMeasure(width, heightMeasureSpec)
    }

    @get:VisibleForTesting
    internal val speedDescription: CharSequence? get() = speedBlock.contentDescription
}

/**
 * Header for an app, device or profile page in settings: a leading icon or
 * avatar in [leadingSlot], the title, an optional second line, and up to
 * two actions in [actionsSlot]. The Views twin of the Compose
 * `CabinEntityHeader`.
 */
class CabinEntityHeaderView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : LinearLayout(context, attrs, defStyleAttr) {

    private val title = TextView(context)
    private val subtitle = TextView(context)

    /** Holds the icon or avatar; sized to [CabinKitDimens.ENTITY_ICON]. */
    val leadingSlot = FrameLayout(context)

    /** Holds up to two action buttons. */
    val actionsSlot = LinearLayout(context)

    init {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        val p = KitPalette(context)
        val gapMd = px(CabinKitDimens.gapMd)
        setPadding(0, gapMd, 0, gapMd)
        val edge = px(CabinKitDimens.ENTITY_ICON)
        val leadingParams = LayoutParams(edge, edge)
        leadingParams.marginEnd = px(CabinKitDimens.gapLg)
        addView(leadingSlot, leadingParams)
        leadingSlot.visibility = GONE
        leadingSlot.setOnHierarchyChangeListener(
            object : OnHierarchyChangeListener {
                override fun onChildViewAdded(parent: View?, child: View?) {
                    leadingSlot.visibility = VISIBLE
                }

                override fun onChildViewRemoved(parent: View?, child: View?) {
                    leadingSlot.visibility = if (leadingSlot.childCount > 0) VISIBLE else GONE
                }
            },
        )
        val texts = LinearLayout(context).apply {
            orientation = VERTICAL
            importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_YES
        }
        title.typeface = MediumTypeface
        title.textSizeFrom(TokensR.dimen.cabin_type_role_title_size)
        title.setTextColor(p.colors.onSurface)
        title.maxLines = 2
        title.ellipsize = TextUtils.TruncateAt.END
        title.isAccessibilityHeading = true
        subtitle.textSizeFrom(TokensR.dimen.cabin_type_role_body_size)
        subtitle.setTextColor(p.look.onSurfaceVariant)
        subtitle.maxLines = 1
        subtitle.ellipsize = TextUtils.TruncateAt.END
        texts.addView(title)
        texts.addView(subtitle)
        addView(texts, LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f))
        actionsSlot.orientation = HORIZONTAL
        addView(actionsSlot)
        bind("")
    }

    @JvmOverloads
    fun bind(title: CharSequence, subtitle: CharSequence? = null) {
        this.title.text = title
        this.subtitle.text = subtitle
        this.subtitle.visibility = if (subtitle == null) GONE else VISIBLE
    }
}
