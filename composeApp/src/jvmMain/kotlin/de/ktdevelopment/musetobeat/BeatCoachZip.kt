package de.ktdevelopment.musetobeat

import de.ktdevelopment.musetobeat.beatcoach.SerializableAudioTrack
import de.ktdevelopment.musetobeat.beatcoach.SerializableDocument
import io.github.vinceglb.filekit.PlatformFile
import io.github.vinceglb.filekit.sink
import io.github.vinceglb.filekit.source
import kotlinx.io.buffered
import no.synth.kmpzip.kotlinx.ZipOutputStream
import no.synth.kmpzip.kotlinx.asSink
import no.synth.kmpzip.zip.ZipEntry


object BeatCoachZip {
    const val VERSION_1 = "1.0.0"
    const val CURRENT_VERSION = VERSION_1

    fun packBeachCoachZipFile(
        songJson: String,
        audioTracks: List<Pair<SerializableAudioTrack, PlatformFile>>,
        outputFile: PlatformFile,
        documentFiles: List<Pair<SerializableDocument, PlatformFile>> = emptyList(),
        version: String = CURRENT_VERSION,
    ) {
        outputFile.sink().buffered().use { outputSink ->
            ZipOutputStream(outputSink).use { zip ->
                zip.putNextEntry(ZipEntry("VERSION"))
                zip.write(version.encodeToByteArray())
                zip.closeEntry()

                zip.putNextEntry(ZipEntry("song.beatc"))
                zip.write(songJson.encodeToByteArray())
                zip.closeEntry()

                for ((track, file) in audioTracks) {
                    val entryName = if (track.fileNameInZip.startsWith("audio/")) {
                        track.fileNameInZip
                    } else {
                        "audio/${track.fileNameInZip}"
                    }
                    zip.putNextEntry(ZipEntry(entryName))
                    val audioSink = zip.asSink().buffered()
                    file.source().buffered().use { audioSource ->
                        audioSource.transferTo(audioSink)
                    }
                    audioSink.flush()
                    zip.closeEntry()
                }

                for ((document, file) in documentFiles) {
                    val entryName = if (document.fileNameInZip.startsWith("documents/")) {
                        document.fileNameInZip
                    } else {
                        "documents/${document.fileNameInZip}"
                    }
                    zip.putNextEntry(ZipEntry(entryName))
                    val docSink = zip.asSink().buffered()
                    file.source().buffered().use { docSource ->
                        docSource.transferTo(docSink)
                    }
                    docSink.flush()
                    zip.closeEntry()
                }
            }
        }
    }
}
