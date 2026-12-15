package cc.toolcrate.galene.ui.about

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import cc.toolcrate.galene.BuildConfig
import cc.toolcrate.galene.R
import cc.toolcrate.galene.sound.Sound
import cc.toolcrate.galene.ui.components.Gap
import cc.toolcrate.galene.ui.components.Hairline
import cc.toolcrate.galene.ui.components.SectionHeading
import cc.toolcrate.galene.ui.theme.GaleneType
import cc.toolcrate.galene.ui.components.PassageLine
import cc.toolcrate.galene.ui.settings.ScreenTop
import cc.toolcrate.galene.ui.theme.capped

@Composable
fun AboutScreen(onBack: () -> Unit) {
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .verticalScroll(rememberScrollState())
                .padding(bottom = 40.dp),
        ) {
            ScreenTop(stringResource(R.string.about), onBack)
            Column(Modifier.padding(horizontal = 20.dp)) {
                Gap(16.dp)
                PassageLine {
                    Text(stringResource(R.string.about_name), style = GaleneType.passage.capped())
                }
                Gap(8.dp)
                Paragraph(R.string.about_what)

                SectionHeading(stringResource(R.string.about_colours_title))
                Paragraph(R.string.about_colours)

                SectionHeading(stringResource(R.string.about_nature_title))
                Paragraph(R.string.about_nature)

                SectionHeading(stringResource(R.string.about_recordings_title))
                Paragraph(R.string.about_recordings)
                for (sound in Sound.recorded) {
                    val r = sound.recording ?: continue
                    Text(
                        stringResource(R.string.about_recording_credit, sound.label, r.title, r.author, r.url.removePrefix("https://")),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                }

                SectionHeading(stringResource(R.string.about_playing_title))
                Paragraph(R.string.about_playing)

                SectionHeading(stringResource(R.string.sleep_timer))
                Paragraph(R.string.about_timer)

                SectionHeading(stringResource(R.string.about_private_title))
                Paragraph(R.string.about_private)

                SectionHeading(stringResource(R.string.about_family_title))
                Paragraph(R.string.about_family)
                Gap(8.dp)
                for ((name, line) in Family) {
                    Column(Modifier.fillMaxWidth().padding(vertical = 10.dp).semantics(mergeDescendants = true) {}) {
                        Text(name, style = MaterialTheme.typography.titleMedium)
                        Text(stringResource(line), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Hairline()
                }

                SectionHeading(stringResource(R.string.about_licences_title))
                Paragraph(R.string.about_licences)
                Gap(16.dp)
                Text(
                    stringResource(R.string.about_version, BuildConfig.VERSION_NAME),
                    style = GaleneType.meta,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/** The other four apps, each with its one line (the family row). */
private val Family = listOf(
    "Stagira" to R.string.family_stagira,
    "Lyceum" to R.string.family_lyceum,
    "Telos" to R.string.family_telos,
    "Kairos" to R.string.family_kairos,
)

@Composable
private fun Paragraph(id: Int) {
    Text(
        stringResource(id),
        style = MaterialTheme.typography.bodyLarge,
        modifier = Modifier.padding(top = 8.dp),
    )
}
