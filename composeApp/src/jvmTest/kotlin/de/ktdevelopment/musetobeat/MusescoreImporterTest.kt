package de.ktdevelopment.musetobeat

import de.ktdevelopment.musetobeat.beatcoach.SerializableBPM
import de.ktdevelopment.musetobeat.beatcoach.SerializablePartV2
import de.ktdevelopment.musetobeat.beatcoach.SerializableSong
import de.ktdevelopment.musetobeat.beatcoach.SerializableTimeSignature
import java.io.File
import kotlin.test.Test

private val Int.bpm: SerializableBPM
    get() = SerializableBPM(this)

private fun timeSignature(numberOfBars: Int): SerializableTimeSignature =
    SerializableTimeSignature(beatsPerBar = 4, beatUnit = 4, numberOfBars = numberOfBars)

private fun msczFixture(name: String): String =
    File(
        requireNotNull(MusescoreImporterTest::class.java.getResource("/muse_inputs/$name")) {
            "Missing MSCZ test resource: $name"
        }.toURI(),
    ).absolutePath

class MusescoreImporterTest {

    @Test
    fun `parse Konflikt correctly`() {
        val expected = SerializableSong(
            name = "Konflikt",
            audioFileExtension = null,
            parts = listOf(
                SerializablePartV2.Phrase(
                    name = "A",
                    timeSignature = timeSignature(10),
                    serializableBpm = 180.bpm
                ),
                SerializablePartV2.Phrase(
                    name = "B",
                    timeSignature = timeSignature(8),
                    serializableBpm = 180.bpm
                ),
                SerializablePartV2.Phrase(
                    name = "C",
                    timeSignature = timeSignature(8),
                    serializableBpm = 180.bpm
                ),
                SerializablePartV2.Phrase(
                    name = "D",
                    timeSignature = timeSignature(8),
                    serializableBpm = 180.bpm
                ),
                SerializablePartV2.Phrase(
                    name = "E",
                    timeSignature = timeSignature(19),
                    serializableBpm = 180.bpm
                ),
                SerializablePartV2.Phrase(
                    name = "F",
                    timeSignature = timeSignature(8),
                    serializableBpm = 180.bpm
                ),
                SerializablePartV2.Ritardando(
                    name = "F-Ritardando",
                    timeSignature = timeSignature(2),
                    startSerializableBpm = 180.bpm,
                    endSerializableBpm = 164.bpm
                ),
                SerializablePartV2.Phrase(
                    name = "F-Rest",
                    timeSignature = timeSignature(1),
                    serializableBpm = 164.bpm
                ),
            ),
        )

        val song = MusescorePartImporter.parseMusescoreXMl(msczFixture("Konflikt.mscz"))

        assert(song.name == expected.name)
        assert(song.parts.size == expected.parts.size)
        expected.parts.forEachIndexed { index, expectedPart ->
            val actualPart = song.parts[index]
            assert(actualPart == expectedPart) {
                "Part at index $index differs"
            }
        }
    }

    @Test
    fun `parse Entscheidung correctly`() {
        val expected = SerializableSong(
            name = "Entscheidung",
            audioFileExtension = null,
            parts = listOf(
                SerializablePartV2.Phrase(
                    name = "A",
                    timeSignature = SerializableTimeSignature(beatsPerBar = 7, beatUnit = 4, numberOfBars = 8),
                    serializableBpm = 164.bpm
                ),
                SerializablePartV2.Phrase(
                    name = "B",
                    timeSignature = SerializableTimeSignature(beatsPerBar = 7, beatUnit = 4, numberOfBars = 4),
                    serializableBpm = 164.bpm
                ),
                SerializablePartV2.Phrase(
                    name = "C",
                    timeSignature = SerializableTimeSignature(beatsPerBar = 7, beatUnit = 4, numberOfBars = 4),
                    serializableBpm = 164.bpm
                ),
                SerializablePartV2.Phrase(
                    name = "D",
                    timeSignature = SerializableTimeSignature(beatsPerBar = 7, beatUnit = 4, numberOfBars = 9),
                    serializableBpm = 164.bpm
                ),
                SerializablePartV2.Phrase(
                    name = "E",
                    timeSignature = SerializableTimeSignature(beatsPerBar = 7, beatUnit = 4, numberOfBars = 8),
                    serializableBpm = 164.bpm
                ),
                SerializablePartV2.Phrase(
                    name = "F",
                    timeSignature = SerializableTimeSignature(beatsPerBar = 7, beatUnit = 4, numberOfBars = 7),
                    serializableBpm = 164.bpm
                ),
                SerializablePartV2.Phrase(
                    name = "G",
                    timeSignature = SerializableTimeSignature(beatsPerBar = 4, beatUnit = 4, numberOfBars = 4),
                    serializableBpm = 164.bpm
                ),
                SerializablePartV2.Phrase(
                    name = "H1",
                    timeSignature = SerializableTimeSignature(beatsPerBar = 7, beatUnit = 4, numberOfBars = 12),
                    serializableBpm = 164.bpm
                ),
                SerializablePartV2.Phrase(
                    name = "H2",
                    timeSignature = SerializableTimeSignature(beatsPerBar = 4, beatUnit = 4, numberOfBars = 13),
                    serializableBpm = 164.bpm
                ),
            ),
        )

        val song = MusescorePartImporter.parseMusescoreXMl(msczFixture("Entscheidung.mscz"))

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
