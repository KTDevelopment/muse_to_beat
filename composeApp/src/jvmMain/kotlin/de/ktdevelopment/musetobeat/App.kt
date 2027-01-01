package de.ktdevelopment.musetobeat

import androidx.compose.foundation.background
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.draganddrop.dragAndDropTarget
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draganddrop.DragAndDropEvent
import androidx.compose.ui.draganddrop.DragAndDropTarget
import androidx.compose.ui.draganddrop.awtTransferable
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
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
@OptIn(ExperimentalComposeUiApi::class)
fun App() {
    MaterialTheme {
        var fileDestination by remember { mutableStateOf<Path?>(null) }
        var serializableSongHolder by remember { mutableStateOf<SerializableSong?>(null) }
        var audioFolderFiles by remember { mutableStateOf<List<PlatformFile>>(emptyList()) }
        var documentFolderFiles by remember { mutableStateOf<List<PlatformFile>>(emptyList()) }
        var isAudioFolderSelected by remember { mutableStateOf(false) }
        var isDocumentFolderSelected by remember { mutableStateOf(false) }
        var importError by remember { mutableStateOf<String?>(null) }
        var isMuseFileDragOver by remember { mutableStateOf(false) }
        var isAudioFolderDragOver by remember { mutableStateOf(false) }
        var isDocumentFolderDragOver by remember { mutableStateOf(false) }
        var audioFolderError by remember { mutableStateOf<String?>(null) }
        var documentFolderError by remember { mutableStateOf<String?>(null) }
        var isHelpDialogVisible by remember { mutableStateOf(false) }

        var resultingBeatCoachBinary by remember { mutableStateOf<PlatformFile?>(null) }

        val importMuseFile: (Path) -> Unit = { museFilePath ->
            try {
                val parentPath = checkNotNull(museFilePath.parent) {
                    "MuseScore-Datei muss in einem Ordner liegen"
                }
                val song = MusescorePartImporter.parseMusescoreXMl(museFilePath.toString())
                val exportFolder = PlatformFile(parentPath).findChildFolder("EXPORT")
                val audioFolder = exportFolder?.findChildFolder("_Audios")
                    ?: exportFolder?.findChildFolder("_Audio")

                val newDocumentFolderFiles = exportFolder?.listFilesInFolder().orEmpty()
                val newAudioFolderFiles = audioFolder?.listFilesInFolder().orEmpty()

                fileDestination = parentPath / "${song.name}.$BEAT_COACH_ARCHIVE_FILE_EXTENSION"
                serializableSongHolder = song
                documentFolderFiles = newDocumentFolderFiles
                audioFolderFiles = newAudioFolderFiles
                isDocumentFolderSelected = exportFolder != null
                isAudioFolderSelected = audioFolder != null
                importError = null
                documentFolderError = null
                audioFolderError = null
            } catch (exception: Exception) {
                importError = "MSCZ-Datei konnte nicht geladen werden: ${exception.message ?: "Unbekannter Fehler"}"
            }
        }

        val selectAudioFolder: (PlatformFile) -> Unit = { folder ->
            try {
                val files = folder.listFilesInFolder()
                audioFolderFiles = files
                isAudioFolderSelected = true
                audioFolderError = null
            } catch (exception: Exception) {
                audioFolderError = "Audio-Ordner konnte nicht geladen werden: ${exception.message ?: "Unbekannter Fehler"}"
            }
        }
        val selectDocumentFolder: (PlatformFile) -> Unit = { folder ->
            try {
                val files = folder.listFilesInFolder()
                documentFolderFiles = files
                isDocumentFolderSelected = true
                documentFolderError = null
            } catch (exception: Exception) {
                documentFolderError = "Dokumente-Ordner konnte nicht geladen werden: ${exception.message ?: "Unbekannter Fehler"}"
            }
        }

        val currentImportMuseFile by rememberUpdatedState(importMuseFile)
        val currentSelectAudioFolder by rememberUpdatedState(selectAudioFolder)
        val currentSelectDocumentFolder by rememberUpdatedState(selectDocumentFolder)
        val dragAndDropTarget = remember {
            object : DragAndDropTarget {
                override fun onEntered(event: DragAndDropEvent) {
                    isMuseFileDragOver = true
                }

                override fun onExited(event: DragAndDropEvent) {
                    isMuseFileDragOver = false
                }

                override fun onDrop(event: DragAndDropEvent): Boolean {
                    isMuseFileDragOver = false
                    val file = msczFileFromTransferable(event.awtTransferable)
                    if (file == null) {
                        importError = "Bitte genau eine vorhandene MSCZ-Datei ablegen."
                        return false
                    }
                    currentImportMuseFile(Path(file.absolutePath))
                    return true
                }

                override fun onEnded(event: DragAndDropEvent) {
                    isMuseFileDragOver = false
                }
            }
        }
        val audioFolderDragAndDropTarget = remember {
            object : DragAndDropTarget {
                override fun onEntered(event: DragAndDropEvent) {
                    isAudioFolderDragOver = true
                }

                override fun onExited(event: DragAndDropEvent) {
                    isAudioFolderDragOver = false
                }

                override fun onDrop(event: DragAndDropEvent): Boolean {
                    isAudioFolderDragOver = false
                    val folder = directoryFromTransferable(event.awtTransferable)
                    if (folder == null) {
                        audioFolderError = "Bitte genau einen vorhandenen Audio-Ordner ablegen."
                        return false
                    }
                    currentSelectAudioFolder(PlatformFile(Path(folder.absolutePath)))
                    return true
                }

                override fun onEnded(event: DragAndDropEvent) {
                    isAudioFolderDragOver = false
                }
            }
        }
        val documentFolderDragAndDropTarget = remember {
            object : DragAndDropTarget {
                override fun onEntered(event: DragAndDropEvent) {
                    isDocumentFolderDragOver = true
                }

                override fun onExited(event: DragAndDropEvent) {
                    isDocumentFolderDragOver = false
                }

                override fun onDrop(event: DragAndDropEvent): Boolean {
                    isDocumentFolderDragOver = false
                    val folder = directoryFromTransferable(event.awtTransferable)
                    if (folder == null) {
                        documentFolderError = "Bitte genau einen vorhandenen Dokumente-Ordner ablegen."
                        return false
                    }
                    currentSelectDocumentFolder(PlatformFile(Path(folder.absolutePath)))
                    return true
                }

                override fun onEnded(event: DragAndDropEvent) {
                    isDocumentFolderDragOver = false
                }
            }
        }

        Column(
            modifier = Modifier
                .background(MaterialTheme.colorScheme.primaryContainer)
                .safeContentPadding()
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            val museFileLauncher = rememberFilePickerLauncher(
                type = FileKitType.File(listOf("mscz")),
                mode = FileKitMode.Single,
            ) { file ->
                if (file == null) return@rememberFilePickerLauncher
                importMuseFile(file.toKotlinxIoPath())
            }

            val audioFolderLauncher = rememberDirectoryPickerLauncher(
                title = "Audio Ordner auswählen",
            ) { folder ->
                if (folder == null) return@rememberDirectoryPickerLauncher
                selectAudioFolder(folder)
            }

            val documentFolderLauncher = rememberDirectoryPickerLauncher(
                title = "Dokumente Ordner auswählen",
            ) { folder ->
                if (folder == null) return@rememberDirectoryPickerLauncher
                selectDocumentFolder(folder)
            }

            Spacer(modifier = Modifier.height(16.dp))
            Box(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 48.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = "Musescore Datei zu BeatCoach Datei",
                        textAlign = TextAlign.Center,
                    )
                    Spacer(modifier = Modifier.height(16.dp))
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
                val helpIconColor = MaterialTheme.colorScheme.onSurface
                IconButton(
                    onClick = { isHelpDialogVisible = true },
                    modifier = Modifier.align(Alignment.TopEnd).semantics {
                        contentDescription = "Anleitung öffnen"
                    },
                ) {
                    Canvas(modifier = Modifier.size(24.dp)) {
                        val scale = size.width / 24f
                        val questionMark = androidx.compose.ui.graphics.Path().apply {
                            moveTo(8f * scale, 8f * scale)
                            quadraticTo(8f * scale, 5f * scale, 12f * scale, 5f * scale)
                            quadraticTo(17f * scale, 5f * scale, 17f * scale, 9f * scale)
                            quadraticTo(17f * scale, 11f * scale, 14f * scale, 13f * scale)
                            quadraticTo(12f * scale, 14f * scale, 12f * scale, 16f * scale)
                        }
                        drawPath(
                            path = questionMark,
                            color = helpIconColor,
                            style = Stroke(width = 2f * scale, cap = StrokeCap.Round),
                        )
                        drawCircle(
                            color = helpIconColor,
                            radius = 1.2f * scale,
                            center = Offset(12f * scale, 19f * scale),
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(32.dp))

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
                    SelectionDropZone(
                        isDragOver = isMuseFileDragOver,
                        target = dragAndDropTarget,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    ) {
                        OutlinedButton(
                            onClick = { museFileLauncher.launch() },
                        ) {
                            Text(text = "MSCZ Datei auswählen")
                        }
                        Text(
                            text = "oder eine .mscz-Datei hier ablegen",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        OutlinedButton(
                            onClick = {
                                fileDestination = null
                                serializableSongHolder = null
                                resultingBeatCoachBinary = null
                                importError = null
                            },
                            enabled = serializableSongHolder != null,
                        ) {
                            Text(text = "Auswahl zurücksetzen")
                        }
                    }
                    importError?.let { message ->
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = message,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodyMedium,
                        )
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
                    SelectionDropZone(
                        isDragOver = isAudioFolderDragOver,
                        target = audioFolderDragAndDropTarget,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
                    ) {
                        OutlinedButton(
                            onClick = { audioFolderLauncher.launch() },
                        ) {
                            Text(text = "Audio Ordner auswählen")
                        }
                        Text(
                            text = "oder einen Audio-Ordner hier ablegen",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        OutlinedButton(
                            onClick = {
                                audioFolderFiles = emptyList()
                                isAudioFolderSelected = false
                                audioFolderError = null
                            },
                            enabled = isAudioFolderSelected,
                        ) {
                            Text(text = "Auswahl zurücksetzen")
                        }
                    }
                    audioFolderError?.let { message ->
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = message,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodyMedium,
                        )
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
                    } else if (isAudioFolderSelected) {
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "Leerer Audio-Ordner ausgewählt",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    SelectionDropZone(
                        isDragOver = isDocumentFolderDragOver,
                        target = documentFolderDragAndDropTarget,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
                    ) {
                        OutlinedButton(
                            onClick = { documentFolderLauncher.launch() },
                        ) {
                            Text(text = "Dokumente Ordner auswählen")
                        }
                        Text(
                            text = "oder einen Dokumente-Ordner hier ablegen",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        OutlinedButton(
                            onClick = {
                                documentFolderFiles = emptyList()
                                isDocumentFolderSelected = false
                                documentFolderError = null
                            },
                            enabled = isDocumentFolderSelected,
                        ) {
                            Text(text = "Auswahl zurücksetzen")
                        }
                    }
                    documentFolderError?.let { message ->
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = message,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodyMedium,
                        )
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
                    } else if (isDocumentFolderSelected) {
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "Leerer Dokumente-Ordner ausgewählt",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
            }

        }

        if (isHelpDialogVisible) {
            AlertDialog(
                onDismissRequest = { isHelpDialogVisible = false },
                title = { Text(text = "Anleitung") },
                text = {
                    Column(
                        modifier = Modifier
                            .heightIn(max = 480.dp)
                            .verticalScroll(rememberScrollState()),
                    ) {
                        Text(
                            text = "1. MuseScore-Datei laden",
                            style = MaterialTheme.typography.titleSmall,
                        )
                        Text(
                            text = "Wähle über „MSCZ Datei auswählen“ eine .mscz-Datei aus oder ziehe sie in das entsprechende Feld. Nach dem Laden werden Titel und Stückteile angezeigt.",
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "2. Audiodateien hinzufügen (optional)",
                            style = MaterialTheme.typography.titleSmall,
                        )
                        Text(
                            text = "Wähle einen Audio-Ordner aus oder ziehe ihn in das Audio-Feld. Beim Laden der MSCZ-Datei erkennt die Anwendung EXPORT/_Audios oder EXPORT/_Audio automatisch, sofern einer dieser Ordner vorhanden ist.",
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "3. Dokumente hinzufügen (optional)",
                            style = MaterialTheme.typography.titleSmall,
                        )
                        Text(
                            text = "Wähle einen Dokumente-Ordner aus oder ziehe ihn in das Dokumente-Feld. Der Ordner EXPORT wird beim Laden der MSCZ-Datei automatisch als Dokumente-Ordner verwendet, falls vorhanden.",
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "4. Auswahl prüfen und speichern",
                            style = MaterialTheme.typography.titleSmall,
                        )
                        Text(
                            text = "Die angezeigten Audio- und Dokumentdateien lassen sich vor dem Speichern prüfen. Die jeweiligen „Auswahl zurücksetzen“-Schaltflächen setzen nur die Auswahl des zugehörigen Feldes zurück. Mit „Speichern“ wird eine .beatcoach-Datei neben der MSCZ-Datei erstellt; anschließend öffnet sich dieser Ordner.",
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Audio- und Dokumente-Ordner sind optional. Du kannst einen automatisch erkannten Ordner jederzeit manuell ersetzen.",
                        )
                    }
                },
                confirmButton = {
                    TextButton(onClick = { isHelpDialogVisible = false }) {
                        Text(text = "Schließen")
                    }
                },
            )
        }
    }
}

@Composable
@OptIn(ExperimentalComposeUiApi::class)
private fun SelectionDropZone(
    isDragOver: Boolean,
    target: DragAndDropTarget,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val dropZoneShape = RoundedCornerShape(12.dp)
    val dropZoneColor = if (isDragOver) {
        MaterialTheme.colorScheme.secondaryContainer
    } else {
        MaterialTheme.colorScheme.surface
    }
    val dropZoneBorderColor = if (isDragOver) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.outline
    }

    Column(
        modifier = modifier
            .clip(dropZoneShape)
            .background(dropZoneColor)
            .drawBehind {
                val strokeWidth = 2.dp.toPx()
                val inset = strokeWidth / 2
                drawRoundRect(
                    color = dropZoneBorderColor,
                    topLeft = Offset(inset, inset),
                    size = Size(
                        width = size.width - strokeWidth,
                        height = size.height - strokeWidth,
                    ),
                    cornerRadius = CornerRadius(12.dp.toPx()),
                    style = Stroke(
                        width = strokeWidth,
                        pathEffect = PathEffect.dashPathEffect(
                            floatArrayOf(10.dp.toPx(), 6.dp.toPx()),
                        ),
                    ),
                )
            }
            .dragAndDropTarget(
                shouldStartDragAndDrop = { true },
                target = target,
            )
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        content = content,
    )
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
