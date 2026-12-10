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

package dev.decoupled.cabin.compose.kit

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.decoupled.cabin.compliance.CabinInteraction
import dev.decoupled.cabin.compliance.GateDisposition
import dev.decoupled.cabin.compose.R
import dev.decoupled.cabin.compose.theme.CabinTheme
import dev.decoupled.cabin.foundation.kit.CabinKitDimens
import dev.decoupled.cabin.foundation.user.CabinProfile
import dev.decoupled.cabin.foundation.user.CabinProfileAction
import dev.decoupled.cabin.foundation.user.CabinProfileSwitcherState
import dev.decoupled.cabin.foundation.user.cabinInitials

/** Profile avatar: initials in a circle, or the person icon for a guest. Decorative. */
@Composable
fun CabinProfileAvatar(
    profile: CabinProfile?,
    modifier: Modifier = Modifier,
    size: Dp = CabinProfileMetrics.avatar,
) {
    val look = CabinTheme.look
    Box(
        modifier
            .size(size)
            .clip(CircleShape)
            .background(look.colors.primaryContainer)
            .clearAndSetSemantics {},
        contentAlignment = Alignment.Center,
    ) {
        val initials = profile?.takeUnless { it.isGuest }?.let { cabinInitials(it.name) }.orEmpty()
        if (initials.isNotEmpty()) {
            Text(initials, style = look.type.title, color = look.colors.onPrimaryContainer)
        } else {
            Icon(
                CabinIcons.Person,
                contentDescription = null,
                tint = look.colors.onPrimaryContainer,
                modifier = Modifier.size(size / 2),
            )
        }
    }
}

/** Current profile: avatar, name and an optional second line. Read-only (`Glance`). */
@Composable
fun CabinProfileCard(
    profile: CabinProfile,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
) {
    val look = CabinTheme.look
    val name = if (profile.isGuest) stringResource(R.string.cabin_kit_profile_guest) else profile.name
    Row(
        modifier.semantics(mergeDescendants = true) {},
        horizontalArrangement = Arrangement.spacedBy(CabinKitMetrics.gapMd),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CabinProfileAvatar(profile)
        Column(verticalArrangement = Arrangement.spacedBy(CabinKitMetrics.gapXs)) {
            Text(name, style = look.type.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            subtitle?.let {
                Text(
                    it,
                    style = look.type.body,
                    color = look.colors.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/**
 * Profile switcher: one tile per profile with the current one marked, then
 * the guest entry the CDD requires, then "Add profile" when allowed.
 * Switching is `NavigateSimple`; adding is setup, gated `ParkedOnly`.
 */
@Composable
fun CabinProfileSwitcher(
    state: CabinProfileSwitcherState,
    onAction: (CabinProfileAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val guest = state.profiles.firstOrNull { it.isGuest }
    Row(
        modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(CabinKitMetrics.gapLg),
    ) {
        state.profiles.filterNot { it.isGuest }.forEach { profile ->
            ProfileTile(
                label = profile.name,
                selected = profile.id == state.currentId,
                interaction = CabinInteraction.NavigateSimple,
                onClick = { onAction(CabinProfileAction.Switch(profile.id)) },
            ) { CabinProfileAvatar(profile, size = CabinProfileMetrics.avatarLarge) }
        }
        ProfileTile(
            label = stringResource(R.string.cabin_kit_profile_guest),
            selected = guest != null && guest.id == state.currentId,
            interaction = CabinInteraction.NavigateSimple,
            onClick = { onAction(guest?.let { CabinProfileAction.Switch(it.id) } ?: CabinProfileAction.StartGuest) },
        ) { CabinProfileAvatar(guest ?: CabinProfile("", "", isGuest = true), size = CabinProfileMetrics.avatarLarge) }
        if (state.canAddProfile) {
            ProfileTile(
                label = stringResource(R.string.cabin_kit_profile_add),
                selected = false,
                interaction = CabinInteraction.ParkedOnly,
                onClick = { onAction(CabinProfileAction.AddProfile) },
            ) { IconWell(CabinIcons.PersonAdd) }
        }
    }
}

@Composable
private fun ProfileTile(
    label: String,
    selected: Boolean,
    interaction: CabinInteraction,
    onClick: () -> Unit,
    avatar: @Composable () -> Unit,
) {
    val look = CabinTheme.look
    val enabled = cabinGate(interaction) == GateDisposition.Allow
    val description = if (selected) stringResource(R.string.cabin_kit_profile_current, label) else label
    Surface(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier
            .cabinFocusIndication(look.shapes.large)
            .width(CabinProfileMetrics.tile)
            .semantics {
                contentDescription = description
                this.selected = selected
            },
        shape = look.shapes.large,
        color = Color.Transparent,
        border = if (selected) BorderStroke(CabinKitMetrics.outlineStroke, look.colors.primary) else null,
        contentColor = if (enabled) look.colors.onSurface else look.colors.onSurface.copy(alpha = DisabledAlpha),
    ) {
        Column(
            Modifier.padding(CabinKitMetrics.gapMd),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(CabinKitMetrics.gapSm),
        ) {
            avatar()
            Text(
                label,
                style = look.type.body,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun IconWell(icon: ImageVector) {
    val look = CabinTheme.look
    Box(
        Modifier
            .size(CabinProfileMetrics.avatarLarge)
            .clip(CircleShape)
            .border(CabinKitMetrics.outlineStroke, look.colors.outline, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(CabinProfileMetrics.avatarLarge / 2))
    }
}

/** Sizes of the profile pieces. */
object CabinProfileMetrics {
    val avatar: Dp = CabinKitDimens.AVATAR.dp
    val avatarLarge: Dp = CabinKitDimens.AVATAR_LARGE.dp

    /** Switcher tile width: the large avatar plus padding on both sides. */
    val tile: Dp = (CabinKitDimens.AVATAR_LARGE + CabinKitDimens.gapMd * 2 + CabinKitDimens.gapXl).dp
}
