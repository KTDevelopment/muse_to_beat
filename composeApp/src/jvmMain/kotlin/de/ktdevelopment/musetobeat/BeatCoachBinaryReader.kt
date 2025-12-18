package de.ktdevelopment.musetobeat

import de.ktdevelopment.musetobeat.beatcoach.SerializableSong
import de.ktdevelopment.musetobeat.beatcoach.songSerializer
import io.github.vinceglb.filekit.PlatformFile
import io.github.vinceglb.filekit.source
import kotlinx.io.buffered
import kotlinx.io.readTo

object BeatCoachBinaryReader {

    fun read(file: PlatformFile): SerializableSong {
        val serializableSong = splitBeatCoachFile(file)
        return serializableSong
    }

    private fun splitBeatCoachFile(
        beatCoachFile: PlatformFile,
    ): SerializableSong = beatCoachFile.source().buffered().use { source ->
        val lengthBuffer = ByteArray(4)
        source.readTo(lengthBuffer)
        val textLength = (lengthBuffer[0].toInt() shl 24) or
                (lengthBuffer[1].toInt() and 0xFF shl 16) or
                (lengthBuffer[2].toInt() and 0xFF shl 8) or
                (lengthBuffer[3].toInt() and 0xFF)

        val textBytes = ByteArray(textLength)
        source.readTo(textBytes)
        val serializableSong = songSerializer.decodeFromString<SerializableSong>(textBytes.decodeToString())

        if (serializableSong.audioFileExtension != null) {
            check(!source.exhausted()) {
                "quelldatei war nach extraction des songs leer obwohl eine audio extension vorhanden war"
            }
        }

        serializableSong
    }
}
