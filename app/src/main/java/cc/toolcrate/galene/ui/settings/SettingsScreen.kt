package cc.toolcrate.galene.ui.settings

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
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
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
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
import cc.toolcrate.galene.sound.Tone
import cc.toolcrate.galene.sound.SleepTimer
import cc.toolcrate.galene.ui.components.Hairline
import cc.toolcrate.galene.ui.components.SectionHeading
import cc.toolcrate.galene.data.AccentChoice
import cc.toolcrate.galene.ui.theme.GaleneType
import cc.toolcrate.galene.ui.theme.LocalOff
import cc.toolcrate.galene.ui.theme.accentOf
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import cc.toolcrate.galene.ui.theme.capped
import kotlin.math.roundToInt

/** What the settings page can change. */
class SettingsActions(
    val back: () -> Unit = {},
    val setTheme: (ThemeChoice) -> Unit = {},
    val setAccent: (AccentChoice) -> Unit = {},
    val setCoverOnOpening: (Boolean) -> Unit = {},
    val setWidgetTransparency: (Int) -> Unit = {},
    val openAbout: () -> Unit = {},
    val setTone: (Tone) -> Unit = {},
    val setSleepFade: (Int) -> Unit = {},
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
            ScreenTop(stringResource(R.string.settings), actions.back)
            Column(Modifier.padding(horizontal = 20.dp)) {
                SectionHeading(stringResource(R.string.appearance))
                ThemeRow(appearance.theme, actions.setTheme)
                Hairline(Modifier.padding(vertical = 8.dp))
                AccentRow(appearance.accent, appearance.dark(isSystemInDarkTheme()), actions.setAccent)
                Hairline(Modifier.padding(vertical = 8.dp))
                SwitchRow(
                    title = stringResource(R.string.cover_on_opening),
                    detail = stringResource(R.string.cover_on_opening_detail),
                    checked = appearance.coverOnOpening,
                    onChange = actions.setCoverOnOpening,
                )
                Hairline(Modifier.padding(vertical = 8.dp))
                TransparencyRow(appearance.widgetTransparency, state, actions.setWidgetTransparency)

                SectionHeading(stringResource(R.string.audio_settings))
                ToneRow(state.tone, actions.setTone)
                Hairline(Modifier.padding(vertical = 8.dp))
                SleepFadeRow(state.sleepFadeSeconds, actions.setSleepFade)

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
                    Text(BuildConfig.VERSION_NAME, style = GaleneType.meta, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ToneRow(tone: Tone, onSelect: (Tone) -> Unit) {
    Column(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
        RowText(stringResource(R.string.tone), stringResource(R.string.tone_detail))
        Spacer(Modifier.height(12.dp))
        FlowRow(
            Modifier.selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Tone.entries.forEach { choice ->
                val on = choice == tone
                val label = stringResource(when (choice) {
                    Tone.Original -> R.string.tone_original
                    Tone.Soft -> R.string.tone_soft
                    Tone.Deep -> R.string.tone_deep
                })
                Box(
                    Modifier
                        .heightIn(min = 48.dp)
                        .clip(MaterialTheme.shapes.extraSmall)
                        .background(if (on) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.background)
                        .border(1.dp, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.extraSmall)
                        .selectable(selected = on, role = Role.RadioButton, onClick = { onSelect(choice) })
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(label, style = MaterialTheme.typography.titleSmall)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SleepFadeRow(seconds: Int, onSelect: (Int) -> Unit) {
    Column(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
        RowText(stringResource(R.string.sleep_fade), stringResource(R.string.sleep_fade_detail))
        Spacer(Modifier.height(12.dp))
        FlowRow(
            Modifier.selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SleepTimer.FadeChoices.forEach { choice ->
                val on = choice == seconds
                val label = if (choice < 60) stringResource(R.string.fade_seconds, choice)
                    else stringResource(R.string.timer_minutes, choice / 60)
                Box(
                    Modifier
                        .heightIn(min = 48.dp)
                        .clip(MaterialTheme.shapes.extraSmall)
                        .background(if (on) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.background)
                        .border(1.dp, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.extraSmall)
                        .selectable(selected = on, role = Role.RadioButton, onClick = { onSelect(choice) })
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(label, style = MaterialTheme.typography.titleSmall)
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
                    shape = SegmentedButtonDefaults.itemShape(i, ThemeChoice.entries.size, MaterialTheme.shapes.medium),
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

/** Accent: the five themes, each a small swatch beside its name (docs/family-look.md, "Accent themes"). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AccentRow(accent: AccentChoice, dark: Boolean, onSelect: (AccentChoice) -> Unit) {
    Column(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
        RowText(stringResource(R.string.accent), stringResource(R.string.accent_detail))
        Spacer(Modifier.height(12.dp))
        FlowRow(
            Modifier.selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            AccentChoice.entries.forEach { a ->
                val on = a == accent
                Row(
                    Modifier
                        .heightIn(min = 48.dp)
                        .clip(MaterialTheme.shapes.extraSmall)
                        .background(if (on) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.background)
                        .border(1.dp, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.extraSmall)
                        .selectable(selected = on, role = Role.RadioButton, onClick = { onSelect(a) })
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        Modifier
                            .size(12.dp)
                            .background(accentOf(a).accent(dark), MaterialTheme.shapes.extraSmall),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(a.label), style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

/** The name the person sees for an accent theme. */
private val AccentChoice.label: Int
    get() = when (this) {
        AccentChoice.Mono -> R.string.accent_mono
        AccentChoice.Slate -> R.string.accent_slate
        AccentChoice.Sage -> R.string.accent_sage
        AccentChoice.Dusk -> R.string.accent_dusk
        AccentChoice.Tide -> R.string.accent_tide
    }

/** A page's top: Back, then the screen's title below it. */
@Composable
fun ScreenTop(title: String, back: () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(top = 8.dp)) {
        IconButton(onClick = back, modifier = Modifier.padding(start = 8.dp)) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
        }
        Text(
            title,
            style = GaleneType.screenTitle.capped(),
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp).semantics { heading() },
        )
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
                inactiveTrackColor = LocalOff.current,
                activeTickColor = MaterialTheme.colorScheme.onPrimary,
                inactiveTickColor = MaterialTheme.colorScheme.outline,
            ),
            modifier = Modifier
                .padding(top = 8.dp)
                .semantics { stateDescription = "$shown %" },
        )
    }
}

/** A small widget on a plain grey stand-in for wallpaper, at the chosen transparency. */
@Composable
private fun WidgetPreview(transparency: Int, state: PlayerState) {
    val cs = MaterialTheme.colorScheme
    Box(
        Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .background(cs.outline)
            .padding(20.dp)
            .clearAndSetSemantics {},
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .background(cs.background.copy(alpha = (100 - transparency) / 100f), MaterialTheme.shapes.large)
                .padding(start = 20.dp, end = 12.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            val playing = state.status == Status.Playing && !state.fadingOut
            // A fully clear widget shows its text as the page would: in the page's ink.
            Column(Modifier.weight(1f)) {
                Text(state.title, style = MaterialTheme.typography.titleMedium, color = cs.onBackground)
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
                    .background(cs.primary, MaterialTheme.shapes.medium)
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
