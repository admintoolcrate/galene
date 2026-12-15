package cc.toolcrate.galene.ui.home

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.background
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Button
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.animation.core.withInfiniteAnimationFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.draw.drawBehind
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
import cc.toolcrate.galene.sound.SleepTimer
import cc.toolcrate.galene.sound.Sound
import cc.toolcrate.galene.sound.formatDuration
import cc.toolcrate.galene.ui.components.AppHeader
import cc.toolcrate.galene.ui.components.GaleneIdentity
import cc.toolcrate.galene.ui.components.Gap
import cc.toolcrate.galene.ui.components.Hairline
import cc.toolcrate.galene.ui.components.SectionHeading
import cc.toolcrate.galene.ui.components.TickBar
import cc.toolcrate.galene.ui.theme.GaleneType
import cc.toolcrate.galene.ui.theme.LocalOff
import cc.toolcrate.galene.ui.theme.LocalReducedMotion
import cc.toolcrate.galene.ui.theme.capped
import kotlin.math.abs
import kotlinx.coroutines.launch

class HomeActions(
    val toggle: () -> Unit = {},
    val stop: () -> Unit = {},
    val selectSound: (Sound) -> Unit = {},
    val setVolume: (Int) -> Unit = {},
    val volumeSettled: () -> Unit = {},
    val setTimer: (Int) -> Unit = {},
    val openSettings: () -> Unit = {},
)

/**
 * Galene's home, the sea line (docs/family-look.md, "Each app's own"): the header row, the sound's
 * name set large and light, one horizon drawn from the sound, the colour scale, the sleep timer as
 * ticks, then Sounds and Play. Hold the line and drag up for brighter, down for deeper.
 */
@Composable
fun HomeScreen(state: PlayerState, actions: HomeActions) {
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
      Column(Modifier.fillMaxSize()) {
        AppHeader(
            GaleneIdentity,
            Modifier.windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Top)),
            meta = statusLabel(state).lowercase(),
        ) {
            IconButton(onClick = actions.openSettings) {
                Icon(Icons.Outlined.Settings, contentDescription = stringResource(R.string.settings))
            }
        }
        // The line is a horizon: the page above it, and everything under it on the sea (card colour)
        // down to the bottom of the page, so the sea has no edge of its own.
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
        ) {
            Column(
                Modifier
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                    .padding(horizontal = 20.dp),
            ) {
                SoundName(state.sound)
            }
            SeaLine(state, actions.selectSound)
            Column(
                Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom))
                    .padding(start = 20.dp, end = 20.dp, bottom = 32.dp),
            ) {
                Gap(8.dp)
                ColourScale(state.sound, actions.selectSound)
                TimerTicks(state)
                Gap(24.dp)
                Controls(state, actions)

                SectionHeading(stringResource(R.string.nature))
                SoundList(state.sound, actions.selectSound)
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
}

/** The sound's name in Geist 200 at 88 sp, made smaller only if it wouldn't fit on one line. */
@Composable
private fun SoundName(sound: Sound) {
    val style = GaleneType.soundName.capped()
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val room = with(density) { maxWidth.toPx() }
        val natural = measurer.measure(sound.shortName, style).size.width.toFloat()
        val fitted: TextStyle = if (natural <= room) style else
            style.copy(fontSize = style.fontSize * (room / natural) * 0.98f, lineHeight = style.lineHeight * (room / natural))
        Text(
            sound.shortName,
            style = fitted,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.semantics {
                heading()
                liveRegion = LiveRegionMode.Polite
                contentDescription = sound.label
            },
        )
    }
}

/**
 * The horizon, full width: the page above, the card colour below, and between them one 1.5 dp ink
 * line drawn from [PlayerState.sound]. It moves only while playing, and is drawn still when the
 * phone's animations are off. With the sleep timer running it sinks as the time runs out.
 */
@Composable
private fun SeaLine(state: PlayerState, onTune: (Sound) -> Unit, height: Dp = 84.dp) {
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
    val sound by rememberUpdatedState(state.sound)
    val follow = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val step = with(LocalDensity.current) { 40.dp.toPx() }
    val reach = with(LocalDensity.current) { 28.dp.toPx() }

    val brighter = stringResource(R.string.brighter)
    val deeper = stringResource(R.string.deeper)
    val described = stringResource(R.string.sea_line, state.sound.label)
    val ink = MaterialTheme.colorScheme.onSurface
    val below = MaterialTheme.colorScheme.surfaceContainerLow
    val points = horizon(state.sound, time)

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
                    change.consume()
                    travelled += dy
                    scope.launch { follow.snapTo((follow.value + dy).coerceIn(-reach, reach)) }
                    while (abs(travelled) >= step) {
                        val up = travelled < 0
                        onTune(if (up) sound.brighter() else sound.deeper())
                        travelled += if (up) step else -step
                    }
                }
            }
            .semantics {
                contentDescription = described
                customActions = listOf(
                    CustomAccessibilityAction(brighter) { onTune(sound.brighter()); true },
                    CustomAccessibilityAction(deeper) { onTune(sound.deeper()); true },
                )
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

/** violet blue white pink brown, in mono; the chosen colour in the accent. A tap chooses it. */
@Composable
private fun ColourScale(selected: Sound, onSelect: (Sound) -> Unit) {
    // A row at ordinary sizes; with very large text it wraps between words, never inside one.
    FlowRow(
        Modifier.fillMaxWidth().selectableGroup(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        val mark = MaterialTheme.colorScheme.primary
        Sound.Scale.forEach { c ->
            val on = c == selected
            Box(
                Modifier
                    .heightIn(min = 48.dp)
                    .widthIn(min = 48.dp)
                    .selectable(selected = on, role = Role.RadioButton, onClick = { onSelect(c) })
                    .semantics { contentDescription = c.label },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    c.shortName.lowercase(),
                    // Words, so Geist, not mono (mono is for figures and short meta).
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontWeight = if (on) FontWeight.Medium else FontWeight.Normal,
                    ),
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier
                        .padding(horizontal = 4.dp)
                        // The chosen one is underlined with a short stroke, like the line above, so
                        // it doesn't rest on colour alone (in Mono, the accent is plain ink).
                        .drawBehind {
                            if (on) {
                                val y = size.height + 4.dp.toPx()
                                drawLine(mark, Offset(0f, y), Offset(size.width, y), 1.5.dp.toPx(), StrokeCap.Round)
                            }
                        },
                    color = if (on) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/** The sleep timer as ticks: how much is left, with a mono line under it. */
@Composable
private fun TimerTicks(state: PlayerState) {
    val line = timerLine(state) ?: return
    Gap(12.dp)
    val left = when {
        state.status == Status.Stopped -> 1f
        else -> state.timerLeftMs / (state.timerMinutes * 60_000f)
    }
    TickBar(left)
    Gap(8.dp)
    Text(line.lowercase(), style = GaleneType.meta, color = MaterialTheme.colorScheme.onSurfaceVariant)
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

/** The nature sounds as plain names on hairlines. The colours are chosen on the line and its scale. */
@Composable
private fun SoundList(selected: Sound, onSelect: (Sound) -> Unit) {
    Column(Modifier.selectableGroup()) {
        run {
            Sound.of(Category.Nature).forEach { c ->
                val on = c == selected
                Row(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .selectable(selected = on, role = Role.RadioButton, onClick = { onSelect(c) }),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(c.label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                    Box(Modifier.size(24.dp), contentAlignment = Alignment.Center) {
                        if (on) Icon(Icons.Filled.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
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
    state.status == Status.Stopped -> stringResource(R.string.timer_meta_set, state.timerMinutes)
    state.status == Status.Paused -> stringResource(R.string.timer_meta_held, formatDuration(state.timerLeftMs))
    else -> stringResource(R.string.timer_meta_left, formatDuration(state.timerLeftMs))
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
