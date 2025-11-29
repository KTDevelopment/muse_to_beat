package de.ktdevelopment.musetobeat

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import de.ktdevelopment.musetobeat.beatcoach.SerializableSong
import io.github.vinceglb.filekit.absolutePath
import io.github.vinceglb.filekit.dialogs.FileKitMode
import io.github.vinceglb.filekit.dialogs.FileKitType
import io.github.vinceglb.filekit.dialogs.compose.rememberFilePickerLauncher
import io.github.vinceglb.filekit.parent
import kotlinx.serialization.json.Json
import org.jetbrains.compose.ui.tooling.preview.Preview
import java.nio.file.Files
import kotlin.io.path.Path

val json = Json { prettyPrint = true }

@Composable
@Preview
fun App() {
    MaterialTheme {
        Column(
            modifier = Modifier
                .background(MaterialTheme.colorScheme.primaryContainer)
                .safeContentPadding()
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            var fileDestination by remember { mutableStateOf<String?>(null) }
            var serializableSongHolder by remember { mutableStateOf<SerializableSong?>(null) }
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "Musescore Datei zu BeatCoach Datei",
            )
            Spacer(modifier = Modifier.height(16.dp))

            val launcher = rememberFilePickerLauncher(
                type = FileKitType.File(listOf("mscz")),
                mode = FileKitMode.Single,
            ) { file ->
                if (file == null) return@rememberFilePickerLauncher
                val song = MusescorePartImporter.parseMusescoreXMl(file.absolutePath())
                fileDestination = file.parent()!!.absolutePath() + "/" + song.name + ".beatc"
                serializableSongHolder = song
            }

            Row {
                OutlinedButton(
                    onClick = { launcher.launch() },
                ) {
                    Text(text = "Datei auswählen")
                }
                serializableSongHolder.let { song ->
                    val songJson = json.encodeToString(song)
                    if (song != null) {
                        Spacer(modifier = Modifier.width(16.dp))
                        Button(
                            onClick = {
                                fileDestination.let { destination ->
                                    if (destination != null) {
                                        Files.write(Path(destination), songJson.toByteArray())
                                    }
                                }
                            },
                        ) {
                            Text(text = "Speichern")
                        }
                    }
                }
            }

            serializableSongHolder.let { song ->
                val songJson = json.encodeToString(song)
                if (song != null) {
                    Text(text = songJson)
                }
            }
        }
    }
}
