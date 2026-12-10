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
import android.util.AttributeSet
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import androidx.annotation.StringRes
import androidx.annotation.VisibleForTesting
import dev.decoupled.cabin.compliance.CabinInteraction
import dev.decoupled.cabin.foundation.adas.CabinAdasFeature
import dev.decoupled.cabin.foundation.adas.CabinAdasState
import dev.decoupled.cabin.foundation.adas.CabinAttentionStage
import dev.decoupled.cabin.foundation.adas.CabinAutomationState
import dev.decoupled.cabin.foundation.adas.CabinCameraState
import dev.decoupled.cabin.foundation.kit.CabinKitDimens
import dev.decoupled.cabin.foundation.kit.CabinSeverity
import dev.decoupled.cabin.views.R
import dev.decoupled.cabin.tokens.R as TokensR

/**
 * One assistance feature's state as a chip, in the shared vocabulary.
 * Override uses the locked warning color and fault the error color.
 * Read-only (`Glance`). The Views twin of the Compose `CabinAdasStatusChip`.
 */
class CabinAdasStatusChipView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : TextView(context, attrs, defStyleAttr) {

    init {
        gravity = Gravity.CENTER_VERTICAL
        minHeight = px(CabinKitDimens.touchMin)
        val pad = px(CabinKitDimens.gapMd)
        setPadding(pad, 0, pad, 0)
        textSizeFrom(TokensR.dimen.cabin_type_role_body_size)
        maxLines = 1
    }

    fun bind(feature: CabinAdasFeature) {
        val p = KitPalette(context)
        val state = context.getString(feature.state.labelRes())
        val (container, content) = when (feature.state) {
            CabinAdasState.Off, CabinAdasState.Unavailable -> p.look.surfaceContainerHigh to p.look.onSurfaceMuted
            CabinAdasState.Enabled -> p.look.surfaceContainerHigh to p.colors.onSurface
            CabinAdasState.Active -> p.active(true, p.look.surfaceContainerHigh, p.colors.onSurface).let {
                it.container to it.content
            }
            CabinAdasState.DriverOverride -> p.look.warningContainer to p.colors.warning
            CabinAdasState.Error -> p.look.errorContainer to p.colors.error
        }
        text = context.getString(R.string.cabin_views_kit_adas_chip, feature.label, state)
        setTextColor(content)
        background = roundRect(container, p.shape.cornerControlPx, p.colors.outline, px(CabinKitDimens.HAIRLINE))
    }
}

/**
 * The persistent automation bar: every feature that is not off, as chips,
 * and "Hands on the wheel" when the vehicle asks. Changes are announced
 * politely. The Views twin of the Compose `CabinAutomationStateBar`.
 */
class CabinAutomationStateBarView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : LinearLayout(context, attrs, defStyleAttr) {

    private val handsOn = TextView(context)

    init {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        accessibilityLiveRegion = ACCESSIBILITY_LIVE_REGION_POLITE
        handsOn.typeface = MediumTypeface
        handsOn.textSizeFrom(TokensR.dimen.cabin_type_role_title_size)
    }

    fun bind(state: CabinAutomationState) {
        val p = KitPalette(context)
        removeAllViews()
        val shown = state.features.filter { it.state != CabinAdasState.Off }
        val gap = px(CabinKitDimens.gapSm)
        if (shown.isEmpty()) {
            addView(
                TextView(context).apply {
                    setText(R.string.cabin_views_kit_automation_none)
                    textSizeFrom(TokensR.dimen.cabin_type_role_body_size)
                    setTextColor(p.look.onSurfaceMuted)
                },
            )
        }
        shown.forEach { feature ->
            val chip = CabinAdasStatusChipView(context).apply { bind(feature) }
            addView(chip, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT).apply { marginEnd = gap })
        }
        if (state.handsOnRequired) {
            handsOn.setText(R.string.cabin_views_kit_automation_hands_on)
            handsOn.setTextColor(p.colors.warning)
            addView(handsOn)
        }
    }

    /** The chips shown, in order. */
    @get:VisibleForTesting
    internal val chips: List<CabinAdasStatusChipView>
        get() = (0 until childCount).mapNotNull { getChildAt(it) as? CabinAdasStatusChipView }
}

/**
 * Driver attention alert at the host's escalation stage: a banner from
 * Visual (warning) up to Audible (error, announced assertively); entering
 * Haptic or Audible pulses haptics once. Sound is the host's. Hidden at
 * None. The Views twin of the Compose `CabinDriverAttentionAlert`.
 */
class CabinDriverAttentionAlertView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : FrameLayout(context, attrs, defStyleAttr) {

    private val banner = CabinBannerView(context)
    private var stage = CabinAttentionStage.None

    init {
        addView(banner, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))
        visibility = GONE
    }

    fun bind(stage: CabinAttentionStage, message: CharSequence) {
        val rising = stage > this.stage
        this.stage = stage
        visibility = if (stage == CabinAttentionStage.None) GONE else VISIBLE
        if (stage == CabinAttentionStage.None) return
        banner.bind(
            message,
            if (stage == CabinAttentionStage.Audible) CabinSeverity.Error else CabinSeverity.Warning,
            title = context.getString(R.string.cabin_views_kit_attention_title),
        )
        if (rising && stage >= CabinAttentionStage.Haptic) performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
    }
}

@StringRes
private fun CabinAdasState.labelRes(): Int = when (this) {
    CabinAdasState.Off -> R.string.cabin_views_kit_adas_off
    CabinAdasState.Enabled -> R.string.cabin_views_kit_adas_enabled
    CabinAdasState.Active -> R.string.cabin_views_kit_adas_active
    CabinAdasState.DriverOverride -> R.string.cabin_views_kit_adas_override
    CabinAdasState.Error -> R.string.cabin_views_kit_adas_error
    CabinAdasState.Unavailable -> R.string.cabin_views_kit_adas_unavailable
}

/**
 * Chrome around a camera picture: a view selector when there is more than
 * one camera, [surfaceSlot] for the host's Camera2 `SurfaceView` or
 * `TextureView`, and [guidelinesSlot] drawn over it (centered for a hitch
 * view). Switching cameras is single-tap (`VehicleQuick`). The Views twin
 * of the Compose `CabinCameraView`.
 */
class CabinCameraChromeView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : LinearLayout(context, attrs, defStyleAttr) {

    private val selector = CabinSegmentedControlView(context)
    private val picture = FrameLayout(context)

    /** Put the camera surface here. */
    val surfaceSlot = FrameLayout(context)

    /** Put guideline drawing here; it sits over the surface. */
    val guidelinesSlot = FrameLayout(context)

    init {
        orientation = VERTICAL
        val gap = px(CabinKitDimens.gapSm)
        addView(
            selector,
            LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply { bottomMargin = gap },
        )
        picture.addView(
            surfaceSlot,
            FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT),
        )
        picture.addView(
            guidelinesSlot,
            FrameLayout.LayoutParams(FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT),
        )
        addView(picture, LayoutParams(LayoutParams.MATCH_PARENT, 0, 1f))
    }

    fun bind(state: CabinCameraState, onSelect: (String) -> Unit) {
        selector.visibility = if (state.cameras.size > 1) VISIBLE else GONE
        selector.bind(
            state.cameras.map { it.label },
            state.cameras.indexOfFirst { it.id == state.selectedId },
            { onSelect(state.cameras[it].id) },
            CabinInteraction.VehicleQuick,
        )
        (guidelinesSlot.layoutParams as FrameLayout.LayoutParams).gravity =
            if (state.hitch) Gravity.CENTER else Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
        guidelinesSlot.requestLayout()
    }

    /** Whether the camera selector is shown. */
    @get:VisibleForTesting
    internal val selectorShown: Boolean get() = selector.visibility == VISIBLE
}
