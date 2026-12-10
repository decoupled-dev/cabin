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

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import dev.decoupled.cabin.compliance.CabinInteraction
import dev.decoupled.cabin.compliance.GateDisposition
import dev.decoupled.cabin.compose.R
import dev.decoupled.cabin.compose.theme.CabinTheme
import dev.decoupled.cabin.foundation.kit.CabinWidget
import dev.decoupled.cabin.foundation.kit.CabinWidgetEditAction

/**
 * Widget host: app widgets as cards on a column grid, in order, each
 * taking [CabinWidget.span] columns (capped at [columns]). The host
 * renders each widget's view in [content], such as an `AppWidgetHostView`
 * in an `AndroidView`; an unavailable widget shows a quiet notice instead.
 * Tapping a card is `NavigateSimple` and calls [onOpen].
 */
@Composable
fun CabinWidgetHost(
    widgets: List<CabinWidget>,
    onOpen: (String) -> Unit,
    modifier: Modifier = Modifier,
    columns: Int = DefaultWidgetColumns,
    content: @Composable (CabinWidget) -> Unit,
) {
    require(columns >= 1) { "columns must be at least 1" }
    val look = CabinTheme.look
    val unavailable = stringResource(R.string.cabin_kit_widget_unavailable)
    Column(modifier, verticalArrangement = Arrangement.spacedBy(CabinKitMetrics.gapMd)) {
        widgetRows(widgets, columns).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(CabinKitMetrics.gapMd)) {
                row.forEach { widget ->
                    val span = widget.span.coerceAtMost(columns)
                    CabinCard(
                        Modifier.weight(span.toFloat()),
                        onClick = if (widget.available) ({ onOpen(widget.id) }) else null,
                        interaction = if (widget.available) CabinInteraction.NavigateSimple else null,
                    ) {
                        Text(widget.label, style = look.type.label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        if (widget.available) {
                            Box(Modifier.fillMaxWidth()) { content(widget) }
                        } else {
                            Text(unavailable, style = look.type.body, color = look.colors.onSurfaceVariant)
                        }
                    }
                }
                val used = row.sumOf { it.span.coerceAtMost(columns) }
                if (used < columns) Spacer(Modifier.weight((columns - used).toFloat()))
            }
        }
    }
}

/** Packs widgets into rows of at most [columns] columns, in order. */
internal fun widgetRows(widgets: List<CabinWidget>, columns: Int): List<List<CabinWidget>> {
    val rows = mutableListOf<MutableList<CabinWidget>>()
    var used = columns
    widgets.forEach { widget ->
        val span = widget.span.coerceAtMost(columns)
        if (used + span > columns) {
            rows += mutableListOf<CabinWidget>()
            used = 0
        }
        rows.last() += widget
        used += span
    }
    return rows
}

/**
 * Widget picker: the widgets that can be added, each with Add. `ParkedOnly`:
 * the engine holds it while moving.
 */
@Composable
fun CabinWidgetPicker(
    available: List<CabinWidget>,
    onAdd: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val look = CabinTheme.look
    Column(modifier, verticalArrangement = Arrangement.spacedBy(CabinKitMetrics.gapXs)) {
        Text(
            stringResource(R.string.cabin_kit_widget_edit_available),
            style = look.type.label,
            color = look.colors.onSurfaceVariant,
            modifier = Modifier.semantics { heading() },
        )
        available.forEach { widget ->
            val add = stringResource(R.string.cabin_kit_widget_add, widget.label)
            CabinListItem(widget.label) {
                CabinIconButton(CabinIcons.Plus, add, { onAdd(widget.id) }, CabinInteraction.ParkedOnly)
            }
        }
    }
}

/**
 * Widget edit mode: the widgets on home with Remove and Move earlier, the
 * picker, and Done. Every action is `ParkedOnly`; while moving the controls
 * are held and a hint says to edit when parked.
 */
@Composable
fun CabinWidgetEditMode(
    placed: List<CabinWidget>,
    available: List<CabinWidget>,
    onAction: (CabinWidgetEditAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val look = CabinTheme.look
    val allowed = cabinGate(CabinInteraction.ParkedOnly) == GateDisposition.Allow
    LazyColumn(modifier, verticalArrangement = Arrangement.spacedBy(CabinKitMetrics.gapXs)) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stringResource(R.string.cabin_kit_widget_edit_placed),
                    style = look.type.title,
                    modifier = Modifier
                        .weight(1f)
                        .semantics { heading() },
                )
                CabinButton({ onAction(CabinWidgetEditAction.Done) }, CabinInteraction.Glance) {
                    CabinLabel(stringResource(R.string.cabin_kit_widget_edit_done))
                }
            }
            if (!allowed) CabinRestrictedHint(stringResource(R.string.cabin_kit_widget_edit_parked))
        }
        items(placed, key = { "placed-${it.id}" }) { widget ->
            PlacedWidgetRow(widget, first = widget == placed.first(), onAction)
        }
        if (available.isNotEmpty()) {
            item { CabinWidgetPicker(available, { onAction(CabinWidgetEditAction.Add(it)) }) }
        }
    }
}

@Composable
private fun PlacedWidgetRow(widget: CabinWidget, first: Boolean, onAction: (CabinWidgetEditAction) -> Unit) {
    val remove = stringResource(R.string.cabin_kit_widget_remove, widget.label)
    val earlier = stringResource(R.string.cabin_kit_widget_move_earlier, widget.label)
    CabinListItem(widget.label) {
        if (!first) {
            CabinIconButton(
                CabinIcons.Previous,
                earlier,
                { onAction(CabinWidgetEditAction.MoveEarlier(widget.id)) },
                CabinInteraction.ParkedOnly,
            )
        }
        val onRemove = { onAction(CabinWidgetEditAction.Remove(widget.id)) }
        CabinIconButton(CabinIcons.Minus, remove, onRemove, CabinInteraction.ParkedOnly)
    }
}

private const val DefaultWidgetColumns = 3
