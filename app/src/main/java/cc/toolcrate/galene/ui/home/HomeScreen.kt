package cc.toolcrate.galene.ui.home

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.IntrinsicSize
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
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.animation.core.withInfiniteAnimationFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import cc.toolcrate.galene.ui.components.SoundIcon
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import cc.toolcrate.galene.sound.Mix
import cc.toolcrate.galene.sound.Preset
import cc.toolcrate.galene.ui.components.SoundTile
import kotlin.math.roundToInt
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cc.toolcrate.galene.R
import cc.toolcrate.galene.playback.PlayerState
import cc.toolcrate.galene.playback.Status
import cc.toolcrate.galene.sound.Category
import cc.toolcrate.galene.sound.Group
import cc.toolcrate.galene.sound.SleepTimer
import cc.toolcrate.galene.sound.Sound
import cc.toolcrate.galene.sound.formatDuration
import cc.toolcrate.galene.ui.components.AppHeader
import cc.toolcrate.galene.ui.components.GaleneIdentity
import cc.toolcrate.galene.ui.components.Gap
import cc.toolcrate.galene.ui.components.Hairline
import cc.toolcrate.galene.ui.components.SectionHeading
import cc.toolcrate.galene.ui.theme.GaleneType
import cc.toolcrate.galene.ui.theme.LocalOff
import cc.toolcrate.galene.ui.theme.LocalReducedMotion
import cc.toolcrate.galene.ui.theme.capped
import kotlin.math.abs
import kotlinx.coroutines.launch

class HomeActions(
    val toggle: () -> Unit = {},
    val stop: () -> Unit = {},
    /** Play a sound alone. */
    val selectSound: (Sound) -> Unit = {},
    /** Add a sound to the mix, or take it out. */
    val toggleSound: (Sound) -> Unit = {},
    /** A sound's level in the mix, 0..100, while its slider moves; [levelSettled] when let go. */
    val setLevel: (Sound, Int) -> Unit = { _, _ -> },
    val levelSettled: () -> Unit = {},
    val toggleMute: (Sound) -> Unit = {},
    val toggleSolo: (Sound) -> Unit = {},
    val clearSolo: () -> Unit = {},
    val setBalance: (Sound, Int) -> Unit = { _, _ -> },
    /** The colour scale and the sea line: set the mix's noise colour. */
    val tuneColour: (Sound) -> Unit = {},
    val loadPreset: (Preset) -> Unit = {},
    val savePreset: (String) -> Unit = {},
    val deletePreset: (Preset) -> Unit = {},
    val editPreset: (Preset, String, Boolean) -> Unit = { _, _, _ -> },
    val setVolume: (Int) -> Unit = {},
    val volumeSettled: () -> Unit = {},
    val setTimer: (Int) -> Unit = {},
    val openSettings: () -> Unit = {},
)

/**
 * Galene's home, the sea line (docs/family-look.md, "Each app's own"): the header row, what's
 * playing set large and light, one horizon drawn from the mix, the sleep timer as ticks, Play;
 * then the mix with a level for each sound, the presets, and every sound to add, by group.
 * Hold the line and drag up for brighter, down for deeper.
 */
@Composable
fun HomeScreen(state: PlayerState, actions: HomeActions) {
    var timerExpanded by rememberSaveable { mutableStateOf(false) }
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(Modifier.fillMaxSize()) {
            AppHeader(
                GaleneIdentity,
                Modifier.windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Top)),
                meta = (timerLine(state) ?: statusLabel(state)).lowercase(),
            ) {
                IconButton(onClick = actions.openSettings) {
                    Icon(Icons.Outlined.Settings, contentDescription = stringResource(R.string.settings))
                }
            }
            // Only the content scrolls. A single transport remains reachable at every scroll position.
            Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())) {
                Column(
                    Modifier.windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                        .padding(horizontal = 20.dp),
                ) {
                    SoundName(state.shortTitle)
                    NoiseTuning(state.mix, actions.tuneColour)
                }
                SeaLine(state, actions.tuneColour)
                Column(
                    Modifier.fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surfaceContainerLow)
                        .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                        .padding(horizontal = 20.dp),
                ) {
                    Gap(8.dp)
                    Text(stringResource(R.string.volume), style = MaterialTheme.typography.titleMedium)
                    VolumeRow(state.volume, actions)
                    Hairline()
                    val timerValue = if (state.timerMinutes == 0) stringResource(R.string.timer_off)
                        else stringResource(R.string.timer_minutes, state.timerMinutes)
                    DisclosureRow(
                        title = stringResource(R.string.sleep_timer),
                        summary = timerValue,
                        expanded = timerExpanded,
                        onToggle = { timerExpanded = !timerExpanded },
                    )
                    if (timerExpanded) {
                        TimerChoices(state.timerMinutes) { minutes ->
                            actions.setTimer(minutes)
                            timerExpanded = false
                        }
                        Gap(8.dp)
                        Text(
                            stringResource(R.string.timer_note),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Gap(12.dp)
                    }
                    Hairline()
                    SectionHeading(stringResource(R.string.in_the_mix))
                    MixList(state, actions)
                }
                SectionHeading(
                    stringResource(R.string.mixes),
                    Modifier.fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surfaceContainerLow)
                        .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                        .padding(horizontal = 20.dp),
                )
                QuickMixes(state, actions)
                Column(
                    Modifier.fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surfaceContainerLow)
                        .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                        .padding(start = 20.dp, end = 20.dp, bottom = 24.dp),
                ) {
                    SectionHeading(stringResource(R.string.sound_library))
                    SoundList(state.mix, actions)
                    Gap(24.dp)
                    Hairline()
                    Gap(16.dp)
                    Text(
                        stringResource(R.string.privacy_line),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Column(
                Modifier.fillMaxWidth()
                    .background(MaterialTheme.colorScheme.background)
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom)),
            ) {
                Hairline()
                Column(Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
                    Controls(state, actions)
                }
            }
        }
    }
}

/** Text-labelled disclosure, with the current value and an accessible expanded state. */
@Composable
private fun DisclosureRow(title: String, summary: String, expanded: Boolean, onToggle: () -> Unit) {
    val state = stringResource(if (expanded) R.string.disclosure_expanded else R.string.disclosure_collapsed)
    Row(
        Modifier.fillMaxWidth().heightIn(min = 48.dp)
            .clickable(role = Role.Button, onClick = onToggle)
            .semantics { stateDescription = state }
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            if (LocalDensity.current.fontScale > 1.3f) {
                Text(summary, style = GaleneType.meta, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        if (LocalDensity.current.fontScale <= 1.3f) {
            Text(summary, style = GaleneType.meta, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Text(if (expanded) "−" else "+", style = MaterialTheme.typography.titleLarge)
    }
}

/**
 * What's playing in Geist 200 at 88 sp: a sound's name, a preset's, or the sounds of a mix. Made
 * smaller to fit one line, but never below [MIN_NAME] sp: a longer mix wraps instead.
 */
@Composable
private fun SoundName(name: String) {
    val style = GaleneType.soundName.capped()
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val room = with(density) { maxWidth.toPx() }
        val natural = measurer.measure(name, style).size.width.toFloat()
        val scale = if (natural <= room) 1f else maxOf(room / natural * 0.98f, MIN_NAME / style.fontSize.value)
        val fitted: TextStyle = style.copy(fontSize = style.fontSize * scale, lineHeight = style.lineHeight * scale)
        Text(
            name,
            style = fitted,
            maxLines = 3,
            modifier = Modifier.semantics {
                heading()
                liveRegion = LiveRegionMode.Polite
            },
        )
    }
}

private const val MIN_NAME = 44f

/** The horizon gesture is a shortcut, not the only way to tune the noise colour. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NoiseTuning(mix: Mix, onTune: (Sound) -> Unit) {
    val colour = mix.colour
    val canTune = colour != null || !mix.isFull
    val basis = colour ?: mix.lead
    val description = when {
        !canTune -> stringResource(R.string.tuning_full)
        colour != null -> stringResource(R.string.tuning_colour, colour.shortName)
        mix.isSolo -> stringResource(R.string.tuning_replace)
        else -> stringResource(R.string.tuning_add)
    }
    Column(Modifier.fillMaxWidth()) {
        Text(description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton(
                onClick = { onTune(basis.deeper()) },
                enabled = canTune && basis.deeper() != basis,
                modifier = Modifier.heightIn(min = 48.dp),
                contentPadding = PaddingValues(horizontal = 8.dp),
            ) { Text(stringResource(R.string.deeper)) }
            TextButton(
                onClick = { onTune(basis.brighter()) },
                enabled = canTune && basis.brighter() != basis,
                modifier = Modifier.heightIn(min = 48.dp),
                contentPadding = PaddingValues(horizontal = 8.dp),
            ) { Text(stringResource(R.string.brighter)) }
        }
    }
}

/**
 * The horizon, full width: the page above, the card colour below, and between them one 1.5 dp ink
 * line drawn from [PlayerState.sound]. It moves only while playing, and is drawn still when the
 * phone's animations are off. With the sleep timer running it sinks as the time runs out.
 */
@Composable
private fun SeaLine(state: PlayerState, onTune: (Sound) -> Unit, height: Dp = 64.dp) {
    val reduced = LocalReducedMotion.current
    val playing = state.status == Status.Playing && !state.fadingOut
    var time by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(playing, reduced) {
        if (!playing || reduced) return@LaunchedEffect
        val start = time
        val t0 = withInfiniteAnimationFrameNanos { it }
        while (true) withInfiniteAnimationFrameNanos { time = start + (it - t0) / 1e9f }
    }
    // How far the line has sunk: 0 at the top, 1 at the bottom when the timer runs out.
    val timerOn = state.timerMinutes > 0 && state.status != Status.Stopped
    val sink = if (timerOn) 1f - (state.timerLeftMs / (state.timerMinutes * 60_000f)).coerceIn(0f, 1f) else 0f

    // Dragging: the line follows the finger a little; every step's worth tunes one colour.
    // What the line tunes: the mix's colour, or from the middle of the scale if it has none.
    val sound by rememberUpdatedState(state.mix.colour ?: state.sound)
    val canTune = state.mix.colour != null || !state.mix.isFull
    val tuningAllowed by rememberUpdatedState(canTune)
    val follow = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val step = with(LocalDensity.current) { 40.dp.toPx() }
    val reach = with(LocalDensity.current) { 28.dp.toPx() }

    val brighter = stringResource(R.string.brighter)
    val deeper = stringResource(R.string.deeper)
    val described = stringResource(R.string.sea_line, state.title)
    val ink = MaterialTheme.colorScheme.onSurface
    val below = MaterialTheme.colorScheme.surfaceContainerLow
    val points = horizon(state.audibleMix, time)

    Canvas(
        Modifier
            .fillMaxWidth()
            .height(height)
            .pointerInput(Unit) {
                var travelled = 0f
                detectVerticalDragGestures(
                    onDragStart = { travelled = 0f },
                    onDragEnd = { scope.launch { if (reduced) follow.snapTo(0f) else follow.animateTo(0f, tween(150)) } },
                    onDragCancel = { scope.launch { follow.snapTo(0f) } },
                ) { change, dy ->
                    if (!tuningAllowed) return@detectVerticalDragGestures
                    change.consume()
                    travelled += dy
                    scope.launch { follow.snapTo((follow.value + dy).coerceIn(-reach, reach)) }
                    while (abs(travelled) >= step) {
                        val up = travelled < 0
                        val next = if (up) sound.brighter() else sound.deeper()
                        if (next != sound) onTune(next)
                        travelled += if (up) step else -step
                    }
                }
            }
            .semantics {
                contentDescription = described
                customActions = if (!canTune) emptyList() else buildList {
                    if (sound.brighter() != sound) add(CustomAccessibilityAction(brighter) { onTune(sound.brighter()); true })
                    if (sound.deeper() != sound) add(CustomAccessibilityAction(deeper) { onTune(sound.deeper()); true })
                }
            },
    ) {
        val w = size.width
        val h = size.height
        val amp = 14.dp.toPx()
        val floorY = h - 10.dp.toPx()
        val top = amp + 12.dp.toPx()
        val base = top + sink * (floorY - amp - top) + follow.value
        val line = Path()
        points.forEachIndexed { i, v ->
            val x = w * i / (points.size - 1)
            val y = base - v * amp
            if (i == 0) line.moveTo(x, y) else line.lineTo(x, y)
        }
        val body = Path().apply {
            addPath(line)
            lineTo(w, h); lineTo(0f, h); close()
        }
        drawPath(body, below)
        drawPath(line, ink, style = Stroke(1.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}



/** Play or Pause (primary), with a small Stop beside it while there's a sound. */
@Composable
private fun Controls(state: PlayerState, actions: HomeActions) {
    val playing = state.status == Status.Playing && !state.fadingOut
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        Button(
            onClick = actions.toggle,
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier.heightIn(min = 48.dp).weight(1f),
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
            // Stop: a small square, the usual sign, beside them rather than on a line of its own.
            val stop = stringResource(R.string.stop)
            OutlinedButton(
                onClick = actions.stop,
                shape = MaterialTheme.shapes.medium,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                contentPadding = PaddingValues(0.dp),
                modifier = Modifier.size(48.dp).semantics { contentDescription = stop },
            ) {
                Box(Modifier.size(12.dp).background(MaterialTheme.colorScheme.onSurface, MaterialTheme.shapes.extraSmall))
            }
        }
    }
}

/**
 * What's playing, a row for each sound: its icon, its name, its level, and a way to take it out
 * (not the last one: something always plays). Then Save as preset.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MixList(state: PlayerState, actions: HomeActions) {
    val mix = state.mix
    var expanded by rememberSaveable { mutableStateOf<Sound?>(null) }
    Column {
        state.soloLayer?.let { solo ->
            TextButton(onClick = actions.clearSolo, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(R.string.end_solo, solo.shortName))
            }
        }
        mix.layers.forEach { layer ->
            val name = layer.sound.label
            Row(Modifier.fillMaxWidth().heightIn(min = 56.dp), verticalAlignment = Alignment.CenterVertically) {
                SoundTile(layer.sound)
                Column(Modifier.weight(1f).padding(start = 14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(layer.sound.label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                        Text(
                            when {
                                state.soloLayer == layer.sound -> stringResource(R.string.solo)
                                state.soloLayer != null -> stringResource(R.string.layer_isolated_out)
                                layer.muted -> stringResource(R.string.muted)
                                else -> "${layer.level} %"
                            },
                            style = GaleneType.meta,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    val levelLabel = stringResource(R.string.level_of, name)
                    QuietSlider(
                        value = layer.level,
                        onValueChange = { actions.setLevel(layer.sound, it) },
                        onValueChangeFinished = actions.levelSettled,
                        modifier = Modifier.heightIn(min = 48.dp).semantics { contentDescription = levelLabel },
                    )
                }
                if (!mix.isSolo) {
                    IconButton(onClick = { actions.toggleSound(layer.sound) }) {
                        Icon(Icons.Outlined.Close, contentDescription = stringResource(R.string.take_out, name))
                    }
                }
            }
            val layerDetails = stringResource(R.string.layer_details_of, name)
            val summary = when {
                layer.muted -> stringResource(R.string.muted)
                layer.balance < 0 -> stringResource(R.string.balance_left, -layer.balance)
                layer.balance > 0 -> stringResource(R.string.balance_right, layer.balance)
                else -> stringResource(R.string.layer_details_default)
            }
            DisclosureRow(layerDetails, summary, expanded == layer.sound) {
                expanded = if (expanded == layer.sound) null else layer.sound
            }
            if (expanded == layer.sound) {
              FlowRow(Modifier.fillMaxWidth()) {
                val muteLabel = stringResource(if (layer.muted) R.string.unmute_sound else R.string.mute_sound, name)
                TextButton(onClick = { actions.toggleMute(layer.sound) },
                    modifier = Modifier.heightIn(min = 48.dp).semantics { contentDescription = muteLabel }) {
                    Text(stringResource(if (layer.muted) R.string.unmute else R.string.mute))
                }
                if (!mix.isSolo) {
                    val soloOn = state.soloLayer == layer.sound
                    val soloLabel = stringResource(if (soloOn) R.string.unsolo_sound else R.string.solo_sound, name)
                    TextButton(onClick = { actions.toggleSolo(layer.sound) },
                        modifier = Modifier.heightIn(min = 48.dp).semantics {
                            contentDescription = soloLabel
                            selected = soloOn
                        }) {
                        Text(stringResource(if (soloOn) R.string.unsolo else R.string.solo))
                    }
                }
              }
                Column(Modifier.fillMaxWidth().padding(horizontal = 8.dp)) {
                    Text(stringResource(R.string.balance), style = MaterialTheme.typography.titleSmall)
                    val position = when {
                        layer.balance < 0 -> stringResource(R.string.balance_left, -layer.balance)
                        layer.balance > 0 -> stringResource(R.string.balance_right, layer.balance)
                        else -> stringResource(R.string.balance_center)
                    }
                    Text(position, style = MaterialTheme.typography.bodyMedium)
                    val balanceLabel = stringResource(R.string.balance_of, name)
                    Slider(value = layer.balance.toFloat(), valueRange = -100f..100f,
                        onValueChange = { actions.setBalance(layer.sound, it.roundToInt()) },
                        onValueChangeFinished = actions.levelSettled,
                        modifier = Modifier.heightIn(min = 48.dp).semantics { contentDescription = balanceLabel })
                    TextButton(onClick = { actions.setBalance(layer.sound, 0); actions.levelSettled() }) {
                        Text(stringResource(R.string.balance_reset))
                    }
                }
            }
            Hairline()
        }
        var naming by remember { mutableStateOf(false) }
        TextButton(
            onClick = { naming = true },
            enabled = state.preset == null,
            // No inset, so the words line up with the names above.
            contentPadding = PaddingValues(end = 12.dp),
            modifier = Modifier.heightIn(min = 48.dp).padding(top = 4.dp),
        ) {
            Text(
                stringResource(if (state.preset != null) R.string.saved_as else R.string.save_as_preset, state.preset?.name ?: ""),
                style = GaleneType.button,
            )
        }
        if (naming) SavePresetDialog(mix.shortName, state.presets, onDismiss = { naming = false }) { actions.savePreset(it); naming = false }
    }
}

@Composable
private fun SavePresetDialog(suggested: String, presets: List<Preset>, onDismiss: () -> Unit, onSave: (String) -> Unit) {
    var name by remember { mutableStateOf(Preset.cleanName(suggested)) }
    val clean = Preset.cleanName(name)
    val replacing = presets.any { it.name.equals(clean, ignoreCase = true) }
    val full = presets.size >= Preset.MAX && !replacing
    val valid = clean.isNotEmpty() && !full
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.save_as_preset_title)) },
        text = {
            Column {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.replace("\n", " ").take(Preset.NAME_LENGTH) },
                    label = { Text(stringResource(R.string.preset_name)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
                    // A replacement requires pressing the explicit Replace button.
                    keyboardActions = KeyboardActions(onDone = { if (valid && !replacing) onSave(clean) }),
                    isError = full,
                )
                if (replacing || full) {
                    Text(stringResource(if (replacing) R.string.preset_replace_hint else R.string.preset_limit),
                        style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 8.dp))
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(clean) }, enabled = valid) {
                Text(stringResource(if (replacing) R.string.preset_replace else R.string.save))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

@Composable
private fun EditPresetDialog(
    preset: Preset,
    presets: List<Preset>,
    current: Mix,
    onDismiss: () -> Unit,
    onSave: (String, Boolean) -> Unit,
    onDelete: () -> Unit,
) {
    var name by remember(preset) { mutableStateOf(preset.name) }
    var replaceMix by remember(preset) { mutableStateOf(false) }
    val clean = Preset.cleanName(name)
    val duplicate = presets.any { it != preset && it.name.equals(clean, ignoreCase = true) }
    val valid = clean.isNotEmpty() && !duplicate
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.edit_preset)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.replace("\n", " ").take(Preset.NAME_LENGTH) },
                    label = { Text(stringResource(R.string.preset_name)) },
                    singleLine = true,
                    isError = duplicate,
                    supportingText = { if (duplicate) Text(stringResource(R.string.preset_name_taken)) },
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                )
                Text(stringResource(R.string.preset_saved_mix, preset.mix.shortName),
                    style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 12.dp))
                Row(
                    Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        .toggleable(value = replaceMix, enabled = current != preset.mix,
                            role = Role.Checkbox, onValueChange = { replaceMix = it }),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Checkbox(checked = replaceMix, onCheckedChange = null, enabled = current != preset.mix)
                    Column(Modifier.weight(1f).padding(start = 8.dp)) {
                        Text(stringResource(R.string.preset_use_current))
                        Text(current.shortName, style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                TextButton(onClick = onDelete) { Text(stringResource(R.string.delete), color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = { TextButton(onClick = { onSave(clean, replaceMix) }, enabled = valid) { Text(stringResource(R.string.save)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

/**
 * Mixes to play with one tap, as cards in a row: the person's own first, then the ready-made
 * ones. A tap plays it straight away. Edit or hold a personal preset to manage it.
 */
@Composable
internal fun QuickMixes(state: PlayerState, actions: HomeActions) {
    var managing by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Preset?>(null) }
    var deleting by remember { mutableStateOf<Preset?>(null) }
    val cs = MaterialTheme.colorScheme
    val play = stringResource(R.string.play)
    val delete = stringResource(R.string.delete)
    val edit = stringResource(R.string.edit_preset)
    if (state.presets.isNotEmpty()) {
        TextButton(onClick = { managing = true }, modifier = Modifier.padding(horizontal = 20.dp).heightIn(min = 48.dp)) {
            Text(stringResource(R.string.manage_presets))
        }
    }
    Row(
        Modifier
            .fillMaxWidth()
            .background(cs.surfaceContainerLow)
            .horizontalScroll(rememberScrollState())
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
            .padding(horizontal = 20.dp, vertical = 4.dp)
            .height(IntrinsicSize.Max),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Compact shelf; labels may wrap at larger system font sizes.
        state.allPresets.forEach { preset ->
            val on = preset == state.preset
            Column(
                Modifier
                    .width(148.dp)
                    .fillMaxHeight()
                    .clip(MaterialTheme.shapes.large)
                    .background(if (on) cs.secondaryContainer else cs.surface)
                    .border(1.dp, if (on) cs.primary else cs.outlineVariant, MaterialTheme.shapes.large)
                    .combinedClickable(
                        role = Role.Button,
                        onClickLabel = play,
                        onClick = { actions.loadPreset(preset) },
                        onLongClickLabel = if (preset.readyMade) null else edit,
                        onLongClick = if (preset.readyMade) null else ({ editing = preset }),
                    )
                    .semantics { selected = on }
                    .padding(12.dp),
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    preset.mix.sounds.forEach { SoundIcon(it, cs.onSurface, Modifier.size(20.dp)) }
                }
                Gap(8.dp)
                Text(preset.name, style = MaterialTheme.typography.titleMedium)
                Gap(4.dp)
                Text(
                    preset.mix.shortName,
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant,
                )
            }
        }
    }
    if (managing) {
        AlertDialog(
            onDismissRequest = { managing = false },
            title = { Text(stringResource(R.string.manage_presets)) },
            text = {
                Column(Modifier.fillMaxWidth().heightIn(max = 360.dp).verticalScroll(rememberScrollState())) {
                    state.presets.forEach { preset ->
                        val label = stringResource(R.string.edit_named_preset, preset.name)
                        TextButton(
                            onClick = { managing = false; editing = preset },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).semantics { contentDescription = label },
                        ) {
                            Text(preset.name, modifier = Modifier.weight(1f))
                            Text(stringResource(R.string.edit))
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { managing = false }) { Text(stringResource(R.string.manage_done)) } },
        )
    }
    editing?.let { preset ->
        EditPresetDialog(preset, state.presets, state.mix,
            onDismiss = { editing = null },
            onSave = { name, replaceMix -> actions.editPreset(preset, name, replaceMix); editing = null },
            onDelete = { editing = null; deleting = preset },
        )
    }
    deleting?.let { preset ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text(stringResource(R.string.delete_preset_title, preset.name)) },
            confirmButton = { TextButton(onClick = { actions.deletePreset(preset); deleting = null }) { Text(delete) } },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text(stringResource(R.string.cancel)) } },
        )
    }
}

/**
 * Every sound, with its icon: tap to add it to the mix or take it out; hold to play it alone.
 * The colours first, then nature, in one list: any of them goes with any other.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SoundList(mix: Mix, actions: HomeActions) {
    var filter by rememberSaveable { mutableStateOf<Group?>(null) }
    // A one-shot mode: never leave replacement armed after a selection or configuration change.
    var replacing by remember { mutableStateOf(false) }
    FilterChip(
        selected = replacing,
        onClick = { replacing = !replacing },
        label = { Text(stringResource(if (replacing) R.string.cancel_replace_mix else R.string.replace_mix)) },
        shape = MaterialTheme.shapes.extraSmall,
        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer),
        border = FilterChipDefaults.filterChipBorder(enabled = true, selected = replacing,
            borderColor = MaterialTheme.colorScheme.outline, selectedBorderColor = MaterialTheme.colorScheme.outline),
        modifier = Modifier.heightIn(min = 48.dp),
    )
    Text(
        stringResource(if (replacing) R.string.replace_mix_hint else R.string.library_hint),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Gap(8.dp)
    FlowRow(
        Modifier.selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        (listOf<Group?>(null) + Group.entries).forEach { group ->
            val on = group == filter
            FilterChip(
                selected = on,
                onClick = { filter = group },
                label = { Text(group?.label ?: stringResource(R.string.all_sounds)) },
                shape = MaterialTheme.shapes.extraSmall,
                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer),
                border = FilterChipDefaults.filterChipBorder(enabled = true, selected = on,
                    borderColor = MaterialTheme.colorScheme.outline, selectedBorderColor = MaterialTheme.colorScheme.outline),
                modifier = Modifier.heightIn(min = 48.dp),
            )
        }
    }
    Gap(8.dp)
    if (mix.isFull && !replacing) {
        Gap(8.dp)
        Text(
            stringResource(R.string.mix_full, Mix.MAX),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 4.dp),
        )
    }
    val alone = stringResource(R.string.play_alone)
    Group.entries.filter { filter == null || it == filter }.forEach { group ->
      if (filter == null) SectionHeading(group.label)
      Column {
        Sound.entries.filter { it.group == group }
            .sortedBy { if (it.category == Category.Noise) Sound.Scale.indexOf(it) else it.ordinal }
            .forEach { c ->
            val on = c in mix
            val enabled = replacing || on || !mix.isFull
            val onlySound = on && mix.isSolo
            val stringResourceForFull = stringResource(R.string.library_full_state)
            val rowAction = when {
                replacing -> stringResource(R.string.use_sound_alone, c.label)
                onlySound -> stringResource(R.string.only_sound)
                on -> stringResource(R.string.take_out, c.label)
                else -> stringResource(R.string.add_sound, c.label)
            }
            Row(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .combinedClickable(
                        enabled = enabled,
                        role = if (replacing) Role.Button else Role.Checkbox,
                        onClickLabel = rowAction,
                        onLongClickLabel = alone,
                        onLongClick = { replacing = false; actions.selectSound(c) },
                        onClick = {
                            if (replacing) {
                                replacing = false
                                actions.selectSound(c)
                            } else if (enabled && !onlySound) actions.toggleSound(c)
                        },
                    )
                    .semantics {
                        if (!replacing) toggleableState = ToggleableState(on)
                        if (!enabled) stateDescription = stringResourceForFull
                    },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SoundTile(c, selected = on)
                Column(Modifier.weight(1f).padding(start = 14.dp)) {
                    Text(c.label, style = MaterialTheme.typography.bodyLarge)
                    Text(
                        c.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (replacing) {
                    Text(stringResource(R.string.use_sound), style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary)
                } else {
                    Box(Modifier.size(24.dp), contentAlignment = Alignment.Center) {
                        if (enabled) Icon(
                            if (on) Icons.Filled.Check else Icons.Filled.Add,
                            contentDescription = null,
                            tint = if (on) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
            Hairline()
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
    state.status == Status.Stopped -> null
    state.status == Status.Paused -> stringResource(R.string.timer_meta_held, formatDuration(state.timerLeftMs))
    else -> stringResource(R.string.timer_meta_left, formatDuration(state.timerLeftMs))
}

@Composable
private fun VolumeRow(volume: Int, actions: HomeActions) {
    val label = stringResource(R.string.volume_percent, volume)
    val volumeName = stringResource(R.string.volume)
    Row(verticalAlignment = Alignment.CenterVertically) {
        QuietSlider(
            value = volume,
            onValueChange = actions.setVolume,
            onValueChangeFinished = actions.volumeSettled,
            modifier = Modifier.weight(1f).heightIn(min = 48.dp).semantics { contentDescription = volumeName; stateDescription = label },
        )
        Spacer(Modifier.width(16.dp))
        Text(label, style = GaleneType.meta.copy(fontSize = 14.sp), maxLines = 1, softWrap = false, modifier = Modifier.widthIn(min = 48.dp))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TimerChoices(minutes: Int, onSet: (Int) -> Unit) {
    var editing by remember { mutableStateOf(false) }
    val custom = minutes !in SleepTimer.Choices
    val customLabel = if (custom) stringResource(R.string.timer_custom_selected, minutes) else stringResource(R.string.timer_custom_title)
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
        FilterChip(
            selected = custom,
            onClick = { editing = true },
            label = { Text(if (custom) stringResource(R.string.timer_minutes, minutes) else stringResource(R.string.timer_custom)) },
            shape = MaterialTheme.shapes.extraSmall,
            colors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                selectedLabelColor = MaterialTheme.colorScheme.onSurface,
            ),
            border = FilterChipDefaults.filterChipBorder(
                enabled = true, selected = custom,
                borderColor = MaterialTheme.colorScheme.outline,
                selectedBorderColor = MaterialTheme.colorScheme.outline,
            ),
            modifier = Modifier.heightIn(min = 48.dp).semantics {
                contentDescription = customLabel
            },
        )
    }
    if (editing) CustomTimerDialog(
        initial = if (minutes > 0) minutes else 120,
        onDismiss = { editing = false },
        onSet = { onSet(it); editing = false },
    )
}

@Composable
private fun CustomTimerDialog(initial: Int, onDismiss: () -> Unit, onSet: (Int) -> Unit) {
    var text by remember { mutableStateOf(initial.toString()) }
    val value = text.toIntOrNull()?.takeIf { it in 1..SleepTimer.MAX_MINUTES }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.timer_custom_title)) },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it.filter { ch -> ch in '0'..'9' }.take(3) },
                label = { Text(stringResource(R.string.timer_duration)) },
                supportingText = { Text(stringResource(R.string.timer_duration_hint, SleepTimer.MAX_MINUTES)) },
                isError = text.isNotEmpty() && value == null,
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { value?.let(onSet) }),
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = {
            TextButton(onClick = { value?.let(onSet) }, enabled = value != null) {
                Text(stringResource(R.string.timer_set))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

/**
 * A slider in the family look: the active part in the accent, the rest in the "off" grey, and
 * no dot at the end of the track (Material's stop indicator read as a stray mark).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun QuietSlider(value: Int, onValueChange: (Int) -> Unit, onValueChangeFinished: () -> Unit, modifier: Modifier = Modifier) {
    val colors = SliderDefaults.colors(
        thumbColor = MaterialTheme.colorScheme.primary,
        activeTrackColor = MaterialTheme.colorScheme.primary,
        inactiveTrackColor = LocalOff.current,
    )
    Slider(
        value = value.toFloat(),
        onValueChange = { onValueChange(it.roundToInt()) },
        onValueChangeFinished = onValueChangeFinished,
        valueRange = 0f..100f,
        colors = colors,
        track = { SliderDefaults.Track(sliderState = it, colors = colors, drawStopIndicator = null) },
        modifier = modifier,
    )
}
