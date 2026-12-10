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
import android.view.MotionEvent
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.annotation.VisibleForTesting
import dev.decoupled.cabin.compliance.CabinInteraction
import dev.decoupled.cabin.foundation.controls.CabinBrightnessAction
import dev.decoupled.cabin.foundation.controls.CabinBrightnessState
import dev.decoupled.cabin.foundation.controls.CabinHardKeyFeedbackState
import dev.decoupled.cabin.foundation.controls.CabinHardKeyKind
import dev.decoupled.cabin.foundation.controls.CabinQuickControl
import dev.decoupled.cabin.foundation.controls.CabinQuickControlAction
import dev.decoupled.cabin.foundation.controls.CabinQuickControlKind
import dev.decoupled.cabin.foundation.controls.CabinVolumeAction
import dev.decoupled.cabin.foundation.controls.CabinVolumeGroup
import dev.decoupled.cabin.foundation.controls.CabinVolumeGroupKind
import dev.decoupled.cabin.foundation.kit.CabinKitDimens
import dev.decoupled.cabin.foundation.user.CabinProfile
import dev.decoupled.cabin.views.R
import dev.decoupled.cabin.views.compliance.CabinComplianceHost
import kotlin.math.roundToInt
import dev.decoupled.cabin.tokens.R as TokensR

/**
 * Volume dialog: one row per volume group, each a mute button and a stepped
 * slider. Volume is `MediaTransport`, allowed in every drive state.
 * Panel-hostable; takes its width from its container. The Views twin of
 * the Compose `CabinVolumeDialog`.
 */
class CabinVolumeDialogView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : LinearLayout(context, attrs, defStyleAttr) {

    private var host: CabinComplianceHost? = null
    private val rows = mutableListOf<Pair<CabinIconButtonView, CabinSliderView>>()

    init {
        orientation = VERTICAL
        val p = KitPalette(context)
        background = roundRect(p.colors.surface, p.shape.cornerLargePx, p.colors.outline, px(CabinKitDimens.HAIRLINE))
        val pad = px(CabinKitDimens.gapLg)
        setPadding(pad, pad, pad, pad)
    }

    fun bind(groups: List<CabinVolumeGroup>, onAction: (CabinVolumeAction) -> Unit) {
        // Rebuild only when the group count changes, so a slider in use keeps its touch.
        if (rows.size != groups.size) {
            removeAllViews()
            rows.clear()
            val gap = px(CabinKitDimens.gapMd)
            groups.indices.forEach { i ->
                val row = LinearLayout(context).apply {
                    orientation = HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                }
                val mute = CabinIconButtonView(context).apply { interaction = CabinInteraction.MediaTransport }
                val slider = CabinSliderView(context)
                mute.setCompliance(host)
                slider.setCompliance(host)
                row.addView(mute)
                row.addView(slider, LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f).apply { marginStart = gap })
                val params = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT)
                if (i > 0) params.topMargin = gap
                addView(row, params)
                rows += mute to slider
            }
        }
        groups.forEachIndexed { i, group ->
            val (mute, slider) = rows[i]
            val muteLabel = if (group.muted) R.string.cabin_views_kit_volume_unmute else R.string.cabin_views_kit_volume_mute
            mute.setIcon(group.kind.iconRes(), context.getString(muteLabel, group.label))
            mute.style = if (group.muted) CabinButtonStyle.Filled else CabinButtonStyle.Tonal
            mute.setOnClickListener { onAction(CabinVolumeAction.ToggleMute(group.id)) }
            slider.bind(
                value = group.level.toFloat(),
                onValueChange = { v ->
                    val level = v.roundToInt()
                    if (level != group.level) onAction(CabinVolumeAction.SetLevel(group.id, level))
                },
                interaction = CabinInteraction.MediaTransport,
                contentDescription = group.label,
                valueRange = 0f..group.max.toFloat(),
                steps = (group.max - 1).coerceAtLeast(0),
                valueText = if (group.muted) context.getString(MutedLabel) else group.level.toString(),
            )
        }
    }

    /** Uses [host] for every row instead of the nearest installed one. */
    fun setCompliance(host: CabinComplianceHost?) {
        this.host = host
        rows.forEach { (mute, slider) ->
            mute.setCompliance(host)
            slider.setCompliance(host)
        }
    }

    @get:VisibleForTesting
    internal val rowViews: List<Pair<CabinIconButtonView, CabinSliderView>> get() = rows
}

/**
 * Display brightness: a stepped slider and, when the display has it, an
 * adaptive toggle. Brightness is `VehicleQuick`, allowed in every drive
 * state. Panel-hostable. The Views twin of the Compose
 * `CabinBrightnessControl`.
 */
class CabinBrightnessControlView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : LinearLayout(context, attrs, defStyleAttr) {

    private val slider = CabinSliderView(context)
    private val auto = CabinToggleButtonView(context)

    init {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        addView(slider, LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f))
        auto.interaction = CabinInteraction.VehicleQuick
        auto.text = context.getString(R.string.cabin_views_kit_brightness_auto)
        val params = LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT)
        params.marginStart = px(CabinKitDimens.gapMd)
        addView(auto, params)
    }

    fun bind(state: CabinBrightnessState, onAction: (CabinBrightnessAction) -> Unit) {
        slider.bind(
            value = state.level.toFloat(),
            onValueChange = { v ->
                val level = v.roundToInt()
                if (level != state.level) onAction(CabinBrightnessAction.SetLevel(level))
            },
            interaction = CabinInteraction.VehicleQuick,
            contentDescription = context.getString(R.string.cabin_views_kit_brightness),
            valueRange = 0f..state.max.toFloat(),
            steps = (state.max - 1).coerceAtLeast(0),
            icon = R.drawable.cabin_ic_sun,
        )
        auto.visibility = if (state.auto == null) GONE else VISIBLE
        auto.checked = state.auto == true
        auto.setOnCheckedChangeListener { onAction(CabinBrightnessAction.ToggleAuto) }
    }

    /** Uses [host] for both controls instead of the nearest installed one. */
    fun setCompliance(host: CabinComplianceHost?) {
        slider.setCompliance(host)
        auto.setCompliance(host)
    }

    @get:VisibleForTesting
    internal val sliderView: CabinSliderView get() = slider

    @get:VisibleForTesting
    internal val autoView: CabinToggleButtonView get() = auto
}

/**
 * Brief confirmation after a physical control changes something: icon,
 * label, the new value and an optional level bar. Read-only (`Glance`) and
 * announced politely. The host shows and hides it. The Views twin of the
 * Compose `CabinHardKeyFeedback`.
 */
class CabinHardKeyFeedbackView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : LinearLayout(context, attrs, defStyleAttr) {

    private val icon = ImageView(context)
    private val label = TextView(context)
    private val value = TextView(context)
    private val bar = CabinProgressBarView(context)

    init {
        orientation = VERTICAL
        accessibilityLiveRegion = ACCESSIBILITY_LIVE_REGION_POLITE
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_YES
        val p = KitPalette(context)
        background = roundRect(p.look.surfaceContainerHigh, p.shape.cornerLargePx, p.colors.outline, px(CabinKitDimens.HAIRLINE))
        val pad = px(CabinKitDimens.gapLg)
        setPadding(pad, pad, pad, pad)
        val row = LinearLayout(context).apply {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val edge = px(CabinKitDimens.ICON_LG)
        row.addView(icon, LayoutParams(edge, edge))
        label.textSizeFrom(TokensR.dimen.cabin_type_role_body_size)
        label.setTextColor(p.look.onSurfaceVariant)
        label.maxLines = 1
        label.ellipsize = TextUtils.TruncateAt.END
        val gap = px(CabinKitDimens.gapMd)
        row.addView(label, LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f).apply { marginStart = gap })
        value.typeface = MediumTypeface
        value.textSizeFrom(TokensR.dimen.cabin_type_role_title_size)
        value.setTextColor(p.colors.onSurface)
        value.fontFeatureSettings = "tnum"
        val valueParams = LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT)
        valueParams.marginStart = gap
        row.addView(value, valueParams)
        listOf(icon, label, value).forEach { it.importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO }
        addView(row)
        val barParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT)
        barParams.topMargin = px(CabinKitDimens.gapSm)
        addView(bar, barParams)
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val width = MeasureSpec.makeMeasureSpec(px(CabinKitDimens.HARD_KEY_FEEDBACK_WIDTH), MeasureSpec.EXACTLY)
        super.onMeasure(width, heightMeasureSpec)
    }

    fun bind(state: CabinHardKeyFeedbackState) {
        val p = KitPalette(context)
        icon.setImageDrawable(context.kitIcon(state.kind.iconRes(), p.colors.onSurface))
        label.text = state.label
        value.text = state.value
        val fraction = state.fraction
        bar.visibility = if (fraction == null) GONE else VISIBLE
        bar.fraction = fraction?.coerceIn(0f, 1f) ?: 0f
        contentDescription = "${state.label}, ${state.value}"
    }
}

/**
 * Screen-cleaning mode: fills its container, swallows every touch, and
 * unlocks only on a full hold of its one button, so wiping the screen
 * never unlocks it. The unlock is `NavigateSimple`. The Views twin of the
 * Compose `CabinDisplayInputLock`.
 */
class CabinDisplayInputLockView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : FrameLayout(context, attrs, defStyleAttr) {

    private val unlock = CabinHoldToConfirmButtonView(context)

    init {
        val p = KitPalette(context)
        setBackgroundColor(p.look.background)
        isClickable = true
        val column = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
        }
        val edge = px(CabinKitDimens.ICON_LG * 2)
        val lock = ImageView(context).apply {
            setImageDrawable(context.kitIcon(R.drawable.cabin_ic_lock, p.look.onSurfaceVariant))
            importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
        }
        column.addView(lock, LinearLayout.LayoutParams(edge, edge))
        val gap = px(CabinKitDimens.gapLg)
        val title = TextView(context).apply {
            text = context.getString(R.string.cabin_views_kit_input_lock_title)
            typeface = MediumTypeface
            textSizeFrom(TokensR.dimen.cabin_type_role_title_size)
            setTextColor(p.colors.onSurface)
        }
        val body = TextView(context).apply {
            text = context.getString(R.string.cabin_views_kit_input_lock_body)
            textSizeFrom(TokensR.dimen.cabin_type_role_body_size)
            setTextColor(p.look.onSurfaceVariant)
        }
        listOf(title, body, unlock).forEach {
            val params = LinearLayout.LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT)
            params.topMargin = gap
            column.addView(it, params)
        }
        addView(column, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT, Gravity.CENTER))
    }

    fun bind(onUnlock: () -> Unit) {
        val label = context.getString(R.string.cabin_views_kit_input_lock_unlock)
        unlock.bind(label, onUnlock, CabinInteraction.NavigateSimple)
    }

    /** Uses [host] for the unlock button instead of the nearest installed one. */
    fun setCompliance(host: CabinComplianceHost?) = unlock.setCompliance(host)

    /** Swallows every touch the unlock button does not take. */
    @Suppress("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean = true

    @get:VisibleForTesting
    internal val unlockButton: CabinHoldToConfirmButtonView get() = unlock
}

/**
 * Quick control rows in the style of car-qc-lib: switches, actions and
 * stepped levels, each gated by its own interaction. Panel-hostable. The
 * Views twin of the Compose `CabinQuickControls`.
 */
class CabinQuickControlsView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : LinearLayout(context, attrs, defStyleAttr) {

    private var host: CabinComplianceHost? = null
    private var last: (() -> Unit)? = null

    init {
        orientation = VERTICAL
    }

    /** @param iconRes leading icon for a row, or 0 for none */
    @JvmOverloads
    fun bind(
        controls: List<CabinQuickControl>,
        onAction: (CabinQuickControlAction) -> Unit,
        iconRes: (CabinQuickControl) -> Int = { 0 },
    ) {
        last = { bind(controls, onAction, iconRes) }
        removeAllViews()
        controls.forEach { control ->
            val row = when (val kind = control.kind) {
                is CabinQuickControlKind.Toggle -> CabinListItemView(context).apply {
                    setCompliance(host)
                    bind(
                        headline = control.title,
                        trailing = CabinListItemView.Trailing.Switch(kind.checked) {
                            onAction(CabinQuickControlAction.Toggle(control.id, it))
                        },
                        supporting = control.subtitle,
                        leadingIcon = iconRes(control),
                        interaction = control.interaction,
                    )
                }
                CabinQuickControlKind.Action -> CabinListItemView(context).apply {
                    setCompliance(host)
                    bind(
                        headline = control.title,
                        trailing = CabinListItemView.Trailing.Chevron,
                        supporting = control.subtitle,
                        leadingIcon = iconRes(control),
                        onClick = { onAction(CabinQuickControlAction.Activate(control.id)) },
                        interaction = control.interaction,
                    )
                }
                is CabinQuickControlKind.Level -> levelRow(control, kind, onAction, iconRes(control))
            }
            addView(row, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))
        }
    }

    /** Uses [host] for every row instead of the nearest installed one. */
    fun setCompliance(host: CabinComplianceHost?) {
        this.host = host
        last?.invoke()
    }

    @get:VisibleForTesting
    internal val rows: List<android.view.View> get() = (0 until childCount).map { getChildAt(it) }

    private fun levelRow(
        control: CabinQuickControl,
        kind: CabinQuickControlKind.Level,
        onAction: (CabinQuickControlAction) -> Unit,
        icon: Int,
    ): LinearLayout {
        val p = KitPalette(context)
        val column = LinearLayout(context).apply { orientation = VERTICAL }
        val pad = px(CabinKitDimens.gapLg)
        column.setPadding(pad, px(CabinKitDimens.gapSm), pad, px(CabinKitDimens.gapSm))
        val title = TextView(context).apply {
            text = control.title
            textSizeFrom(TokensR.dimen.cabin_type_role_body_size)
            setTextColor(p.colors.onSurface)
        }
        val slider = CabinSliderView(context)
        slider.setCompliance(host)
        slider.bind(
            value = kind.level.toFloat(),
            onValueChange = { v ->
                val level = v.roundToInt()
                if (level != kind.level) onAction(CabinQuickControlAction.SetLevel(control.id, level))
            },
            interaction = control.interaction,
            contentDescription = control.title,
            valueRange = 0f..kind.max.toFloat(),
            steps = (kind.max - 1).coerceAtLeast(0),
            icon = icon,
            valueText = kind.level.toString(),
        )
        column.addView(title)
        column.addView(slider, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))
        return column
    }
}

/**
 * Control center: the pull-down panel. The current profile and an edit
 * entry on top, then brightness when given, then the quick controls. Each
 * control keeps its own gate; the edit entry is `ParkedOnly`.
 * Panel-hostable. The Views twin of the Compose `CabinControlCenter`.
 */
class CabinControlCenterView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : LinearLayout(context, attrs, defStyleAttr) {

    private val header = LinearLayout(context)
    private val profileCard = CabinProfileCardView(context)
    private val edit = CabinButtonView(context)
    private val brightnessControl = CabinBrightnessControlView(context)
    private val quick = CabinQuickControlsView(context)

    init {
        orientation = VERTICAL
        val p = KitPalette(context)
        background = roundRect(p.colors.surface, p.shape.cornerLargePx, p.colors.outline, px(CabinKitDimens.HAIRLINE))
        val pad = px(CabinKitDimens.gapLg)
        setPadding(pad, pad, pad, pad)
        header.orientation = HORIZONTAL
        header.gravity = Gravity.CENTER_VERTICAL
        header.addView(profileCard, LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f))
        edit.style = CabinButtonStyle.Plain
        edit.interaction = CabinInteraction.ParkedOnly
        edit.text = context.getString(R.string.cabin_views_kit_control_center_edit)
        header.addView(edit)
        val gap = px(CabinKitDimens.gapMd)
        addView(header, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))
        listOf(brightnessControl, quick).forEach {
            val params = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT)
            params.topMargin = gap
            addView(it, params)
        }
    }

    /**
     * @param onEdit opens the host's editor, or null for no edit entry
     * @param iconRes leading icon for a quick control row, or 0 for none
     */
    @JvmOverloads
    fun bind(
        controls: List<CabinQuickControl>,
        onAction: (CabinQuickControlAction) -> Unit,
        profile: CabinProfile? = null,
        brightness: CabinBrightnessState? = null,
        onBrightness: (CabinBrightnessAction) -> Unit = {},
        onEdit: (() -> Unit)? = null,
        iconRes: (CabinQuickControl) -> Int = { 0 },
    ) {
        if (profile != null) profileCard.bind(profile)
        profileCard.visibility = if (profile == null) INVISIBLE else VISIBLE
        edit.visibility = if (onEdit == null) GONE else VISIBLE
        edit.setOnClickListener { onEdit?.invoke() }
        header.visibility = if (profile == null && onEdit == null) GONE else VISIBLE
        brightnessControl.visibility = if (brightness == null) GONE else VISIBLE
        if (brightness != null) brightnessControl.bind(brightness, onBrightness)
        quick.bind(controls, onAction, iconRes)
    }

    /** Uses [host] for every control instead of the nearest installed one. */
    fun setCompliance(host: CabinComplianceHost?) {
        edit.setCompliance(host)
        brightnessControl.setCompliance(host)
        quick.setCompliance(host)
    }

    @get:VisibleForTesting
    internal val editButton: CabinButtonView get() = edit

    @get:VisibleForTesting
    internal val quickControls: CabinQuickControlsView get() = quick
}

private fun CabinHardKeyKind.iconRes(): Int = when (this) {
    CabinHardKeyKind.Volume -> R.drawable.cabin_ic_volume
    CabinHardKeyKind.Temperature -> R.drawable.cabin_ic_thermometer
    CabinHardKeyKind.Fan -> R.drawable.cabin_ic_fan
    CabinHardKeyKind.DriveMode -> R.drawable.cabin_ic_drive_mode
    CabinHardKeyKind.Other -> R.drawable.cabin_ic_info
}

private fun CabinVolumeGroupKind.iconRes(): Int = when (this) {
    CabinVolumeGroupKind.Media -> R.drawable.cabin_ic_music
    CabinVolumeGroupKind.Navigation -> R.drawable.cabin_ic_navigation
    CabinVolumeGroupKind.Call -> R.drawable.cabin_ic_phone
    CabinVolumeGroupKind.Alert -> R.drawable.cabin_ic_volume
    CabinVolumeGroupKind.Voice -> R.drawable.cabin_ic_mic
}

private val MutedLabel = R.string.cabin_views_kit_volume_muted
