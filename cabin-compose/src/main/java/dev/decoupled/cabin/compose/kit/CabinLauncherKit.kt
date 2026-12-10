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

import androidx.compose.foundation.Image
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.decoupled.cabin.compliance.CabinInteraction
import dev.decoupled.cabin.compliance.GateDisposition
import dev.decoupled.cabin.compose.R
import dev.decoupled.cabin.compose.theme.CabinTheme
import dev.decoupled.cabin.foundation.kit.CabinKitDimens
import dev.decoupled.cabin.foundation.kit.CabinLauncherApp
import dev.decoupled.cabin.foundation.kit.CabinRecentTask
import dev.decoupled.cabin.foundation.kit.CabinRecentTaskAction

/**
 * One launcher app: icon over a two-line label. It opens through the app's
 * gate ([CabinLauncherApp.interaction]); an app the Restriction Engine
 * holds, or one that is not available, stays visible but greyed, and says
 * why.
 *
 * @param icon the app's icon; null shows a neutral placeholder
 */
@Composable
fun CabinAppIcon(
    app: CabinLauncherApp,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
    icon: Painter? = null,
) {
    val look = CabinTheme.look
    val allowed = cabinGate(app.interaction) == GateDisposition.Allow
    val enabled = allowed && app.available
    val why = when {
        !app.available -> stringResource(R.string.cabin_kit_app_unavailable)
        !allowed -> stringResource(R.string.cabin_kit_when_parked)
        else -> null
    }
    Surface(
        onClick = onOpen,
        enabled = enabled,
        modifier = modifier
            .cabinFocusIndication(look.shapes.medium)
            .semantics(mergeDescendants = true) {
                role = Role.Button
                if (why != null) stateDescription = why
            },
        shape = look.shapes.medium,
        color = Color.Transparent,
        contentColor = if (enabled) look.colors.onSurface else look.colors.onSurface.copy(alpha = DisabledAlpha),
    ) {
        Column(
            Modifier.padding(CabinKitMetrics.gapSm),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(CabinKitMetrics.gapSm),
        ) {
            val iconAlpha = if (enabled) 1f else DisabledAlpha
            if (icon != null) {
                val iconSize = Modifier.size(CabinLauncherMetrics.appIcon)
                Image(icon, contentDescription = null, modifier = iconSize, alpha = iconAlpha)
            } else {
                Icon(CabinIcons.Apps, contentDescription = null, modifier = Modifier.size(CabinLauncherMetrics.appIcon))
            }
            Text(
                app.label,
                style = look.type.body,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
        }
    }
}

/**
 * App grid: [CabinAppIcon]s in [columns] equal columns, scrolling
 * vertically. Every app stays listed; blocked ones are greyed.
 */
@Composable
fun CabinAppGrid(
    apps: List<CabinLauncherApp>,
    onOpen: (String) -> Unit,
    modifier: Modifier = Modifier,
    columns: Int = DefaultAppColumns,
    icon: (CabinLauncherApp) -> Painter? = { null },
) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(columns),
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(CabinKitMetrics.gapMd),
        verticalArrangement = Arrangement.spacedBy(CabinKitMetrics.gapMd),
    ) {
        items(apps, key = { it.id }) { app -> CabinAppIcon(app, { onOpen(app.id) }, icon = icon(app)) }
    }
}

private const val DefaultAppColumns = 6

/**
 * Recent tasks as a row of cards, newest first: a tap returns to the task,
 * the close button removes it. Both are `NavigateSimple`.
 *
 * @param preview optional content above each label, such as a snapshot
 */
@Composable
fun CabinRecentsSwitcher(
    tasks: List<CabinRecentTask>,
    onAction: (CabinRecentTaskAction) -> Unit,
    modifier: Modifier = Modifier,
    preview: (@Composable (CabinRecentTask) -> Unit)? = null,
) {
    val look = CabinTheme.look
    Row(
        modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(CabinKitMetrics.gapLg),
    ) {
        tasks.forEach { task ->
            CabinCard(
                Modifier.width(CabinLauncherMetrics.recentTaskWidth),
                onClick = { onAction(CabinRecentTaskAction.Open(task.id)) },
                interaction = CabinInteraction.NavigateSimple,
            ) {
                preview?.invoke(task)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        task.label,
                        style = look.type.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    CabinIconButton(
                        CabinIcons.Close,
                        stringResource(R.string.cabin_kit_recents_dismiss, task.label),
                        { onAction(CabinRecentTaskAction.Dismiss(task.id)) },
                        CabinInteraction.NavigateSimple,
                        style = CabinButtonStyle.Plain,
                    )
                }
            }
        }
    }
}

/**
 * A launcher suggestion: what to do and why ("Navigate home · Usually at
 * this time"). A tap acts on it (`NavigateSimple`); the optional close
 * button dismisses it.
 */
@Composable
fun CabinSuggestionCard(
    title: String,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
    reason: String? = null,
    icon: ImageVector? = null,
    onDismiss: (() -> Unit)? = null,
) {
    val look = CabinTheme.look
    CabinCard(modifier.fillMaxWidth(), onClick = onOpen, interaction = CabinInteraction.NavigateSimple) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(CabinKitMetrics.gapMd),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            icon?.let {
                val iconSize = Modifier.size(CabinKitMetrics.iconLg)
                Icon(it, contentDescription = null, tint = look.colors.primary, modifier = iconSize)
            }
            Column(Modifier.weight(1f)) {
                Text(title, style = look.type.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                reason?.let {
                    Text(
                        it,
                        style = look.type.body,
                        color = look.colors.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            onDismiss?.let { dismiss ->
                CabinIconButton(
                    CabinIcons.Close,
                    stringResource(R.string.cabin_kit_suggestion_dismiss),
                    dismiss,
                    CabinInteraction.NavigateSimple,
                    style = CabinButtonStyle.Plain,
                )
            }
        }
    }
}

/** Sizes of the launcher pieces. */
object CabinLauncherMetrics {
    val appIcon: Dp = CabinKitDimens.APP_ICON.dp
    val recentTaskWidth: Dp = CabinKitDimens.RECENT_TASK_WIDTH.dp
}
