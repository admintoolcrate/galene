package cc.toolcrate.galene.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import cc.toolcrate.galene.BuildConfig
import cc.toolcrate.galene.R
import cc.toolcrate.galene.data.Appearance
import cc.toolcrate.galene.data.ThemeChoice
import cc.toolcrate.galene.playback.PlayerState
import cc.toolcrate.galene.playback.Status
import cc.toolcrate.galene.ui.components.GaleneCover
import cc.toolcrate.galene.ui.components.Hairline
import cc.toolcrate.galene.ui.components.SectionHeading
import cc.toolcrate.galene.ui.components.cloth
import cc.toolcrate.galene.ui.theme.ScreenTitle
import cc.toolcrate.galene.ui.theme.capped
import kotlin.math.roundToInt

/** What the settings page can change. */
class SettingsActions(
    val back: () -> Unit = {},
    val setTheme: (ThemeChoice) -> Unit = {},
    val setCoverOnOpening: (Boolean) -> Unit = {},
    val setWidgetTransparency: (Int) -> Unit = {},
    val openAbout: () -> Unit = {},
)

/**
 * Settings, in the order every ToolCrate app uses (docs/family-look.md, "Settings"): Appearance,
 * Privacy, About. Galene has no reminders, app lock or data to export, so those sections are left out.
 */
@Composable
fun SettingsScreen(appearance: Appearance, state: PlayerState, actions: SettingsActions) {
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .verticalScroll(rememberScrollState())
                .padding(bottom = 40.dp),
        ) {
            Row(Modifier.fillMaxWidth().padding(start = 8.dp, top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = actions.back) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                }
                Text(
                    stringResource(R.string.settings),
                    style = ScreenTitle.capped(),
                    modifier = Modifier.padding(start = 4.dp).semantics { heading() },
                )
            }
            Column(Modifier.padding(horizontal = 24.dp)) {
                SectionHeading(stringResource(R.string.appearance))
                ThemeRow(appearance.theme, actions.setTheme)
                Hairline(Modifier.padding(vertical = 8.dp))
                SwitchRow(
                    title = stringResource(R.string.cover_on_opening),
                    detail = stringResource(R.string.cover_on_opening_detail),
                    checked = appearance.coverOnOpening,
                    onChange = actions.setCoverOnOpening,
                )
                Hairline(Modifier.padding(vertical = 8.dp))
                TransparencyRow(appearance.widgetTransparency, state, actions.setWidgetTransparency)

                SectionHeading(stringResource(R.string.privacy))
                Text(
                    stringResource(R.string.privacy_settings_line),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                SectionHeading(stringResource(R.string.about))
                Row(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .clickable(role = Role.Button, onClick = actions.openAbout)
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RowText(stringResource(R.string.about_galene), stringResource(R.string.about_detail), Modifier.weight(1f))
                }
                Hairline(Modifier.padding(vertical = 8.dp))
                Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.version), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                    Text(BuildConfig.VERSION_NAME, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun RowText(title: String, detail: String, modifier: Modifier = Modifier) {
    Column(modifier) {
        Text(title, style = MaterialTheme.typography.titleMedium)
        Text(detail, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ThemeRow(theme: ThemeChoice?, onSelect: (ThemeChoice) -> Unit) {
    Column(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
        RowText(
            stringResource(R.string.theme),
            stringResource(if (theme == null) R.string.theme_follows_phone else R.string.theme_chosen),
        )
        Spacer(Modifier.height(12.dp))
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            ThemeChoice.entries.forEachIndexed { i, t ->
                SegmentedButton(
                    selected = t == theme,
                    onClick = { onSelect(t) },
                    shape = SegmentedButtonDefaults.itemShape(i, ThemeChoice.entries.size),
                    icon = {},
                    colors = SegmentedButtonDefaults.colors(
                        activeContainerColor = MaterialTheme.colorScheme.primary,
                        activeContentColor = MaterialTheme.colorScheme.onPrimary,
                        inactiveContainerColor = MaterialTheme.colorScheme.background,
                        activeBorderColor = MaterialTheme.colorScheme.primary,
                        inactiveBorderColor = MaterialTheme.colorScheme.outline,
                    ),
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text(
                        stringResource(if (t == ThemeChoice.Light) R.string.theme_light else R.string.theme_dark),
                        style = MaterialTheme.typography.titleSmall,
                    )
                }
            }
        }
    }
}

@Composable
private fun SwitchRow(title: String, detail: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .toggleable(value = checked, role = Role.Switch, onValueChange = onChange)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RowText(title, detail, Modifier.weight(1f).padding(end = 16.dp))
        Switch(
            checked = checked,
            onCheckedChange = null,
            colors = SwitchDefaults.colors(
                checkedTrackColor = MaterialTheme.colorScheme.primary,
                checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
            ),
        )
    }
}

@Composable
private fun TransparencyRow(value: Int, state: PlayerState, onChange: (Int) -> Unit) {
    // Follows the finger; saved in steps of 10 %.
    var dragging by remember(value) { mutableFloatStateOf(value.toFloat()) }
    val shown = Appearance.transparency(dragging.roundToInt())
    Column(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            RowText(
                stringResource(R.string.widget_transparency),
                stringResource(R.string.widget_transparency_detail),
                Modifier.weight(1f).padding(end = 16.dp),
            )
            Text(
                stringResource(R.string.widget_transparency_value, shown),
                style = MaterialTheme.typography.titleMedium,
            )
        }
        Spacer(Modifier.height(12.dp))
        WidgetPreview(shown, state)
        Slider(
            value = dragging,
            onValueChange = { dragging = it },
            onValueChangeFinished = { onChange(Appearance.transparency(dragging.roundToInt())) },
            valueRange = 0f..100f,
            steps = 9,
            colors = SliderDefaults.colors(
                thumbColor = MaterialTheme.colorScheme.primary,
                activeTrackColor = MaterialTheme.colorScheme.primary,
                inactiveTrackColor = MaterialTheme.colorScheme.outlineVariant,
                activeTickColor = MaterialTheme.colorScheme.onPrimary,
                inactiveTickColor = MaterialTheme.colorScheme.outline,
            ),
            modifier = Modifier
                .padding(top = 8.dp)
                .semantics { stateDescription = "$shown %" },
        )
    }
}

/** A small widget on a stand-in for wallpaper (the cover's cloth), at the chosen transparency. */
@Composable
private fun WidgetPreview(transparency: Int, state: PlayerState) {
    val cs = MaterialTheme.colorScheme
    Box(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .cloth(GaleneCover)
            .padding(20.dp)
            .clearAndSetSemantics {},
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .background(cs.background.copy(alpha = (100 - transparency) / 100f), RoundedCornerShape(24.dp))
                .padding(start = 20.dp, end = 12.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            val playing = state.status == Status.Playing && !state.fadingOut
            // On the cloth, a fully clear widget shows its text as the page would: in the page's ink.
            Column(Modifier.weight(1f)) {
                Text(state.sound.label, style = MaterialTheme.typography.titleMedium, color = cs.onBackground)
                Text(
                    stringResource(
                        when {
                            playing -> R.string.status_playing
                            state.status == Status.Paused -> R.string.status_paused
                            else -> R.string.status_ready
                        },
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant,
                )
            }
            Box(
                Modifier
                    .background(cs.primary, RoundedCornerShape(50))
                    .padding(horizontal = 18.dp, vertical = 10.dp),
            ) {
                Text(
                    stringResource(if (playing) R.string.pause else R.string.play),
                    style = MaterialTheme.typography.labelLarge,
                    color = cs.onPrimary,
                )
            }
        }
    }
}
