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

package dev.decoupled.cabin.catalog.kit

import android.content.Context
import android.view.View
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.dp
import dev.decoupled.cabin.compliance.CabinInteraction
import dev.decoupled.cabin.compose.kit.CabinProfileAvatar
import dev.decoupled.cabin.compose.kit.CabinProfileCard
import dev.decoupled.cabin.compose.kit.CabinProfileMetrics
import dev.decoupled.cabin.compose.kit.CabinProfileSwitcher
import dev.decoupled.cabin.compose.kit.CabinRadioGroup
import dev.decoupled.cabin.compose.kit.CabinSetupScaffold
import dev.decoupled.cabin.foundation.user.CabinKeyguardAction
import dev.decoupled.cabin.foundation.user.CabinKeyguardMethod
import dev.decoupled.cabin.foundation.user.CabinKeyguardState
import dev.decoupled.cabin.foundation.user.CabinProfile
import dev.decoupled.cabin.foundation.user.CabinProfileAction
import dev.decoupled.cabin.foundation.user.CabinProfileSwitcherState
import dev.decoupled.cabin.foundation.user.CabinSetupAction
import dev.decoupled.cabin.foundation.user.CabinSetupStep
import dev.decoupled.cabin.views.kit.CabinKeyguardView
import dev.decoupled.cabin.views.kit.CabinProfileAvatarView
import dev.decoupled.cabin.views.kit.CabinProfileCardView
import dev.decoupled.cabin.views.kit.CabinProfileSwitcherView
import dev.decoupled.cabin.views.kit.CabinRadioGroupView
import dev.decoupled.cabin.views.kit.CabinSetupScaffoldView

private val Alex = CabinProfile("alex", "Alex Morgan")
private val Sam = CabinProfile("sam", "Sam Lee")
private val Guest = CabinProfile("guest", "Guest", isGuest = true)
private val Switcher = CabinProfileSwitcherState(listOf(Alex, Sam, Guest), currentId = "alex", canAddProfile = true)
private val Steps = listOf(
    CabinSetupStep("language", "Choose a language"),
    CabinSetupStep("wifi", "Connect to Wi-Fi", skippable = true),
    CabinSetupStep("profile", "Create your profile", nextLabel = "Finish"),
)
private val SetupLanguages = listOf("English", "Deutsch", "Français")
private const val SetupHeight = 420

private fun CabinProfileSwitcherState.reduce(action: CabinProfileAction) = when (action) {
    is CabinProfileAction.Switch -> copy(currentId = action.id)
    CabinProfileAction.StartGuest -> copy(currentId = "guest")
    CabinProfileAction.AddProfile -> this
}

private fun step(index: Int, action: CabinSetupAction) = when (action) {
    CabinSetupAction.Back -> (index - 1).coerceAtLeast(0)
    CabinSetupAction.Next, CabinSetupAction.Skip -> (index + 1).coerceAtMost(Steps.lastIndex)
}

/** Specimens for the "Users and setup" catalog section. */
internal fun userSpecimens(): List<KitSpecimen> = listOf(
    KitSpecimen("CabinProfileSwitcher", width = KitSpecimenSize.Wide, views = ::switcherViews) {
        var state by remember { mutableStateOf(Switcher) }
        CabinProfileSwitcher(state, onAction = { state = state.reduce(it) })
    },
    KitSpecimen("CabinProfileCard", views = ::profileCardViews) {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            CabinProfileCard(Alex, subtitle = "Driver profile")
            CabinProfileCard(Guest)
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
                CabinProfileAvatar(Alex)
                CabinProfileAvatar(Sam, size = CabinProfileMetrics.avatarLarge)
                CabinProfileAvatar(null)
            }
        }
    },
    KitSpecimen("CabinKeyguard", width = KitSpecimenSize.Wide, views = ::keyguardViews, compose = null),
    KitSpecimen("CabinSetupScaffold", height = SetupHeight.dp, views = ::setupViews) {
        var index by remember { mutableIntStateOf(0) }
        var language by remember { mutableStateOf(SetupLanguages[0]) }
        CabinSetupScaffold(Steps, index, onAction = { index = step(index, it) }) {
            CabinRadioGroup(SetupLanguages, language, { language = it }, CabinInteraction.ParkedOnly, label = { it })
        }
    },
)

private fun switcherViews(c: Context): View = CabinProfileSwitcherView(c).apply {
    fun bindTo(state: CabinProfileSwitcherState) {
        bind(state, onAction = { bindTo(state.reduce(it)) })
    }
    bindTo(Switcher)
}

private fun profileCardViews(c: Context): View = c.kitColumn(
    CabinProfileCardView(c).apply { bind(Alex, "Driver profile") },
    CabinProfileCardView(c).apply { bind(Guest) },
    c.kitRow(
        CabinProfileAvatarView(c).apply { bind(Alex) },
        CabinProfileAvatarView(c).apply {
            sizeDp = dev.decoupled.cabin.foundation.kit.CabinKitDimens.AVATAR_LARGE
            bind(Sam)
        },
        CabinProfileAvatarView(c).apply { bind(null) },
    ),
)

private fun keyguardViews(c: Context): View {
    val pin = CabinKeyguardView(c)
    fun bindPin(state: CabinKeyguardState) {
        pin.bind(state, onAction = { action ->
            bindPin(
                when (action) {
                    is CabinKeyguardAction.Digit -> state.copy(entered = (state.entered + 1).coerceAtMost(state.pinCells), error = false)
                    CabinKeyguardAction.Delete -> state.copy(entered = (state.entered - 1).coerceAtLeast(0))
                    else -> state.copy(entered = 0)
                },
            )
        })
    }
    bindPin(CabinKeyguardState(CabinKeyguardMethod.Pin, entered = 2, pinLength = 4, profile = Alex))
    val pattern = CabinKeyguardView(c).apply {
        bind(CabinKeyguardState(CabinKeyguardMethod.Pattern, error = true, profile = Sam), onAction = {})
    }
    return c.kitColumn(pin, pattern, gapDp = 32)
}

private fun setupViews(c: Context): View = CabinSetupScaffoldView(c).apply {
    val languages = CabinRadioGroupView(c)
    fun bindLanguage(i: Int) {
        languages.bind(SetupLanguages, i, onSelect = { bindLanguage(it) }, interaction = CabinInteraction.ParkedOnly)
    }
    bindLanguage(0)
    contentSlot.addView(languages)
    fun bindAt(index: Int) {
        bind(Steps, index, onAction = { bindAt(step(index, it)) })
    }
    bindAt(0)
}
