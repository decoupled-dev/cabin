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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import dev.decoupled.cabin.compliance.CabinInteraction
import dev.decoupled.cabin.compliance.GateDisposition
import dev.decoupled.cabin.compose.R
import dev.decoupled.cabin.compose.theme.CabinTheme
import androidx.compose.ui.semantics.error as semanticsError

// ---------------------------------------------------------------- text entry

/**
 * Single-line text field. Declare `OpenKeyboard` as [interaction]: when the
 * Restriction Engine does not allow typing, the field becomes read-only,
 * shows [restrictedHint] in place of the placeholder and, if
 * [onVoiceRequest] is given, offers a microphone button instead.
 *
 * @param label short name shown before the text and spoken by accessibility services
 * @param maxLength longest accepted input; extra characters are dropped
 * @param onVoiceRequest starts the host's voice input; the kit ships no recognizer
 */
@Composable
fun CabinTextField(
    value: String,
    onValueChange: (String) -> Unit,
    interaction: CabinInteraction,
    modifier: Modifier = Modifier,
    label: String? = null,
    placeholder: String? = null,
    maxLength: Int? = null,
    onVoiceRequest: (() -> Unit)? = null,
    restrictedHint: String = stringResource(R.string.cabin_kit_input_when_parked),
) {
    EntryField(
        value = value,
        onValueChange = onValueChange,
        interaction = interaction,
        modifier = modifier,
        label = label,
        placeholder = placeholder,
        maxLength = maxLength,
        onVoiceRequest = onVoiceRequest,
        restrictedHint = restrictedHint,
    )
}

/**
 * Search field: a [CabinTextField] with a leading search icon, a clear
 * button while there is text, and a search key on the keyboard.
 *
 * @param onSearch called with the query when the driver submits it
 */
@Composable
fun CabinSearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    onSearch: (String) -> Unit,
    interaction: CabinInteraction,
    modifier: Modifier = Modifier,
    placeholder: String = stringResource(R.string.cabin_kit_input_search),
    maxLength: Int? = null,
    onVoiceRequest: (() -> Unit)? = null,
    restrictedHint: String = stringResource(R.string.cabin_kit_input_when_parked),
) {
    EntryField(
        value = query,
        onValueChange = onQueryChange,
        interaction = interaction,
        modifier = modifier,
        label = null,
        placeholder = placeholder,
        maxLength = maxLength,
        onVoiceRequest = onVoiceRequest,
        restrictedHint = restrictedHint,
        leadingIcon = CabinIcons.Search,
        onSearch = onSearch,
    )
}

@Composable
private fun EntryField(
    value: String,
    onValueChange: (String) -> Unit,
    interaction: CabinInteraction,
    modifier: Modifier,
    label: String?,
    placeholder: String?,
    maxLength: Int?,
    onVoiceRequest: (() -> Unit)?,
    restrictedHint: String,
    leadingIcon: ImageVector? = null,
    onSearch: ((String) -> Unit)? = null,
) {
    val look = CabinTheme.look
    val c = look.colors
    val allowed = cabinGate(interaction) == GateDisposition.Allow
    val alpha = if (allowed) 1f else DisabledAlpha
    val clearable = onSearch != null && value.isNotEmpty()
    // The caller's cap, lowered by the engine's LIMIT_STRING_LENGTH.
    val cap = listOfNotNull(maxLength, CabinTheme.compliance.maxStringLength()).minOrNull()
    Row(
        modifier = modifier.heightIn(min = CabinKitMetrics.touchMin),
        horizontalArrangement = Arrangement.spacedBy(CabinKitMetrics.gapSm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Surface(
            modifier = Modifier
                .weight(1f)
                .height(CabinKitMetrics.touchMin)
                .cabinFocusIndication(look.shapes.control),
            shape = look.shapes.control,
            color = c.surfaceHigh,
            contentColor = c.onSurface,
            border = look.edgeBorder(),
        ) {
            Row(
                modifier = Modifier.padding(
                    start = CabinKitMetrics.gapLg,
                    end = if (clearable) 0.dp else CabinKitMetrics.gapLg,
                ),
                horizontalArrangement = Arrangement.spacedBy(CabinKitMetrics.gapMd),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (leadingIcon != null) {
                    Icon(
                        leadingIcon,
                        contentDescription = null,
                        tint = c.onSurfaceVariant.copy(alpha = alpha),
                        modifier = Modifier.size(CabinKitMetrics.iconMd),
                    )
                }
                if (label != null) {
                    // The label is spoken as the field's description below.
                    CabinLabel(label, Modifier.clearAndSetSemantics {}, color = c.onSurfaceVariant.copy(alpha = alpha))
                }
                BasicTextField(
                    value = value,
                    onValueChange = { onValueChange(if (cap != null) it.take(cap) else it) },
                    modifier = Modifier
                        .weight(1f)
                        .semantics {
                            if (label != null) contentDescription = label
                            if (!allowed) stateDescription = restrictedHint
                        },
                    enabled = allowed,
                    readOnly = !allowed,
                    textStyle = look.type.body.copy(color = c.onSurface.copy(alpha = alpha)),
                    keyboardOptions = KeyboardOptions(
                        imeAction = if (onSearch != null) ImeAction.Search else ImeAction.Done,
                    ),
                    keyboardActions = KeyboardActions(onSearch = { onSearch?.invoke(value) }),
                    singleLine = true,
                    cursorBrush = SolidColor(c.primary),
                    decorationBox = { innerTextField ->
                        Box(contentAlignment = Alignment.CenterStart) {
                            if (value.isEmpty()) {
                                EntryPlaceholder(
                                    if (allowed) placeholder else null,
                                    if (allowed) null else restrictedHint,
                                )
                            }
                            innerTextField()
                        }
                    },
                )
                if (clearable) {
                    CabinIconButton(
                        icon = CabinIcons.Close,
                        contentDescription = stringResource(R.string.cabin_kit_input_clear),
                        onClick = { onValueChange("") },
                        interaction = interaction,
                        style = CabinButtonStyle.Plain,
                        size = CabinKitMetrics.touchMin,
                        iconSize = CabinKitMetrics.iconMd,
                    )
                }
            }
        }
        if (!allowed && onVoiceRequest != null) {
            CabinIconButton(
                icon = CabinIcons.Mic,
                contentDescription = stringResource(R.string.cabin_kit_input_voice),
                onClick = onVoiceRequest,
                interaction = CabinInteraction.NavigateSimple,
                size = CabinKitMetrics.touchMin,
                iconSize = CabinKitMetrics.iconMd,
            )
        }
    }
}

@Composable
private fun EntryPlaceholder(placeholder: String?, restrictedHint: String?) {
    val look = CabinTheme.look
    if (restrictedHint != null) {
        CabinRestrictedHint(restrictedHint)
    } else if (placeholder != null) {
        Text(
            placeholder,
            style = look.type.body,
            color = look.colors.onSurfaceMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * PIN progress: one cell per digit with a dot in each entered cell. Display
 * only; it never shows the digits. Pair it with [CabinNumericKeypad].
 *
 * @param filled how many digits have been entered
 * @param error draws the cells in the locked error color and announces the failure
 */
@Composable
fun CabinPinField(
    length: Int,
    filled: Int,
    modifier: Modifier = Modifier,
    error: Boolean = false,
) {
    val look = CabinTheme.look
    val entered = filled.coerceIn(0, length)
    val description = stringResource(R.string.cabin_kit_pin_progress, entered, length)
    val errorText = stringResource(R.string.cabin_kit_pin_error)
    val mark = if (error) look.colors.error else look.colors.onSurface
    Row(
        modifier = modifier.clearAndSetSemantics {
            contentDescription = description
            liveRegion = LiveRegionMode.Polite
            if (error) semanticsError(errorText)
        },
        horizontalArrangement = Arrangement.spacedBy(CabinKitMetrics.gapSm),
    ) {
        repeat(length) { index ->
            Surface(
                modifier = Modifier.size(CabinInputMetrics.pinCellWidth, CabinInputMetrics.pinCellHeight),
                shape = look.shapes.medium,
                color = look.colors.surfaceHigh,
                border = if (error) BorderStroke(CabinInputMetrics.checkBoxBorder, mark) else look.edgeBorder(),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    if (index < entered) {
                        Box(
                            Modifier
                                .size(CabinInputMetrics.pinDot)
                                .background(mark, CircleShape),
                        )
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------- keypads

/**
 * Numeric keypad: 1–9, then an optional done key, 0 and delete. Keys keep
 * the telephone order in right-to-left layouts.
 *
 * @param interaction what entering digits does, for the Restriction Engine
 * @param onDone shows a done key in the bottom row when given
 */
@Composable
fun CabinNumericKeypad(
    onDigit: (Int) -> Unit,
    onDelete: () -> Unit,
    interaction: CabinInteraction,
    modifier: Modifier = Modifier,
    onDone: (() -> Unit)? = null,
) {
    KeyGrid(modifier) {
        DigitRows.forEach { row ->
            KeyRow {
                row.forEach { digit -> TextKey(digit.toString(), null, null, { onDigit(digit) }, interaction) }
            }
        }
        KeyRow {
            if (onDone != null) {
                IconKey(
                    CabinIcons.Check,
                    stringResource(R.string.cabin_kit_keypad_done),
                    onDone,
                    interaction,
                    CabinButtonStyle.Filled,
                )
            } else {
                Spacer(Modifier.size(CabinInputMetrics.keyWidth, CabinInputMetrics.keyHeight))
            }
            TextKey("0", null, null, { onDigit(0) }, interaction)
            IconKey(
                CabinIcons.Backspace,
                stringResource(R.string.cabin_kit_keypad_delete),
                onDelete,
                interaction,
                CabinButtonStyle.Plain,
            )
        }
    }
}

/**
 * Telephone dial pad: 1–9, star, 0 and pound, with the letter groups under
 * the digits. Keys keep the telephone order in right-to-left layouts.
 * Under `NO_DIALPAD` the keys give way to a restricted hint.
 *
 * @param onKey called with '0'–'9', '*' or '#'
 */
@Composable
fun CabinDialPad(
    onKey: (Char) -> Unit,
    interaction: CabinInteraction,
    modifier: Modifier = Modifier,
) {
    val letters = mapOf(
        '0' to stringResource(R.string.cabin_kit_dial_letters_0),
        '2' to stringResource(R.string.cabin_kit_dial_letters_2),
        '3' to stringResource(R.string.cabin_kit_dial_letters_3),
        '4' to stringResource(R.string.cabin_kit_dial_letters_4),
        '5' to stringResource(R.string.cabin_kit_dial_letters_5),
        '6' to stringResource(R.string.cabin_kit_dial_letters_6),
        '7' to stringResource(R.string.cabin_kit_dial_letters_7),
        '8' to stringResource(R.string.cabin_kit_dial_letters_8),
        '9' to stringResource(R.string.cabin_kit_dial_letters_9),
    )
    val spoken = mapOf(
        '*' to stringResource(R.string.cabin_kit_dial_star),
        '#' to stringResource(R.string.cabin_kit_dial_pound),
    )
    if (!CabinTheme.compliance.allowsDialpad()) {
        CabinRestrictedHint(stringResource(R.string.cabin_kit_dialpad_restricted), modifier)
        return
    }
    KeyGrid(modifier) {
        DialRows.forEach { row ->
            KeyRow {
                row.forEach { key -> TextKey(key.toString(), letters[key], spoken[key], { onKey(key) }, interaction) }
            }
        }
    }
}

private val DigitRows: List<List<Int>> = listOf(listOf(1, 2, 3), listOf(4, 5, 6), listOf(7, 8, 9))
private val DialRows: List<String> = listOf("123", "456", "789", "*0#")

@Composable
private fun KeyGrid(modifier: Modifier, content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Column(modifier, verticalArrangement = Arrangement.spacedBy(CabinKitMetrics.gapSm)) { content() }
    }
}

@Composable
private fun KeyRow(content: @Composable () -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(CabinKitMetrics.gapSm)) { content() }
}

@Composable
private fun TextKey(
    text: String,
    sublabel: String?,
    spoken: String?,
    onClick: () -> Unit,
    interaction: CabinInteraction,
) {
    val look = CabinTheme.look
    CabinButton(
        onClick = onClick,
        interaction = interaction,
        modifier = Modifier.size(CabinInputMetrics.keyWidth, CabinInputMetrics.keyHeight),
        contentDescription = spoken,
        contentPadding = PaddingValues(0.dp),
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(text, style = look.type.numeralSmall, maxLines = 1)
            if (sublabel != null) {
                Text(sublabel, style = look.type.label, color = look.colors.onSurfaceVariant, maxLines = 1)
            }
        }
    }
}

@Composable
private fun IconKey(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    interaction: CabinInteraction,
    style: CabinButtonStyle,
) {
    CabinButton(
        onClick = onClick,
        interaction = interaction,
        modifier = Modifier.size(CabinInputMetrics.keyWidth, CabinInputMetrics.keyHeight),
        style = style,
        contentDescription = contentDescription,
        contentPadding = PaddingValues(0.dp),
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(CabinKitMetrics.iconLg))
    }
}

// ---------------------------------------------------------------- pickers

/**
 * Value picker without drag: the previous, current and next item in a
 * column between an up and a down button. One tap moves one item, which
 * stays usable on a rough road.
 *
 * Focused (either arrow), a rotary turn moves one item per detent,
 * clockwise to the next item, under the same gate as the arrows.
 *
 * @param onSelect called with the index to move to
 * @param wrap continue from the last item to the first, as for hours
 */
@Composable
fun CabinPicker(
    items: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    interaction: CabinInteraction,
    modifier: Modifier = Modifier,
    previousDescription: String = stringResource(R.string.cabin_kit_picker_previous),
    nextDescription: String = stringResource(R.string.cabin_kit_picker_next),
    wrap: Boolean = false,
) {
    val look = CabinTheme.look
    val allowed = cabinGate(interaction) == GateDisposition.Allow
    val alpha = if (allowed) 1f else DisabledAlpha
    val previous = pickerNeighbor(items.size, selectedIndex - 1, wrap)
    val next = pickerNeighbor(items.size, selectedIndex + 1, wrap)
    Column(
        modifier = modifier
            .width(CabinInputMetrics.pickerWidth)
            .cabinRotaryAdjust(allowed) { detents ->
                if (items.isEmpty()) return@cabinRotaryAdjust
                val moved = selectedIndex + detents
                val target = if (wrap) Math.floorMod(moved, items.size) else moved.coerceIn(0, items.lastIndex)
                if (target != selectedIndex) onSelect(target)
            },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        PickerArrow(CabinIcons.ChevronUp, previousDescription, previous, onSelect, interaction)
        PickerNeighbor(previous?.let(items::get))
        Text(
            text = items.getOrNull(selectedIndex).orEmpty(),
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            color = look.colors.onSurface.copy(alpha = alpha),
            style = look.type.numeralSmall,
            textAlign = TextAlign.Center,
            maxLines = 1,
        )
        PickerNeighbor(next?.let(items::get))
        PickerArrow(CabinIcons.ChevronDown, nextDescription, next, onSelect, interaction)
    }
}

private fun pickerNeighbor(count: Int, index: Int, wrap: Boolean): Int? = when {
    index in 0 until count -> index
    wrap && count > 1 -> (index + count) % count
    else -> null
}

/** Neighbor value: muted and hidden from accessibility, which reads the current value. */
@Composable
private fun PickerNeighbor(text: String?) {
    val look = CabinTheme.look
    Text(
        text = text.orEmpty(),
        modifier = Modifier.clearAndSetSemantics {},
        color = look.colors.onSurfaceMuted,
        style = look.type.body,
        textAlign = TextAlign.Center,
        maxLines = 1,
    )
}

@Composable
private fun PickerArrow(
    icon: ImageVector,
    contentDescription: String,
    target: Int?,
    onSelect: (Int) -> Unit,
    interaction: CabinInteraction,
) {
    val look = CabinTheme.look
    // Dimmed at the end of a list that does not wrap, as well as when gated.
    val enabled = cabinGate(interaction) == GateDisposition.Allow && target != null
    Surface(
        onClick = { if (target != null) onSelect(target) },
        enabled = enabled,
        modifier = Modifier
            .size(CabinKitMetrics.touchMin)
            .cabinFocusIndication(look.shapes.control)
            .semantics { this.contentDescription = contentDescription },
        shape = look.shapes.control,
        color = Color.Transparent,
        contentColor = if (enabled) look.colors.onSurface else look.colors.onSurface.copy(alpha = DisabledAlpha),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(CabinKitMetrics.iconLg))
        }
    }
}

/**
 * Time picker: an hour and a minute [CabinPicker], plus AM/PM when
 * [is24Hour] is false. Date selection is planned and not part of this
 * component yet.
 *
 * @param hour 0–23, whatever [is24Hour] is
 * @param onTimeChange called with the new hour (0–23) and minute
 */
@Composable
fun CabinTimePicker(
    hour: Int,
    minute: Int,
    onTimeChange: (hour: Int, minute: Int) -> Unit,
    interaction: CabinInteraction,
    modifier: Modifier = Modifier,
    is24Hour: Boolean = true,
) {
    val look = CabinTheme.look
    val hours = remember(is24Hour) {
        if (is24Hour) (0..23).map(::twoDigits) else (listOf(12) + (1..11)).map(Int::toString)
    }
    val minutes = remember { (0..59).map(::twoDigits) }
    val isPm = hour >= 12
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(CabinKitMetrics.gapSm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Hours come before minutes in every layout direction.
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CabinPicker(
                    items = hours,
                    selectedIndex = if (is24Hour) hour else hour % 12,
                    onSelect = { onTimeChange(if (is24Hour) it else it + if (isPm) 12 else 0, minute) },
                    interaction = interaction,
                    previousDescription = stringResource(R.string.cabin_kit_time_hour_previous),
                    nextDescription = stringResource(R.string.cabin_kit_time_hour_next),
                    wrap = true,
                )
                Text(
                    stringResource(R.string.cabin_kit_time_separator),
                    modifier = Modifier.clearAndSetSemantics {},
                    style = look.type.numeralSmall,
                )
                CabinPicker(
                    items = minutes,
                    selectedIndex = minute,
                    onSelect = { onTimeChange(hour, it) },
                    interaction = interaction,
                    previousDescription = stringResource(R.string.cabin_kit_time_minute_previous),
                    nextDescription = stringResource(R.string.cabin_kit_time_minute_next),
                    wrap = true,
                )
            }
        }
        if (!is24Hour) {
            CabinPicker(
                items = listOf(stringResource(R.string.cabin_kit_time_am), stringResource(R.string.cabin_kit_time_pm)),
                selectedIndex = if (isPm) 1 else 0,
                onSelect = { onTimeChange(hour % 12 + it * 12, minute) },
                interaction = interaction,
                previousDescription = stringResource(R.string.cabin_kit_time_to_am),
                nextDescription = stringResource(R.string.cabin_kit_time_to_pm),
            )
        }
    }
}

private fun twoDigits(value: Int): String = value.toString().padStart(2, '0')
