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
import android.graphics.drawable.Drawable
import android.text.TextUtils
import android.util.AttributeSet
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.annotation.VisibleForTesting
import dev.decoupled.cabin.foundation.kit.CabinKitDimens
import dev.decoupled.cabin.foundation.kit.CabinLauncherApp
import dev.decoupled.cabin.views.CabinFocus
import dev.decoupled.cabin.views.R
import dev.decoupled.cabin.views.compliance.CabinComplianceHost
import dev.decoupled.cabin.tokens.R as TokensR

/**
 * One launcher app: icon over a two-line label. It opens through the app's
 * gate ([CabinLauncherApp.interaction]); an app the Restriction Engine
 * holds, or one that is not available, stays visible but greyed, and says
 * why. The Views twin of the Compose `CabinAppIcon`.
 */
class CabinAppIconView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : LinearLayout(context, attrs, defStyleAttr) {

    private val gate = KitGate(this) { refresh() }
    private val icon = ImageView(context)
    private val label = TextView(context)
    private var app: CabinLauncherApp? = null
    private var onOpen: (() -> Unit)? = null

    init {
        orientation = VERTICAL
        gravity = Gravity.CENTER_HORIZONTAL
        isClickable = true
        isFocusable = true
        CabinFocus.installRing(this)
        val pad = px(CabinKitDimens.gapSm)
        setPadding(pad, pad, pad, pad)
        val edge = px(CabinKitDimens.APP_ICON)
        icon.importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
        addView(icon, LayoutParams(edge, edge))
        label.textSizeFrom(TokensR.dimen.cabin_type_role_body_size)
        label.maxLines = 2
        label.ellipsize = TextUtils.TruncateAt.END
        label.gravity = Gravity.CENTER
        label.importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
        val labelParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT)
        labelParams.topMargin = pad
        addView(label, labelParams)
        setOnClickListener { if (isActive) onOpen?.invoke() }
    }

    /** @param appIcon the app's icon; null shows a neutral placeholder */
    @JvmOverloads
    fun bind(app: CabinLauncherApp, onOpen: () -> Unit, appIcon: Drawable? = null) {
        this.app = app
        this.onOpen = onOpen
        label.text = app.label
        icon.setImageDrawable(
            appIcon ?: context.kitIcon(R.drawable.cabin_ic_apps, KitPalette(context).colors.onSurface),
        )
        refresh()
    }

    /** Uses [host] instead of the nearest installed one. */
    fun setCompliance(host: CabinComplianceHost?) = gate.setExplicit(host)

    /** True when a tap would open the app now. */
    val isActive: Boolean get() = app?.let { it.available && gate.allows(it.interaction) } ?: false

    override fun performClick(): Boolean = isActive && super.performClick()

    override fun getAccessibilityClassName(): CharSequence = Button::class.java.name

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        gate.onAttached()
    }

    override fun onDetachedFromWindow() {
        gate.onDetached()
        super.onDetachedFromWindow()
    }

    @VisibleForTesting
    internal fun why(): CharSequence? {
        val current = app ?: return null
        return when {
            !current.available -> context.getString(R.string.cabin_views_kit_app_unavailable)
            !gate.allows(current.interaction) -> context.getString(R.string.cabin_views_kit_when_parked)
            else -> null
        }
    }

    private fun refresh() {
        @Suppress("SENSELESS_COMPARISON")
        if (gate == null || label == null) return
        val p = KitPalette(context)
        val radius = p.shape.cornerMediumPx
        background = pressable(roundRect(android.graphics.Color.TRANSPARENT, radius), p.colors.onSurface, radius)
        label.setTextColor(p.colors.onSurface)
        contentDescription = listOfNotNull(app?.label, why()).joinToString(", ")
        alpha = if (isActive) 1f else CabinKitDimens.DISABLED_ALPHA
        isEnabled = isActive
    }
}

/**
 * App grid: [CabinAppIconView]s in equal columns, scrolling vertically.
 * Every app stays listed; blocked ones are greyed. The Views twin of the
 * Compose `CabinAppGrid`.
 */
class CabinAppGridView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : ScrollView(context, attrs, defStyleAttr) {

    private val grid = CabinGridView(context)
    private var host: CabinComplianceHost? = null
    private var icons: List<CabinAppIconView> = emptyList()

    init {
        addView(grid)
    }

    /**
     * @param columns icons per row
     * @param appIcon the icon for an app, or null for the placeholder
     */
    @JvmOverloads
    fun bind(
        apps: List<CabinLauncherApp>,
        onOpen: (String) -> Unit,
        columns: Int = DefaultColumns,
        appIcon: (CabinLauncherApp) -> Drawable? = { null },
    ) {
        icons = apps.map { app ->
            CabinAppIconView(context).apply {
                bind(app, { onOpen(app.id) }, appIcon(app))
                host?.let(::setCompliance)
            }
        }
        grid.bind(icons.size, columns) { icons[it] }
    }

    /** Uses [host] for every icon instead of the nearest installed one. */
    fun setCompliance(host: CabinComplianceHost?) {
        this.host = host
        icons.forEach { it.setCompliance(host) }
    }

    @get:VisibleForTesting
    internal val appIcons: List<View> get() = icons

    private companion object {
        const val DefaultColumns = 6
    }
}
