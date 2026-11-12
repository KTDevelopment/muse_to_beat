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
import de.ktdevelopment.musetobeat.beatcoach.*
import io.github.vinceglb.filekit.*
import io.github.vinceglb.filekit.dialogs.FileKitMode
import io.github.vinceglb.filekit.dialogs.FileKitType
import io.github.vinceglb.filekit.dialogs.compose.rememberDirectoryPickerLauncher
import io.github.vinceglb.filekit.dialogs.compose.rememberFilePickerLauncher
import io.github.vinceglb.filekit.utils.div
import kotlinx.io.files.Path
import org.jetbrains.compose.ui.tooling.preview.Preview
import java.util.*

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
            var audioFolderFiles by remember { mutableStateOf<List<PlatformFile>>(emptyList()) }
            var documentFolderFiles by remember { mutableStateOf<List<PlatformFile>>(emptyList()) }

            var resultingBeatCoachBinary by remember { mutableStateOf<PlatformFile?>(null) }

            val museFileLauncher = rememberFilePickerLauncher(
                type = FileKitType.File(listOf("mscz")),
                mode = FileKitMode.Single,
            ) { file ->
                if (file == null) return@rememberFilePickerLauncher
                val museFilePath = file.toKotlinxIoPath()
                val parentPath = museFilePath.parent
                val song = MusescorePartImporter.parseMusescoreXMl(museFilePath.toString())
                checkNotNull(parentPath) {
                    "MuseScore file must be in a folder"
                }
                fileDestination = parentPath / "${song.name}.$BEAT_COACH_ARCHIVE_FILE_EXTENSION"
                serializableSongHolder = song

                val exportFolder = PlatformFile(parentPath).findChildFolder("EXPORT")
                val audioFolder = exportFolder?.findChildFolder("_Audios")
                    ?: exportFolder?.findChildFolder("_Audio")

                documentFolderFiles = exportFolder?.listFilesInFolder().orEmpty()
                audioFolderFiles = audioFolder?.listFilesInFolder().orEmpty()
            }

            val audioFolderLauncher = rememberDirectoryPickerLauncher(
                title = "Audio Ordner auswählen",
            ) { folder ->
                if (folder == null) return@rememberDirectoryPickerLauncher
                audioFolderFiles = folder.listFilesInFolder()
            }

            val documentFolderLauncher = rememberDirectoryPickerLauncher(
                title = "Dokumente Ordner auswählen",
            ) { folder ->
                if (folder == null) return@rememberDirectoryPickerLauncher
                documentFolderFiles = folder.listFilesInFolder()
            }

            Spacer(modifier = Modifier.height(16.dp))
            Row(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Musescore Datei zu BeatCoach Datei",
                )
                Spacer(modifier = Modifier.width(16.dp))
                Button(
                    onClick = {
                        val song = serializableSongHolder
                        val destination = fileDestination
                        if (song != null && destination != null) {
                            val audioTracks = audioFolderFiles.map { file ->
                                createAudioTrack(file) to file
                            }
                            val notenFolder = SerializableDocumentFolder(
                                id = UUID.randomUUID().toString(),
                                name = "Noten",
                                sortOrder = 0,
                            )
                            val documents = documentFolderFiles.mapIndexed { index, file ->
                                createDocument(file, index, notenFolder.id) to file
                            }
                            val songToSave = song.copy(
                                audioFileExtension = audioFolderFiles.firstOrNull()?.extension
                                    ?: song.audioFileExtension,
                                audioTracks = audioTracks.map { it.first },
                                folders = if (documents.isNotEmpty()) listOf(notenFolder) else emptyList(),
                                documents = documents.map { it.first },
                            )
                            BeatCoachZip.packBeachCoachZipFile(
                                songJson = songSerializer.encodeToString(songToSave),
                                audioTracks = audioTracks,
                                outputFile = PlatformFile(destination),
                                documentFiles = documents,
                            )
                            resultingBeatCoachBinary = PlatformFile(destination)
                            ProcessBuilder("open", destination.parent.toString()).start()
                        }
                    },
                    enabled = serializableSongHolder != null,
                ) {
                    Text(text = "Speichern")
                }
            }
            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.Top,
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    OutlinedButton(
                        onClick = { museFileLauncher.launch() },
                    ) {
                        Text(text = "MSCZ Datei auswählen")
                    }
                    serializableSongHolder?.let { song ->
                        Spacer(modifier = Modifier.height(16.dp))
                        SongSummary(song)
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    OutlinedButton(
                        onClick = { audioFolderLauncher.launch() },
                    ) {
                        Text(text = "Audio Ordner auswählen")
                    }
                    if (audioFolderFiles.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "${audioFolderFiles.size} Audio Datei(en) ausgewählt",
                            style = MaterialTheme.typography.titleLarge,
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        audioFolderFiles.forEach { file ->
                            Text(
                                text = file.name,
                                style = MaterialTheme.typography.bodyLarge,
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    OutlinedButton(
                        onClick = { documentFolderLauncher.launch() },
                    ) {
                        Text(text = "Dokumente Ordner auswählen")
                    }
                    if (documentFolderFiles.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "${documentFolderFiles.size} Dokument(e) ausgewählt",
                            style = MaterialTheme.typography.titleLarge,
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        documentFolderFiles.forEach { file ->
                            Text(
                                text = file.name,
                                style = MaterialTheme.typography.bodyLarge,
                            )
                        }
                    }
                }
            }

        }
    }
}

@Composable
private fun SongSummary(song: SerializableSong) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = song.name,
            style = MaterialTheme.typography.titleLarge,
        )
        song.parts.forEach { part ->
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = part.summaryText(),
                style = MaterialTheme.typography.bodyLarge,
            )
        }
    }
}

private fun SerializablePartV2.summaryText(): String {
    val timeSignatureText = "${timeSignature.beatsPerBar}/${timeSignature.beatUnit}"
    val bars = timeSignature.numberOfBars
    val tempoText = when (this) {
        is SerializablePartV2.Phrase -> "${serializableBpm.value} BPM"
        is SerializablePartV2.Accelerando ->
            "accel. ${startSerializableBpm.value} → ${endSerializableBpm.value} BPM"
        is SerializablePartV2.Ritardando ->
            "rit. ${startSerializableBpm.value} → ${endSerializableBpm.value} BPM"
    }
    return "$name · $tempoText · $timeSignatureText · $bars Takte"
}

private fun PlatformFile.listFilesInFolder(): List<PlatformFile> =
    list()
        .filter { file -> file.isRegularFile() && !file.name.startsWith(".") }
        .sortedBy { file -> file.name.lowercase() }

private fun PlatformFile.findChildFolder(name: String): PlatformFile? =
    list().firstOrNull { file ->
        file.isDirectory() && file.name.equals(name, ignoreCase = true)
    }

private fun createAudioTrack(file: PlatformFile): SerializableAudioTrack =
    SerializableAudioTrack(
        id = UUID.randomUUID().toString(),
        name = file.nameWithoutExtension,
        audioFileExtension = file.extension,
        fileNameInZip = file.name,
    )

private fun createDocument(
    file: PlatformFile,
    sortOrder: Int,
    parentFolderId: String,
): SerializableDocument =
    SerializableDocument(
        id = UUID.randomUUID().toString(),
        parentFolderId = parentFolderId,
        name = file.nameWithoutExtension,
        sortOrder = sortOrder,
        fileNameInZip = file.name,
    )
