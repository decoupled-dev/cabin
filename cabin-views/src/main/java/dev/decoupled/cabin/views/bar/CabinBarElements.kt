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

package dev.decoupled.cabin.views.bar

import android.content.Context
import android.graphics.drawable.Drawable
import android.view.View
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import dev.decoupled.cabin.compliance.CabinInteraction
import dev.decoupled.cabin.foundation.bar.CabinBarKeys
import dev.decoupled.cabin.foundation.user.CabinProfile
import dev.decoupled.cabin.views.R
import dev.decoupled.cabin.views.kit.CabinIcons

/**
 * One piece of the system bar. [CabinSystemBarHostView] places it by
 * [key] (see `CabinBarLayout`) and gates it by [interaction]: while the
 * Restriction Engine does not allow that interaction, the host dims the
 * element and swallows its touches and activation keys, whatever view it
 * draws. An element does not read window insets or own a window.
 */
interface CabinBarElement {
    /** Stable key that layouts and overlays use (`CabinBarKeys`). */
    val key: String

    /** What activating the element does, for the Restriction Engine. */
    val interaction: CabinInteraction

    /** A new view for this element; the host calls it once per bind. */
    fun createView(context: Context): View
}

/**
 * An icon element with an optional short label, sized and colored by the
 * bar's tokens. The standard elements in [CabinBarElements] are these.
 */
open class CabinBarButtonElement(
    final override val key: String,
    @DrawableRes private val iconRes: Int,
    @StringRes private val descriptionRes: Int,
    final override val interaction: CabinInteraction = CabinInteraction.NavigateSimple,
    private val label: CharSequence? = null,
    private val onClick: () -> Unit,
) : CabinBarElement {
    override fun createView(context: Context): View =
        CabinBarButton(context).apply {
            bind(context.getDrawable(iconRes), label, context.getString(descriptionRes))
            gatedClick(onClick)
        }
}

/** Notification chip: the bell with a count badge while anything is new. */
class CabinBarNotificationsElement(
    private val onClick: () -> Unit,
) : CabinBarElement {
    override val key: String = CabinBarKeys.NOTIFICATIONS
    override val interaction: CabinInteraction = CabinInteraction.NavigateSimple
    private var view: CabinBarButton? = null

    /** New notifications; 0 hides the badge. */
    var count: Int = 0
        set(value) {
            field = value.coerceAtLeast(0)
            view?.let(::bindTo)
        }

    override fun createView(context: Context): View =
        CabinBarButton(context).also {
            view = it
            it.gatedClick(onClick)
            bindTo(it)
        }

    private fun bindTo(button: CabinBarButton) {
        val context = button.context
        val description = if (count > 0) {
            context.resources.getQuantityString(R.plurals.cabin_views_bar_notifications_count, count, count)
        } else {
            context.getString(R.string.cabin_views_bar_notifications)
        }
        button.bind(context.getDrawable(CabinIcons.Notifications), null, description)
        button.setBadge(count.takeIf { it > 0 })
    }
}

/** User name panel: avatar and the profile name. */
class CabinBarUserElement(
    profile: CabinProfile,
    private val onClick: () -> Unit,
) : CabinBarElement {
    override val key: String = CabinBarKeys.USER
    override val interaction: CabinInteraction = CabinInteraction.NavigateSimple
    private var view: CabinBarUserPanel? = null

    /** The signed-in profile. */
    var profile: CabinProfile = profile
        set(value) {
            field = value
            view?.bind(value)
        }

    override fun createView(context: Context): View =
        CabinBarUserPanel(context).also {
            view = it
            it.bind(profile)
            it.gatedClick(onClick)
        }
}

/**
 * A pinned app in the bar's dock: the app's own icon and label.
 * Keyed `dock_slot:<id>` (`CabinBarKeys.dockSlot`).
 */
class CabinBarDockSlotElement(
    id: String,
    private val icon: Drawable,
    private val label: CharSequence,
    private val onClick: () -> Unit,
) : CabinBarElement {
    override val key: String = CabinBarKeys.dockSlot(id)
    override val interaction: CabinInteraction = CabinInteraction.NavigateSimple

    override fun createView(context: Context): View =
        CabinBarButton(context).apply {
            bind(icon.constantState?.newDrawable()?.mutate() ?: icon, null, label.toString(), tint = false)
            gatedClick(onClick)
        }
}

/**
 * OEM extension slot: any view under the OEM's own [key] (prefix it with
 * the brand). The host still gates it by [interaction], so a custom view
 * cannot skip the Restriction Engine.
 */
class CabinBarExtensionElement(
    override val key: String,
    override val interaction: CabinInteraction,
    private val factory: (Context) -> View,
) : CabinBarElement {
    override fun createView(context: Context): View = factory(context)
}

/** The standard system bar elements, each under its `CabinBarKeys` key. */
object CabinBarElements {

    @JvmStatic
    fun home(onClick: () -> Unit): CabinBarElement =
        CabinBarButtonElement(CabinBarKeys.HOME, CabinIcons.Home, R.string.cabin_views_bar_home, onClick = onClick)

    @JvmStatic
    fun passengerHome(onClick: () -> Unit): CabinBarElement = CabinBarButtonElement(
        CabinBarKeys.PASSENGER_HOME,
        CabinIcons.Home,
        R.string.cabin_views_bar_passenger_home,
        onClick = onClick,
    )

    @JvmStatic
    fun appGrid(onClick: () -> Unit): CabinBarElement =
        CabinBarButtonElement(
            CabinBarKeys.APP_GRID,
            CabinIcons.Apps,
            R.string.cabin_views_bar_app_grid,
            onClick = onClick,
        )

    @JvmStatic
    fun assistant(onClick: () -> Unit): CabinBarElement =
        CabinBarButtonElement(
            CabinBarKeys.ASSISTANT,
            CabinIcons.Mic,
            R.string.cabin_views_bar_assistant,
            onClick = onClick,
        )

    @JvmStatic
    fun controlCenter(onClick: () -> Unit): CabinBarElement = CabinBarButtonElement(
        CabinBarKeys.CONTROL_CENTER,
        CabinIcons.ControlCenter,
        R.string.cabin_views_bar_control_center,
        onClick = onClick,
    )

    @JvmStatic
    fun notifications(onClick: () -> Unit): CabinBarNotificationsElement = CabinBarNotificationsElement(onClick)

    @JvmStatic
    fun split(onClick: () -> Unit): CabinBarElement =
        CabinBarButtonElement(CabinBarKeys.SPLIT, CabinIcons.Split, R.string.cabin_views_bar_split, onClick = onClick)

    @JvmStatic
    fun volume(onClick: () -> Unit): CabinBarElement =
        CabinBarButtonElement(
            CabinBarKeys.VOLUME,
            CabinIcons.Volume,
            R.string.cabin_views_bar_volume,
            onClick = onClick,
        )

    @JvmStatic
    fun user(profile: CabinProfile, onClick: () -> Unit): CabinBarUserElement = CabinBarUserElement(profile, onClick)

    @JvmStatic
    fun dockSlot(id: String, icon: Drawable, label: CharSequence, onClick: () -> Unit): CabinBarElement =
        CabinBarDockSlotElement(id, icon, label, onClick)

    @JvmStatic
    fun extension(key: String, interaction: CabinInteraction, factory: (Context) -> View): CabinBarElement =
        CabinBarExtensionElement(key, interaction, factory)
}
