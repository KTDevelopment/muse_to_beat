package de.ktdevelopment.musetobeat

import de.ktdevelopment.musetobeat.beatcoach.SerializableBPM
import de.ktdevelopment.musetobeat.beatcoach.SerializablePart
import de.ktdevelopment.musetobeat.beatcoach.SerializableSong
import kotlin.test.Test

private val Int.bpm: SerializableBPM
    get() = SerializableBPM(this)

class MusescorePartImporterTest {

    @Test
    fun `parse Konflikt correctly`() {
        val expected = SerializableSong(
            name = "Konflikt",
            audioFileExtension = null,
            parts = listOf(
                SerializablePart.Phrase(
                    name = "A",
                    numberOfCounts = 40,
                    serializableBpm = 180.bpm
                ),
                SerializablePart.Phrase(
                    name = "B",
                    numberOfCounts = 32,
                    serializableBpm = 180.bpm
                ),
                SerializablePart.Phrase(
                    name = "C",
                    numberOfCounts = 32,
                    serializableBpm = 180.bpm
                ),
                SerializablePart.Phrase(
                    name = "D",
                    numberOfCounts = 32,
                    serializableBpm = 180.bpm
                ),
                SerializablePart.Phrase(
                    name = "E",
                    numberOfCounts = 76,
                    serializableBpm = 180.bpm
                ),
                SerializablePart.Phrase(
                    name = "F",
                    numberOfCounts = 32,
                    serializableBpm = 180.bpm
                ),
                SerializablePart.Ritardando(
                    name = "F-Ritardando",
                    numberOfCounts = 8,
                    startSerializableBpm = 180.bpm,
                    endSerializableBpm = 164.bpm
                ),
                SerializablePart.Phrase(
                    name = "F-Rest",
                    numberOfCounts = 4,
                    serializableBpm = 164.bpm
                ),
            ),
        )

        val song = MusescorePartImporter.parseMusescoreXMl(
            "/Users/kevin/IdeaProjects/muse_to_beat/composeApp/src/jvmTest/resources/muse_inputs/Konflikt.mscz"
        )

        assert(song.name == expected.name)
        assert(song.parts.size == expected.parts.size)
        expected.parts.forEachIndexed { index, expectedPart ->
            val actualPart = song.parts[index]
            assert(actualPart == expectedPart) {
                "Part at index $index differs"
            }
        }
    }
}
