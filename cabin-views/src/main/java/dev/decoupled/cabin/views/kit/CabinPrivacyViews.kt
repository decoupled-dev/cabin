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
import android.widget.Button
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import androidx.annotation.VisibleForTesting
import dev.decoupled.cabin.compliance.CabinInteraction
import dev.decoupled.cabin.foundation.kit.CabinKitDimens
import dev.decoupled.cabin.views.CabinFocus
import dev.decoupled.cabin.views.R
import dev.decoupled.cabin.views.compliance.CabinComplianceHost

/**
 * Privacy chip for the status bar: visible while the microphone or camera
 * is in use, gone otherwise. Tapping opens the privacy panel
 * (`StatusDeepLinkInformational`). The visible pill is small; the touch
 * target keeps the Cabin minimum. The Views twin of the Compose
 * `CabinPrivacyChip`.
 */
class CabinPrivacyChipView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : FrameLayout(context, attrs, defStyleAttr) {

    private val gate = KitGate(this) { refresh() }
    private val pill = LinearLayout(context)
    private val mic = ImageView(context)
    private val camera = ImageView(context)
    private var onClick: () -> Unit = {}

    init {
        isClickable = true
        isFocusable = true
        CabinFocus.installRing(this)
        val p = KitPalette(context)
        pill.orientation = LinearLayout.HORIZONTAL
        pill.gravity = Gravity.CENTER_VERTICAL
        val gapMd = px(CabinKitDimens.gapMd)
        val gapXs = px(CabinKitDimens.gapXs)
        pill.setPadding(gapMd, gapXs, gapMd, gapXs)
        val edge = px(CabinKitDimens.iconMd)
        mic.setImageDrawable(context.kitIcon(R.drawable.cabin_ic_mic, p.look.onPrimaryContainer))
        camera.setImageDrawable(context.kitIcon(R.drawable.cabin_ic_camera, p.look.onPrimaryContainer))
        pill.addView(mic, LinearLayout.LayoutParams(edge, edge))
        pill.addView(camera, LinearLayout.LayoutParams(edge, edge).apply { marginStart = gapXs })
        addView(pill, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT, Gravity.CENTER))
        setOnClickListener { if (isActive) onClick() }
        bind(microphone = false, camera = false) {}
    }

    fun bind(microphone: Boolean, camera: Boolean, onClick: () -> Unit) {
        this.onClick = onClick
        mic.visibility = if (microphone) VISIBLE else GONE
        this.camera.visibility = if (camera) VISIBLE else GONE
        val cameraParams = this.camera.layoutParams as LinearLayout.LayoutParams
        cameraParams.marginStart = if (microphone) px(CabinKitDimens.gapXs) else 0
        visibility = if (microphone || camera) VISIBLE else GONE
        contentDescription = when {
            microphone && camera -> context.getString(R.string.cabin_views_kit_privacy_both)
            microphone -> context.getString(R.string.cabin_views_kit_privacy_mic)
            camera -> context.getString(R.string.cabin_views_kit_privacy_camera)
            else -> null
        }
        refresh()
    }

    /** Uses [host] instead of the nearest installed one. */
    fun setCompliance(host: CabinComplianceHost?) = gate.setExplicit(host)

    /** True when a tap would open the privacy panel now. */
    val isActive: Boolean get() = gate.allows(CabinInteraction.StatusDeepLinkInformational)

    override fun performClick(): Boolean = isActive && super.performClick()

    override fun getAccessibilityClassName(): CharSequence = Button::class.java.name

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        @Suppress("SENSELESS_COMPARISON")
        val min = if (gate == null) 0 else gate.touchMinPx()
        minimumWidth = min
        minimumHeight = min
        super.onMeasure(widthMeasureSpec, heightMeasureSpec)
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        gate.onAttached()
    }

    override fun onDetachedFromWindow() {
        gate.onDetached()
        super.onDetachedFromWindow()
    }

    @get:VisibleForTesting
    internal val showsMic: Boolean get() = mic.visibility == VISIBLE

    @get:VisibleForTesting
    internal val showsCamera: Boolean get() = camera.visibility == VISIBLE

    private fun refresh() {
        @Suppress("SENSELESS_COMPARISON")
        if (gate == null || pill == null) return
        val p = KitPalette(context)
        val radius = px(CabinKitDimens.touchMin) / 2f
        pill.background = roundRect(p.look.primaryContainer, radius)
        background = pressable(roundRect(android.graphics.Color.TRANSPARENT, radius), p.colors.onSurface, radius)
        isEnabled = isActive
    }
}
