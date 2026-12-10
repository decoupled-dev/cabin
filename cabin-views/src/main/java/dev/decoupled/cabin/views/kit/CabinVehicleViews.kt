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
import android.widget.FrameLayout
import dev.decoupled.cabin.compliance.CabinInteraction
import dev.decoupled.cabin.compliance.Signal
import dev.decoupled.cabin.foundation.kit.CabinKitDimens
import dev.decoupled.cabin.foundation.vehicle.CabinDriveModeState
import dev.decoupled.cabin.views.R

/**
 * Door lock toggle: one tap locks or unlocks (`VehicleQuick`). Shows the
 * reported state; while the lock signal is unavailable it shows a dash and
 * does nothing. The Views twin of the Compose `CabinDoorLockControl`.
 */
class CabinDoorLockControlView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : FrameLayout(context, attrs, defStyleAttr) {

    /** The toggle itself, for focus and tests. */
    val toggle = CabinToggleButtonView(context)

    init {
        toggle.interaction = CabinInteraction.VehicleQuick
        toggle.setIcon(R.drawable.cabin_ic_lock)
        toggle.contentDescription = context.getString(R.string.cabin_views_kit_lock_title)
        addView(toggle, LayoutParams(LayoutParams.WRAP_CONTENT, px(CabinKitDimens.control)))
    }

    /** @param onLockedChange called with the state the driver asks for */
    fun bind(locked: Signal<Boolean>, onLockedChange: (Boolean) -> Unit) {
        val text = context.signalText(locked) {
            context.getString(if (it) R.string.cabin_views_kit_lock_locked else R.string.cabin_views_kit_lock_unlocked)
        }
        val current = when (locked) {
            is Signal.Value -> locked.value
            is Signal.Stale -> locked.last
            else -> null
        }
        toggle.text = text.text
        toggle.stateText = text.description
        toggle.checked = current == true
        toggle.setOnCheckedChangeListener { if (current != null) onLockedChange(!current) }
    }
}

/**
 * Drive modes on one segmented control, one tap each (`VehicleQuick`). The
 * Views twin of the Compose `CabinDriveModeSelector`.
 */
class CabinDriveModeSelectorView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : FrameLayout(context, attrs, defStyleAttr) {

    /** The segmented control itself; one segment per mode. */
    val segments = CabinSegmentedControlView(context)

    init {
        contentDescription = context.getString(R.string.cabin_views_kit_drive_mode_title)
        addView(segments, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))
    }

    fun bind(state: CabinDriveModeState, onSelect: (String) -> Unit) {
        segments.bind(
            options = state.modes.map { it.label },
            selectedIndex = state.modes.indexOfFirst { it.id == state.selectedId },
            onSelect = { onSelect(state.modes[it].id) },
            interaction = CabinInteraction.VehicleQuick,
        )
    }
}
