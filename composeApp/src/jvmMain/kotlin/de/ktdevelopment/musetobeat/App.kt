@file:OptIn(ExperimentalUuidApi::class)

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
import de.ktdevelopment.musetobeat.beatcoach.BEAT_COACH_BINARY_FILE_EXTENSION
import de.ktdevelopment.musetobeat.beatcoach.SerializableSong
import de.ktdevelopment.musetobeat.beatcoach.songSerializer
import io.github.vinceglb.filekit.PlatformFile
import io.github.vinceglb.filekit.dialogs.FileKitMode
import io.github.vinceglb.filekit.dialogs.FileKitType
import io.github.vinceglb.filekit.dialogs.compose.rememberFilePickerLauncher
import io.github.vinceglb.filekit.extension
import io.github.vinceglb.filekit.toKotlinxIoPath
import io.github.vinceglb.filekit.utils.div
import kotlinx.io.files.Path
import org.jetbrains.compose.ui.tooling.preview.Preview
import kotlin.uuid.ExperimentalUuidApi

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
            var fileDestination by remember { mutableStateOf<Path?>(null) }
            var serializableSongHolder by remember { mutableStateOf<SerializableSong?>(null) }
            var audioFileSource by remember { mutableStateOf<PlatformFile?>(null) }

            var resultingBeatCoachBinary by remember { mutableStateOf<PlatformFile?>(null) }

            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "Musescore Datei zu BeatCoach Datei",
            )
            Spacer(modifier = Modifier.height(16.dp))

            val museFileLauncher = rememberFilePickerLauncher(
                type = FileKitType.File(listOf("mscz")),
                mode = FileKitMode.Single,
            ) { file ->
                if (file == null) return@rememberFilePickerLauncher
                val song = MusescorePartImporter.parseMusescoreXMl(file.toKotlinxIoPath().toString())
                fileDestination = file.toKotlinxIoPath().parent!! / "${song.name}.$BEAT_COACH_BINARY_FILE_EXTENSION"
                serializableSongHolder = song
            }

            val audioFileLauncher = rememberFilePickerLauncher(
                type = FileKitType.File(),
                mode = FileKitMode.Single,
            ) { file ->
                if (file == null) return@rememberFilePickerLauncher
                audioFileSource = file
                serializableSongHolder = serializableSongHolder!!.copy(audioFileExtension = file.extension)
            }

            Row {
                OutlinedButton(
                    onClick = { museFileLauncher.launch() },
                ) {
                    Text(text = "MSCZ Datei auswählen")
                }

                serializableSongHolder.let { song ->
                    if (song != null) {
                        Spacer(modifier = Modifier.width(16.dp))
                        OutlinedButton(
                            onClick = { audioFileLauncher.launch() },
                        ) {
                            Text(text = "Audio Datei auswählen")
                        }
                        Spacer(modifier = Modifier.width(16.dp))
                        Button(
                            onClick = {
                                fileDestination.let { destination ->
                                    if (destination != null) {
                                        BeatCoachBinaryCreator.createZip(destination, song, audioFileSource)
                                        resultingBeatCoachBinary = PlatformFile(destination)
                                        ProcessBuilder("open", destination.parent.toString()).start()
                                    }
                                }
                            },
                        ) {
                            Text(text = "Speichern")
                        }
                    }
                }
            }

            Row {
                Column {
                    Text("Input: ")
                    Spacer(modifier = Modifier.height(16.dp))
                    serializableSongHolder.let { song ->
                        if (song != null) {
                            val songJson = songSerializer.encodeToString(song)
                            Text(text = songJson)
                        }
                    }
                }
                Spacer(modifier = Modifier.width(64.dp))
                Column {
                    Text("Output: ")
                    Spacer(modifier = Modifier.height(16.dp))
                    resultingBeatCoachBinary.let { beatCoachBinary ->
                        if (beatCoachBinary != null) {
                            val songJson = songSerializer.encodeToString(BeatCoachBinaryReader.read(beatCoachBinary))
                            Text(text = songJson)
                        }
                    }
                }
            }

        }
    }
}
