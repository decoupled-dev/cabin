# Moving screens from car-ui-lib to Cabin

This page maps `car-ui-lib` (`com.android.car.ui`) classes to their Cabin
equivalents on both stacks, then walks through one settings screen. Cabin
does not replace car-ui-lib and makes no claim to supersede it: the two can
live in one app, and you can move a screen at a time.

Every Cabin class named here is **Experimental**. The live status of each
component is in the [component plan](../plan/components.md).

## What changes

| car-ui-lib | Cabin |
| --- | --- |
| `CarUxRestrictionsUtil` listener in each screen | One `CabinComplianceHost` per window, fed by `CarUxRestrictionsSource` |
| `UxRestrictablePreference.setUxRestricted(true)` | Every activating component takes a `CabinInteraction`; the Restriction Engine decides |
| Restricted toast on tap | The blocked control dims, shows a lock and announces "Available when parked" |
| `setMaxItems` / content limiting on lists | The paged list follows `LIMIT_CONTENT` through the Restriction Engine; `contentLimit` lowers it further |
| `CarUxRestrictionsUtil.complyString` | List rows and text fields follow `LIMIT_STRING_LENGTH` through the Restriction Engine |
| OEM plugin or RRO on car-ui-lib layouts | Tokens and look overlays ([theme kit](theme-kit.md)); the widget code stays the same |
| Views only | Compose and Views share sizes, strings and gating |

## Class map

| car-ui-lib | Compose (`compose.kit`) | Views (`views.kit`) | Notes |
| --- | --- | --- | --- |
| `ToolbarController` (`CarUi.requireToolbar`) | `CabinAppBar` | `CabinAppBarView` | Title, back or close, up to three actions, tabs slot, progress, search mode (`search` slot / `setSearch`) |
| `NavButtonMode.BACK` / `CLOSE` | `CabinAppBarNav.Back` / `Close` | `CabinAppBarView.Nav.Back` / `Close` | Both kits can take system back (`handleSystemBack`) |
| `MenuItem` | `CabinAppBarAction` | `CabinAppBarView.Action` | Each action has its own interaction |
| `ProgressBarController` | `CabinAppBar(progress = …)` | `CabinAppBarView.setProgress` | |
| `Tab` | `CabinTabs` | `CabinTabsView` in the `setTabs(view)` slot | At most five tabs |
| `CarUiRecyclerView` | `CabinPagedList` | `CabinPagedListView` | Page buttons and position indicator; Views pages a platform `ListView` |
| `CarUiContentListItem` | `CabinListItem` | `CabinListItemView` | Trailing: chevron, text, switch, checkbox, radio or action |
| `CarUiContentListItem.Action.SWITCH` / `CHECK_BOX` / `RADIO_BUTTON` | `CabinListItemTrailing.Switch` / `Checkbox` / `Radio` | `CabinListItemView.Trailing.Switch` / `Checkbox` / `Radio` | Whole row toggles |
| `CarUiContentListItem.Action.ICON` (supplemental icon) | `CabinListItemTrailing.Action` | `CabinListItemView.Trailing.Action` | |
| `CarUiHeaderListItem` | `CabinListHeader` | `CabinSectionHeaderView` | |
| `CarUiRadioButtonListItemAdapter` | `CabinListItem` rows with `Radio` | `CabinListItemView` rows with `Radio` | Selection state is hoisted |
| `AlertDialogBuilder` | `CabinDialog` | `CabinDialog.show`, `CabinDialogView` | Two actions at most |
| `CarUiShortcutsPopup` | `CabinMenu` | `CabinMenuView.show(anchor, …)` | At most five rows; closes after a choice |
| `PreferenceFragment` | A `Column` of preferences | A `LinearLayout` of preference views | No fragment base class; see the example |
| `CarUiPreference` | `CabinPreference` | `CabinPreferenceView` | Chevron or current value |
| `PreferenceCategory` | `CabinPreferenceCategory` | `CabinPreferenceCategoryView` | |
| `CarUiSwitchPreference` | `CabinSwitchPreference` | `CabinSwitchPreferenceView` | |
| `CarUiPrimarySwitchPreference` | `CabinPrimarySwitchPreference` | `CabinPrimarySwitchPreferenceView` | |
| `CarUiRadioButtonPreference` | `CabinRadioPreference` | `CabinRadioPreferenceView` | |
| `CarUiListPreference` | `CabinListPreference` | `CabinListPreferenceView` | Choice in a dialog, applied on OK |
| `CarUiMultiSelectListPreference` | `CabinMultiSelectListPreference` | `CabinMultiSelectListPreferenceView` | |
| `CarUiDropDownPreference` | `CabinDropDownPreference` | `CabinDropDownPreferenceView` | Five entries at most; use the list preference for more |
| `CarUiEditTextPreference` | `CabinEditTextPreference` | `CabinEditTextPreferenceView` | Field gated as `OpenKeyboard` |
| `CarUiSeekBarDialogPreference` | `CabinSeekBarPreference` | `CabinSeekBarPreferenceView` | Inline slider, no extra dialog |
| `CarUiFooterPreference` | `CabinFooterPreference` | `CabinFooterPreferenceView` | |
| `CarUiTwoActionPreference` | `CabinTwoActionPreference(secondary = null)` | `CabinTwoActionPreferenceView` | Plain variant |
| `CarUiTwoActionIconPreference` / `SwitchPreference` / `TextPreference` | `CabinPreferenceSecondary.Icon` / `Switch` / `Text` | `Secondary.Icon` / `Switch` / `Text` | Second control has its own interaction |
| Switch widget | `CabinSwitch` | `CabinSwitchView` | State hoisted on both stacks |
| `FocusArea` | `CabinFocusArea` | `CabinFocusAreaView` | Views area is recognized by RotaryService; no nudge shortcuts |
| `FocusParkingView` | — | — | Keep car-ui-lib's for now |

Alphabet jump: bucket the sorted labels with `cabinAlphaBuckets`
(`cabin-foundation`), show `CabinAlphaJump` or `CabinAlphaJumpView`, and
scroll with `state.scrollToItem` (Compose) or `CabinPagedListView.jumpTo`
(Views).

Not covered yet: grid
layout on `CarUiRecyclerView`, `CarUi.getInsets` and the IME wide-screen
mode. Keep car-ui-lib for those screens.

## Worked example: a display settings screen (Views)

A car-ui-lib screen built from a `PreferenceFragment` with a switch, a list
and a slider, moved to the Views kit.

### Before

```xml
<!-- res/xml/display_prefs.xml -->
<PreferenceScreen xmlns:android="http://schemas.android.com/apk/res/android">
    <com.android.car.ui.preference.CarUiSwitchPreference
        android:key="auto_brightness"
        android:title="@string/auto_brightness" />
    <com.android.car.ui.preference.CarUiListPreference
        android:key="text_size"
        android:title="@string/text_size"
        android:entries="@array/text_sizes"
        android:entryValues="@array/text_size_values" />
    <com.android.car.ui.preference.CarUiSeekBarDialogPreference
        android:key="brightness"
        android:title="@string/brightness" />
</PreferenceScreen>
```

```kotlin
class DisplaySettingsFragment : PreferenceFragment() {
    override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?) {
        setPreferencesFromResource(R.xml.display_prefs, rootKey)
    }
}
```

### After

The screen owns its state; the views report what the driver asked for, and
the screen binds again.

```kotlin
class DisplaySettingsActivity : Activity() {
    private val host = CabinComplianceHost()            // unknown state: fail closed
    private lateinit var restrictions: CarUxRestrictionsSource
    private lateinit var settings: DisplaySettings      // your storage

    private lateinit var autoBrightness: CabinSwitchPreferenceView
    private lateinit var textSize: CabinListPreferenceView
    private lateinit var brightness: CabinSeekBarPreferenceView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)              // Theme.Cabin in the manifest
        val bar = CabinAppBarView(this).apply {
            title = getString(R.string.display)
            setNavigation(CabinAppBarView.Nav.Back { finish() })
            handleSystemBack = true
        }
        autoBrightness = CabinSwitchPreferenceView(this)
        textSize = CabinListPreferenceView(this)
        brightness = CabinSeekBarPreferenceView(this)
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            addView(autoBrightness)
            addView(textSize)
            addView(brightness)
        }
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            addView(bar)
            addView(ScrollView(context).apply { addView(content) })
        }
        CabinComplianceHost.install(root, host)         // every kit view below uses it
        setContentView(root)
        restrictions = CarUxRestrictionsSource(this) { host.updateState(it) }
        bind()
    }

    override fun onDestroy() {
        restrictions.close()
        super.onDestroy()
    }

    private fun bind() {
        autoBrightness.bind(
            title = getString(R.string.auto_brightness),
            checked = settings.autoBrightness,
            onCheckedChange = { settings.autoBrightness = it; bind() },
            interaction = CabinInteraction.VehicleQuick,
        )
        textSize.bind(
            title = getString(R.string.text_size),
            entries = resources.getStringArray(R.array.text_sizes).toList(),
            selectedIndex = settings.textSizeIndex,
            onSelect = { settings.textSizeIndex = it; bind() },
            interaction = CabinInteraction.OpenComplexApp,
        )
        brightness.bind(
            title = getString(R.string.brightness),
            value = settings.brightness,
            onValueChange = { settings.brightness = it },
            onValueChangeFinished = { bind() },
            interaction = CabinInteraction.VehicleAdjust,
        )
    }
}
```

What the move changes for the driver:

- While moving, the text size row dims and shows a lock instead of opening a
  dialog; the auto-brightness switch (`VehicleQuick`) keeps working.
- The slider holds its value while the Restriction Engine blocks
  `VehicleAdjust`, and keeps showing it.
- If the car service is missing, the host stays in the unknown state and
  everything that needs parking stays blocked (fail closed).

The same screen in Compose uses `CabinTheme`, `CabinAppBar` and the
`Cabin*Preference` composables with the same arguments.

## See also

- [Migration](migration.md): overall strategy and risk controls
- [Views platform guide](../platforms/views.md#views-kit-experimental)
- [Driving restrictions](../compliance/driving-restrictions.md)
