package de.ktdevelopment.musetobeat

import de.ktdevelopment.musetobeat.beatcoach.SerializableSong
import de.ktdevelopment.musetobeat.beatcoach.songSerializer
import io.github.vinceglb.filekit.PlatformFile
import io.github.vinceglb.filekit.sink
import io.github.vinceglb.filekit.source
import kotlinx.io.buffered
import kotlinx.io.files.Path

object BeatCoachBinaryCreator {

    fun createZip(destination: Path, song: SerializableSong, sourceAudioFile: PlatformFile? = null) {
        createBeachCoachFile(
            songJson = songSerializer.encodeToString(song),
            audioFile = sourceAudioFile,
            outputFile = PlatformFile(destination)
        )
    }

    private fun createBeachCoachFile(
        songJson: String,
        audioFile: PlatformFile?,
        outputFile: PlatformFile
    ) {
        val textBytes = songJson.encodeToByteArray()
        outputFile.sink().buffered().use { sink ->
            val lengthBuffer = ByteArray(4) { i -> (textBytes.size shr (24 - i * 8)).toByte() }
            sink.write(lengthBuffer)

            sink.write(textBytes)

            audioFile?.source()?.buffered().use { source ->
                source?.transferTo(sink)
            }
        }
    }
}
