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

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import dev.decoupled.cabin.compliance.CabinInteraction
import dev.decoupled.cabin.compliance.GateDisposition
import dev.decoupled.cabin.compose.R
import dev.decoupled.cabin.compose.theme.CabinTheme

// The CabinPreference family: settings rows with car-ui-lib preference parity
// (CarUiPreference and its subclasses). Every row that does something takes a
// CabinInteraction, so each one is UX-restrictable: when the Restriction
// Engine blocks it the row dims, ignores taps and shows a lock with
// "Available when parked" in place of car-ui-lib's restricted toast.
// State is hoisted: the caller owns the values and persists them.

// ---------------------------------------------------------------- basic

/**
 * Basic preference row (car-ui-lib `CarUiPreference`). With [onClick] it
 * opens something and shows a chevron, or [value] when given; without it the
 * row is read-only.
 *
 * @param interaction what [onClick] does, for the Restriction Engine;
 *   required when [onClick] is set
 * @param value current value shown at the end ("English", "12 km")
 */
@Composable
fun CabinPreference(
    title: String,
    modifier: Modifier = Modifier,
    summary: String? = null,
    icon: ImageVector? = null,
    value: String? = null,
    onClick: (() -> Unit)? = null,
    interaction: CabinInteraction? = null,
) {
    val trailing = when {
        value != null -> CabinListItemTrailing.Text(value)
        onClick != null -> CabinListItemTrailing.Chevron
        else -> CabinListItemTrailing.None
    }
    CabinListItem(
        headline = title,
        trailing = trailing,
        modifier = modifier,
        supporting = summary,
        leadingIcon = icon,
        onClick = onClick,
        interaction = interaction,
        maxLines = PreferenceMaxLines,
    )
}

/** Group heading above related preferences (`PreferenceCategory`). */
@Composable
fun CabinPreferenceCategory(
    title: String,
    modifier: Modifier = Modifier,
) {
    CabinListHeader(title = title, modifier = modifier)
}

// ---------------------------------------------------------------- toggles

/** On/off preference; the whole row toggles (car-ui-lib `CarUiSwitchPreference`). */
@Composable
fun CabinSwitchPreference(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    interaction: CabinInteraction,
    modifier: Modifier = Modifier,
    summary: String? = null,
    icon: ImageVector? = null,
) {
    CabinListItem(
        headline = title,
        trailing = CabinListItemTrailing.Switch(checked, onCheckedChange),
        modifier = modifier,
        supporting = summary,
        leadingIcon = icon,
        interaction = interaction,
        maxLines = PreferenceMaxLines,
    )
}

/**
 * One choice of a group the caller manages (car-ui-lib
 * `CarUiRadioButtonPreference`). [onClick] selects it.
 */
@Composable
fun CabinRadioPreference(
    title: String,
    selected: Boolean,
    onClick: () -> Unit,
    interaction: CabinInteraction,
    modifier: Modifier = Modifier,
    summary: String? = null,
    icon: ImageVector? = null,
) {
    CabinListItem(
        headline = title,
        trailing = CabinListItemTrailing.Radio(selected),
        modifier = modifier,
        supporting = summary,
        leadingIcon = icon,
        onClick = onClick,
        interaction = interaction,
        maxLines = PreferenceMaxLines,
    )
}

/**
 * Master switch at the top of a settings page that turns a whole feature on
 * or off (car-ui-lib `CarUiPrimarySwitchPreference`). Larger than a row and
 * filled with the primary container while on. The whole bar toggles.
 */
@Composable
fun CabinPrimarySwitchPreference(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    interaction: CabinInteraction,
    modifier: Modifier = Modifier,
) {
    val look = CabinTheme.look
    val enabled = cabinGate(interaction) == GateDisposition.Allow
    val shape = look.shapes.large
    val state = stringResource(if (checked) R.string.cabin_kit_state_on else R.string.cabin_kit_state_off)
    Surface(
        checked = checked,
        onCheckedChange = onCheckedChange,
        enabled = enabled,
        modifier = modifier
            .fillMaxWidth()
            .cabinFocusIndication(shape)
            .semantics {
                role = Role.Switch
                stateDescription = state
            },
        shape = shape,
        color = if (checked) look.colors.primaryContainer else look.colors.surfaceHigh,
        contentColor = if (checked) look.colors.onPrimaryContainer else look.colors.onSurface,
    ) {
        Row(
            modifier = Modifier
                .heightIn(min = CabinKitMetrics.listItemMin + CabinKitMetrics.gapMd)
                .padding(horizontal = CabinKitMetrics.gapXl, vertical = CabinKitMetrics.gapSm),
            horizontalArrangement = Arrangement.spacedBy(CabinKitMetrics.gapLg),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                title,
                modifier = Modifier
                    .weight(1f)
                    .alpha(if (enabled) 1f else DisabledAlpha),
                style = look.type.title,
                maxLines = PreferenceMaxLines,
                overflow = TextOverflow.Ellipsis,
            )
            CabinSwitch(checked = checked, onCheckedChange = null, interaction = interaction)
        }
    }
}

// ---------------------------------------------------------------- choices

/**
 * Single choice from a list, picked in a dialog (car-ui-lib
 * `CarUiListPreference`). The row shows the current entry as its summary;
 * the dialog applies the new choice on confirm.
 *
 * @param selectedIndex index into [entries], or -1 for none
 * @param interaction what choosing does; gates the row and the confirm action
 */
@Composable
fun CabinListPreference(
    title: String,
    entries: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    interaction: CabinInteraction,
    modifier: Modifier = Modifier,
    summary: String? = entries.getOrNull(selectedIndex),
    icon: ImageVector? = null,
    dialogTitle: String = title,
) {
    require(selectedIndex in -1 until entries.size) { "selectedIndex out of range" }
    var open by rememberSaveable { mutableStateOf(false) }
    CabinPreference(
        title = title,
        modifier = modifier,
        summary = summary,
        icon = icon,
        onClick = { open = true },
        interaction = interaction,
    )
    if (open) {
        var pending by rememberSaveable { mutableStateOf(selectedIndex) }
        PreferenceDialog(
            title = dialogTitle,
            interaction = interaction,
            onConfirm = {
                open = false
                if (pending != selectedIndex && pending >= 0) onSelect(pending)
            },
            onDismiss = { open = false },
        ) {
            entries.forEachIndexed { index, entry ->
                CabinListItem(
                    headline = entry,
                    trailing = CabinListItemTrailing.Radio(index == pending),
                    onClick = { pending = index },
                    interaction = interaction,
                    maxLines = PreferenceMaxLines,
                )
            }
        }
    }
}

/**
 * Several choices from a list, picked in a dialog (car-ui-lib
 * `CarUiMultiSelectListPreference`). The row's summary lists the chosen
 * entries; the dialog applies the new set on confirm.
 *
 * @param selected indexes into [entries]
 */
@Composable
fun CabinMultiSelectListPreference(
    title: String,
    entries: List<String>,
    selected: Set<Int>,
    onSelectedChange: (Set<Int>) -> Unit,
    interaction: CabinInteraction,
    modifier: Modifier = Modifier,
    summary: String? = selected.sorted().mapNotNull { entries.getOrNull(it) }.joinToString().ifEmpty { null },
    icon: ImageVector? = null,
    dialogTitle: String = title,
) {
    require(selected.all { it in entries.indices }) { "selected holds an index outside entries" }
    var open by rememberSaveable { mutableStateOf(false) }
    CabinPreference(
        title = title,
        modifier = modifier,
        summary = summary,
        icon = icon,
        onClick = { open = true },
        interaction = interaction,
    )
    if (open) {
        var pending by remember { mutableStateOf(selected) }
        PreferenceDialog(
            title = dialogTitle,
            interaction = interaction,
            onConfirm = {
                open = false
                if (pending != selected) onSelectedChange(pending)
            },
            onDismiss = { open = false },
        ) {
            entries.forEachIndexed { index, entry ->
                CabinListItem(
                    headline = entry,
                    trailing = CabinListItemTrailing.Checkbox(index in pending) { on ->
                        pending = if (on) pending + index else pending - index
                    },
                    interaction = interaction,
                    maxLines = PreferenceMaxLines,
                )
            }
        }
    }
}

/**
 * Single choice from a short list, picked in a [CabinMenu] anchored to the
 * row (car-ui-lib `CarUiDropDownPreference`). Choosing applies at once. Use
 * [CabinListPreference] when there are more entries than a menu shows.
 */
@Composable
fun CabinDropDownPreference(
    title: String,
    entries: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    interaction: CabinInteraction,
    modifier: Modifier = Modifier,
    summary: String? = null,
    icon: ImageVector? = null,
) {
    require(selectedIndex in -1 until entries.size) { "selectedIndex out of range" }
    var open by remember { mutableStateOf(false) }
    Box(modifier) {
        CabinPreference(
            title = title,
            summary = summary,
            icon = icon,
            value = entries.getOrNull(selectedIndex),
            onClick = { open = true },
            interaction = interaction,
        )
        CabinMenu(
            expanded = open,
            onDismissRequest = { open = false },
            items = entries.mapIndexed { index, entry ->
                CabinMenuItem(
                    label = entry,
                    onClick = {
                        open = false
                        if (index != selectedIndex) onSelect(index)
                    },
                    icon = if (index == selectedIndex) CabinIcons.Check else null,
                )
            },
            interaction = interaction,
        )
    }
}

// ---------------------------------------------------------------- entry

/**
 * Text value edited in a dialog (car-ui-lib `CarUiEditTextPreference`). The
 * row shows the value as its summary. The dialog's field is gated as
 * `OpenKeyboard`, so while typing is not allowed it stays read-only and the
 * confirm action does nothing new.
 *
 * @param interaction what opening the editor does, for the Restriction Engine
 */
@Composable
fun CabinEditTextPreference(
    title: String,
    value: String,
    onValueChange: (String) -> Unit,
    interaction: CabinInteraction,
    modifier: Modifier = Modifier,
    summary: String? = value.ifEmpty { null },
    icon: ImageVector? = null,
    dialogTitle: String = title,
    placeholder: String? = null,
    maxLength: Int? = null,
) {
    var open by rememberSaveable { mutableStateOf(false) }
    CabinPreference(
        title = title,
        modifier = modifier,
        summary = summary,
        icon = icon,
        onClick = { open = true },
        interaction = interaction,
    )
    if (open) {
        var pending by rememberSaveable { mutableStateOf(value) }
        PreferenceDialog(
            title = dialogTitle,
            interaction = interaction,
            onConfirm = {
                open = false
                if (pending != value) onValueChange(pending)
            },
            onDismiss = { open = false },
        ) {
            CabinTextField(
                value = pending,
                onValueChange = { pending = it },
                interaction = CabinInteraction.OpenKeyboard,
                placeholder = placeholder,
                maxLength = maxLength,
            )
        }
    }
}

/**
 * Value on a range, adjusted inline with a [CabinSlider] under the title
 * (car-ui-lib `CarUiSeekBarDialogPreference`, without the extra dialog).
 *
 * @param valueText formatted value shown at the end of the track
 */
@Composable
fun CabinSeekBarPreference(
    title: String,
    value: Float,
    onValueChange: (Float) -> Unit,
    interaction: CabinInteraction,
    modifier: Modifier = Modifier,
    summary: String? = null,
    icon: ImageVector? = null,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    steps: Int = 0,
    valueText: String? = null,
    onValueChangeFinished: (() -> Unit)? = null,
) {
    val look = CabinTheme.look
    val alpha = if (cabinGate(interaction) == GateDisposition.Allow) 1f else DisabledAlpha
    Column(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = CabinKitMetrics.listItemMin)
            .padding(horizontal = CabinKitMetrics.gapLg, vertical = CabinKitMetrics.gapSm),
    ) {
        Column(Modifier.alpha(alpha)) {
            Text(title, style = look.type.titleSmall, maxLines = PreferenceMaxLines, overflow = TextOverflow.Ellipsis)
            if (summary != null) {
                Text(
                    summary,
                    style = look.type.body,
                    color = look.colors.onSurfaceVariant,
                    maxLines = PreferenceMaxLines,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        CabinSlider(
            value = value,
            onValueChange = onValueChange,
            interaction = interaction,
            contentDescription = title,
            valueRange = valueRange,
            steps = steps,
            icon = icon,
            valueText = valueText,
            onValueChangeFinished = onValueChangeFinished,
        )
    }
}

// ---------------------------------------------------------------- footer

/**
 * Explanatory text at the end of a settings page (car-ui-lib
 * `CarUiFooterPreference`). Not interactive.
 */
@Composable
fun CabinFooterPreference(
    text: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = CabinIcons.Info,
) {
    val look = CabinTheme.look
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = CabinKitMetrics.gapLg, vertical = CabinKitMetrics.gapMd)
            .semantics(mergeDescendants = true) {},
        horizontalArrangement = Arrangement.spacedBy(CabinKitMetrics.gapMd),
    ) {
        if (icon != null) {
            Icon(
                icon,
                contentDescription = null,
                tint = look.colors.onSurfaceMuted,
                modifier = Modifier.size(CabinKitMetrics.iconMd),
            )
        }
        Text(text, style = look.type.body, color = look.colors.onSurfaceVariant)
    }
}

// ---------------------------------------------------------------- two-action

/** The second control of a [CabinTwoActionPreference]. */
@Immutable
sealed interface CabinPreferenceSecondary {
    /** Icon button (car-ui-lib `CarUiTwoActionIconPreference`). */
    data class Icon(
        val icon: ImageVector,
        val description: String,
        val onClick: () -> Unit,
    ) : CabinPreferenceSecondary

    /** Switch (car-ui-lib `CarUiTwoActionSwitchPreference`). */
    data class Switch(
        val checked: Boolean,
        val onCheckedChange: (Boolean) -> Unit,
        val description: String,
    ) : CabinPreferenceSecondary

    /** Text button (car-ui-lib `CarUiTwoActionTextPreference`). */
    data class Text(val label: String, val onClick: () -> Unit) : CabinPreferenceSecondary
}

/**
 * Row with a main action and a separate second control behind a divider
 * (car-ui-lib `CarUiTwoActionPreference` and its icon, switch and text
 * variants). With [secondary] null it is the plain variant: the second
 * control is hidden and the row looks like a [CabinPreference].
 *
 * @param interaction what [onClick] does
 * @param secondaryInteraction what the second control does; gated on its own
 */
@Composable
fun CabinTwoActionPreference(
    title: String,
    secondary: CabinPreferenceSecondary?,
    interaction: CabinInteraction,
    modifier: Modifier = Modifier,
    summary: String? = null,
    icon: ImageVector? = null,
    onClick: (() -> Unit)? = null,
    secondaryInteraction: CabinInteraction = interaction,
) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        CabinPreference(
            title = title,
            modifier = Modifier.weight(1f),
            summary = summary,
            icon = icon,
            onClick = onClick,
            interaction = if (onClick != null) interaction else null,
        )
        if (secondary != null) {
            Box(
                Modifier
                    .padding(horizontal = CabinKitMetrics.gapSm)
                    .width(CabinKitMetrics.hairline)
                    .height(CabinKitMetrics.iconWell)
                    .background(CabinTheme.look.colors.outline),
            )
            SecondaryControl(secondary, secondaryInteraction)
        }
    }
}

@Composable
private fun SecondaryControl(secondary: CabinPreferenceSecondary, interaction: CabinInteraction) {
    when (secondary) {
        is CabinPreferenceSecondary.Icon -> CabinIconButton(
            icon = secondary.icon,
            contentDescription = secondary.description,
            onClick = secondary.onClick,
            interaction = interaction,
            style = CabinButtonStyle.Plain,
            size = CabinKitMetrics.touchMin,
            iconSize = CabinKitMetrics.iconMd,
        )
        is CabinPreferenceSecondary.Switch -> CabinSwitch(
            checked = secondary.checked,
            onCheckedChange = secondary.onCheckedChange,
            interaction = interaction,
            modifier = Modifier.padding(horizontal = CabinKitMetrics.gapSm),
            contentDescription = secondary.description,
        )
        is CabinPreferenceSecondary.Text -> CabinButton(
            onClick = secondary.onClick,
            interaction = interaction,
            style = CabinButtonStyle.Plain,
            modifier = Modifier.heightIn(min = CabinKitMetrics.touchMin),
        ) {
            CabinLabel(secondary.label)
        }
    }
}

// ---------------------------------------------------------------- shared

/** Dialog for list, multi-select and edit-text preferences: body plus Cancel and OK. */
@Composable
private fun PreferenceDialog(
    title: String,
    interaction: CabinInteraction,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    body: @Composable () -> Unit,
) {
    CabinDialog(
        onDismissRequest = onDismiss,
        title = title,
        confirm = CabinDialogAction(stringResource(R.string.cabin_kit_preference_ok), onConfirm, interaction),
        dismiss = CabinDialogAction(
            stringResource(R.string.cabin_kit_preference_cancel),
            onDismiss,
            CabinInteraction.NavigateSimple,
        ),
    ) {
        Column(Modifier.verticalScroll(rememberScrollState())) { body() }
    }
}

/** Title and summary line limit in preference rows. */
private const val PreferenceMaxLines = 2
