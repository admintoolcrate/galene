package cc.toolcrate.galene.ui.home

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import cc.toolcrate.galene.R
import cc.toolcrate.galene.playback.PlayerState
import cc.toolcrate.galene.playback.Status
import cc.toolcrate.galene.sound.Category
import cc.toolcrate.galene.sound.Sound
import cc.toolcrate.galene.sound.SleepTimer
import cc.toolcrate.galene.sound.formatDuration
import cc.toolcrate.galene.ui.components.AppHeader
import cc.toolcrate.galene.ui.components.Gap
import cc.toolcrate.galene.ui.components.GaleneIdentity
import cc.toolcrate.galene.ui.components.TickBar
import cc.toolcrate.galene.ui.theme.LocalOff
import androidx.compose.foundation.BorderStroke
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.unit.sp
import cc.toolcrate.galene.ui.components.Hairline
import cc.toolcrate.galene.ui.components.SectionHeading
import cc.toolcrate.galene.ui.components.SoundGlyph
import cc.toolcrate.galene.ui.theme.GaleneType
import cc.toolcrate.galene.ui.theme.capped

class HomeActions(
    val toggle: () -> Unit = {},
    val stop: () -> Unit = {},
    val selectSound: (Sound) -> Unit = {},
    val setVolume: (Int) -> Unit = {},
    val volumeSettled: () -> Unit = {},
    val setTimer: (Int) -> Unit = {},
    val openSettings: () -> Unit = {},
)

@Composable
fun HomeScreen(state: PlayerState, actions: HomeActions) {
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
      Column(Modifier.fillMaxSize()) {
        // The header row: the mark and name, what's happening in mono, and Settings
        // (docs/family-look.md, "The header and the opening").
        AppHeader(
            GaleneIdentity,
            Modifier.windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Top)),
            meta = statusLabel(state).lowercase(),
        ) {
            IconButton(onClick = actions.openSettings) {
                Icon(Icons.Outlined.Settings, contentDescription = stringResource(R.string.settings))
            }
        }
        Column(
            Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom))
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp),
        ) {
            Gap(12.dp)
            NowPlaying(state, actions)
            Gap(32.dp)
            var tab by rememberSaveable { mutableStateOf(state.sound.category) }
            // When the sound changes from elsewhere (the notification), show its tab.
            LaunchedEffect(state.sound.category) { tab = state.sound.category }
            CategorySwitch(tab) { tab = it }
            Gap(12.dp)
            SoundList(tab, state.sound, actions.selectSound)
            SectionHeading(stringResource(R.string.volume))
            VolumeRow(state.volume, actions)
            SectionHeading(stringResource(R.string.sleep_timer))
            TimerChoices(state.timerMinutes, actions.setTimer)
            Gap(8.dp)
            Text(
                stringResource(R.string.timer_note),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Gap(40.dp)
            Hairline()
            Gap(16.dp)
            Text(
                stringResource(R.string.privacy_line),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
      }
    }
}

/** What's on: the sound as the screen's title, the sleep timer's ticks, and Play or Pause. */
@Composable
private fun NowPlaying(state: PlayerState, actions: HomeActions) {
    val playing = state.status == Status.Playing && !state.fadingOut
    Column(Modifier.fillMaxWidth()) {
        Text(
            state.sound.label,
            style = GaleneType.nowPlaying.capped(),
            modifier = Modifier.semantics { heading(); liveRegion = LiveRegionMode.Polite },
        )
        Gap(6.dp)
        Text(
            state.sound.description,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        timerLine(state)?.let { line ->
            Gap(20.dp)
            // The sleep timer is Galene's one count: how much of it is left, as ticks.
            if (state.timerMinutes > 0 && state.status != Status.Stopped) {
                TickBar(state.timerLeftMs / (state.timerMinutes * 60_000f))
                Gap(8.dp)
            }
            if (state.status == Status.Playing) {
                Text(line.lowercase(), style = GaleneType.meta, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                Text(line, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Gap(24.dp)
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Button(
                onClick = actions.toggle,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.heightIn(min = 48.dp).width(148.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ),
            ) {
                Text(
                    stringResource(
                        when {
                            playing -> R.string.pause
                            state.status == Status.Paused -> R.string.resume
                            else -> R.string.play
                        },
                    ),
                    style = GaleneType.button,
                )
            }
            if (state.status != Status.Stopped) {
                OutlinedButton(
                    onClick = actions.stop,
                    shape = MaterialTheme.shapes.medium,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.onSurface),
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text(stringResource(R.string.stop), style = GaleneType.button)
                }
            }
        }
    }
}

@Composable
private fun statusLabel(state: PlayerState): String = stringResource(
    when {
        state.fadingOut -> R.string.status_fading
        state.status == Status.Playing -> R.string.status_playing
        state.status == Status.Paused -> R.string.status_paused
        else -> R.string.status_ready
    },
)

@Composable
private fun timerLine(state: PlayerState): String? = when {
    state.timerMinutes == 0 || state.fadingOut -> null
    state.status == Status.Stopped -> stringResource(R.string.timer_ready, state.timerMinutes)
    state.status == Status.Paused -> stringResource(R.string.timer_held, formatDuration(state.timerLeftMs))
    else -> stringResource(R.string.status_stops_in, formatDuration(state.timerLeftMs))
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CategorySwitch(selected: Category, onSelect: (Category) -> Unit) {
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
        Category.entries.forEachIndexed { i, c ->
            SegmentedButton(
                selected = c == selected,
                onClick = { onSelect(c) },
                shape = SegmentedButtonDefaults.itemShape(i, Category.entries.size, MaterialTheme.shapes.medium),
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
                    stringResource(if (c == Category.Noise) R.string.noise else R.string.nature),
                    style = MaterialTheme.typography.titleSmall,
                )
            }
        }
    }
}

@Composable
private fun SoundList(category: Category, selected: Sound, onSelect: (Sound) -> Unit) {
    Column(Modifier.selectableGroup()) {
        Sound.of(category).forEachIndexed { i, c ->
            if (i > 0) Hairline()
            val on = c == selected
            Row(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 64.dp)
                    .background(
                        if (on) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.background,
                        MaterialTheme.shapes.medium,
                    )
                    .selectable(selected = on, role = Role.RadioButton, onClick = { onSelect(c) })
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SoundGlyph(c, MaterialTheme.colorScheme.onSurface)
                Spacer(Modifier.width(16.dp))
                Column(Modifier.weight(1f)) {
                    Text(c.label, style = MaterialTheme.typography.titleMedium)
                    Text(
                        c.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Box(Modifier.size(24.dp), contentAlignment = Alignment.Center) {
                    if (on) Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(20.dp))
                }
            }
        }
    }
}

@Composable
private fun VolumeRow(volume: Int, actions: HomeActions) {
    val label = stringResource(R.string.volume_percent, volume)
    Row(verticalAlignment = Alignment.CenterVertically) {
        Slider(
            value = volume.toFloat(),
            onValueChange = { actions.setVolume(it.toInt()) },
            onValueChangeFinished = actions.volumeSettled,
            valueRange = 0f..100f,
            colors = SliderDefaults.colors(
                thumbColor = MaterialTheme.colorScheme.primary,
                activeTrackColor = MaterialTheme.colorScheme.primary,
                inactiveTrackColor = LocalOff.current,
            ),
            modifier = Modifier.weight(1f).semantics { stateDescription = label },
        )
        Spacer(Modifier.width(16.dp))
        Text(label, style = GaleneType.meta.copy(fontSize = 14.sp), maxLines = 1, softWrap = false, modifier = Modifier.widthIn(min = 48.dp))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TimerChoices(minutes: Int, onSet: (Int) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SleepTimer.Choices.forEach { m ->
            FilterChip(
                selected = m == minutes,
                onClick = { onSet(m) },
                label = {
                    Text(if (m == 0) stringResource(R.string.timer_off) else stringResource(R.string.timer_minutes, m))
                },
                shape = MaterialTheme.shapes.extraSmall,
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                    selectedLabelColor = MaterialTheme.colorScheme.onSurface,
                ),
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true, selected = m == minutes,
                    borderColor = MaterialTheme.colorScheme.outline,
                    selectedBorderColor = MaterialTheme.colorScheme.outline,
                ),
                modifier = Modifier.heightIn(min = 48.dp),
            )
        }
    }
}
