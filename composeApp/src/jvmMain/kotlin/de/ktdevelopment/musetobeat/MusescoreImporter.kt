package de.ktdevelopment.musetobeat

import com.fleeksoft.ksoup.Ksoup
import com.fleeksoft.ksoup.nodes.Document
import com.fleeksoft.ksoup.nodes.Element
import com.fleeksoft.ksoup.parser.Parser
import de.ktdevelopment.musetobeat.beatcoach.SerializableBPM
import de.ktdevelopment.musetobeat.beatcoach.SerializablePartV2
import de.ktdevelopment.musetobeat.beatcoach.SerializableSong
import de.ktdevelopment.musetobeat.beatcoach.SerializableTimeSignature
import okio.FileSystem
import okio.Path.Companion.toPath
import okio.buffer
import okio.openZip

object MusescorePartImporter {
    fun parseMusescoreXMl(filePath: String): SerializableSong {
        val museXMLFile = filePath.toPath().name.replace("mscz", "mscx")
        val xmlContent = filePath.readFileFromZip(museXMLFile)
        val doc: Document = Ksoup.parse(xmlContent, parser = Parser.xmlParser())

        val staff: Element? = doc.getElementsByTag("Staff")
            .find { element ->
                element
                    .attributes()
                    .any { attribute ->
                        attribute.value == "1"
                    }
            }

        val measures = staff?.getElementsByTag("Measure")?.toList()?.mapIndexed { index, measure ->
            val rehearsalMark = measure
                .getElementsByTag("RehearsalMark")
                .firstOrNull()
                ?.getElementsByTag("text")
                ?.firstOrNull()
                ?.text()
                ?.trim()
            val timeSignature = measure
                .getElementsByTag("TimeSig")
                .firstOrNull()
                ?.let { timeSig ->
                    val beatsPerBar = timeSig.getElementsByTag("sigN").firstOrNull()?.text()?.trim()?.toIntOrNull()
                    val beatUnit = timeSig.getElementsByTag("sigD").firstOrNull()?.text()?.trim()?.toIntOrNull()
                    if (beatsPerBar != null && beatUnit != null) TimeSignature(beatsPerBar, beatUnit) else null
                }
            val tempoMark = measure
                .getElementsByTag("Tempo")
                .firstOrNull()
                ?.getElementsByTag("text")
                ?.firstOrNull()
                ?.text()
                ?.extractTempoMark()
            val tempoChange = measure.extractTempoChangeOrNull()
            Measure(
                number = index + 1,
                rehearsalMark = rehearsalMark,
                timeSignature = timeSignature,
                tempoMarker = tempoMark?.toInt(),
                tempoChangeType = tempoChange
            )
        } ?: emptyList()

        val groups: List<RehearsalSection> = measures.groupMeasuresByRehearsalAndTempo()

        return groups.extractSong(museXMLFile.replace(".mscx", ""))
    }
}

private fun List<RehearsalSection>.extractSong(name: String): SerializableSong {
    var timeSignature: TimeSignature? = null
    var tempo: Int? = null

    val parts = flatMapIndexed { index, section ->
        val measures = section.tempoGroups.flatMap { it.measures }
        tempo = measures.first().tempoMarker ?: tempo

        val timeSignatureRuns = measures.groupByTimeSignature(timeSignature)
        timeSignature = timeSignatureRuns.lastOrNull()?.timeSignature ?: timeSignature

        checkNotNull(tempo)
        checkNotNull(timeSignature)

        val sectionForTempoExtraction = if (index + 1 < this.size) this[index + 1] else this[index]
        val hasMultipleTimeSignatures = timeSignatureRuns.size > 1

        timeSignatureRuns.flatMapIndexed { runIndex, run ->
            var partName = if (hasMultipleTimeSignatures) {
                "${section.rehearsalMark}${runIndex + 1}"
            } else {
                section.rehearsalMark
            }
            val tempoGroups = subgroupByTempoChange(run.measures)

            if (tempoGroups.any { it.tempoChangeType != null }) {
                tempoGroups.map { group ->
                    val measureCount = group.measures.size
                    val tempoChange = group.tempoChangeType
                    if (tempoChange != null) {
                        when (tempoChange) {
                            is TempoChangeType.Accelerando -> {
                                val part = SerializablePartV2.Accelerando(
                                    name = "$partName-Accelerando",
                                    timeSignature = run.timeSignature.withNumberOfBars(measureCount),
                                    startSerializableBpm = SerializableBPM(tempo!!),
                                    endSerializableBpm = SerializableBPM(sectionForTempoExtraction.extractTempo()),
                                )
                                tempo = sectionForTempoExtraction.extractTempo()
                                partName = "$partName-Rest"
                                part
                            }

                            is TempoChangeType.Ritardando -> {
                                val part = SerializablePartV2.Ritardando(
                                    name = "$partName-Ritardando",
                                    timeSignature = run.timeSignature.withNumberOfBars(measureCount),
                                    startSerializableBpm = SerializableBPM(tempo!!),
                                    endSerializableBpm = SerializableBPM(sectionForTempoExtraction.extractTempo()),
                                )
                                tempo = sectionForTempoExtraction.extractTempo()
                                partName = "$partName-Rest"
                                part
                            }
                        }
                    } else {
                        SerializablePartV2.Phrase(
                            name = partName,
                            timeSignature = run.timeSignature.withNumberOfBars(measureCount),
                            serializableBpm = SerializableBPM(tempo!!)
                        )
                    }
                }.combineAllWithoutTempoChange()
            } else {
                listOf<SerializablePartV2>(
                    SerializablePartV2.Phrase(
                        name = partName,
                        timeSignature = run.timeSignature.withNumberOfBars(run.measures.size),
                        serializableBpm = SerializableBPM(tempo!!)
                    )
                )
            }
        }
    }

    return SerializableSong(name = name, audioFileExtension = null, parts = parts)
}

/**
 * Splits [this] into consecutive runs of measures that share the same time signature. The time
 * signature of a measure is carried over from the previous one when the measure itself does not
 * declare a new one (MuseScore only writes a `TimeSig` element on a change). [initial] is the time
 * signature carried over from the previous section.
 */
private fun List<Measure>.groupByTimeSignature(initial: TimeSignature?): List<TimeSignatureRun> {
    val runs = mutableListOf<TimeSignatureRun>()
    var currentSignature = initial
    var runSignature: TimeSignature? = null
    var runMeasures = mutableListOf<Measure>()

    fun flushRun() {
        val signature = runSignature
        if (signature != null && runMeasures.isNotEmpty()) {
            runs.add(TimeSignatureRun(signature, runMeasures.toList()))
        }
        runMeasures = mutableListOf()
    }

    for (measure in this) {
        measure.timeSignature?.let { currentSignature = it }
        val signature = currentSignature ?: continue

        if (runSignature != null && runSignature != signature) {
            flushRun()
        }
        runSignature = signature
        runMeasures.add(measure)
    }
    flushRun()

    return runs
}

private fun TimeSignature.withNumberOfBars(numberOfBars: Int): SerializableTimeSignature =
    SerializableTimeSignature(
        beatsPerBar = beatsPerBar,
        beatUnit = beatUnit,
        numberOfBars = numberOfBars,
    )

private fun List<SerializablePartV2>.combineAllWithoutTempoChange(): List<SerializablePartV2> {
    if (isEmpty()) return this

    val result = mutableListOf<SerializablePartV2>()

    for (part in this) {
        val lastPart = result.lastOrNull()

        if (part is SerializablePartV2.Phrase && lastPart is SerializablePartV2.Phrase && part.name == lastPart.name) {
            val combinedPhrase = lastPart.copy(
                timeSignature = lastPart.timeSignature.copy(
                    numberOfBars = lastPart.timeSignature.numberOfBars + part.timeSignature.numberOfBars
                )
            )
            result[result.size - 1] = combinedPhrase
        } else {
            result.add(part)
        }
    }

    return result
}

private fun RehearsalSection.extractTempo(): Int {
    return tempoGroups.flatMap { it.measures }.firstNotNullOf { it.tempoMarker }
}

private fun String?.extractTempoMark(): String? {
    if (this == null) return null
    val regex = Regex("=\\s*(\\d+)")  // same pattern as before

    val match = regex.find(this)
    return if (match != null) {
        match.groupValues[1]
    } else {
        null
    }
}

private fun Element?.extractTempoChangeOrNull(): TempoChangeType? {
    if (this == null) return null

    val tempoChange = getElementsByTag("Spanner")
        .find { element ->
            element
                .attributes()
                .any { attribute ->
                    attribute.value == "GradualTempoChange"
                }
        }
    if (tempoChange != null) {
        val type = tempoChange.getElementsByTag("tempoChangeType").firstOrNull()?.text()
        val measures = tempoChange.getElementsByTag("measures").firstOrNull()?.text()
        if (type != null && measures != null) {
            return when (type) {
                "ritardando" -> TempoChangeType.Ritardando(measures.toInt())
                "accelerando" -> TempoChangeType.Accelerando(measures.toInt())
                else -> throw IllegalArgumentException("Invalid tempoChange type $type")
            }
        }
    }

    return null
}

private data class TimeSignature(
    val beatsPerBar: Int,
    val beatUnit: Int,
)

private data class TimeSignatureRun(
    val timeSignature: TimeSignature,
    val measures: List<Measure>,
)

private data class Measure(
    val number: Int,
    val rehearsalMark: String? = null,
    val timeSignature: TimeSignature? = null,
    val tempoMarker: Int? = null,
    val tempoChangeType: TempoChangeType? = null,
)

private sealed interface TempoChangeType {
    val numberOfCounts: Int

    data class Ritardando(override val numberOfCounts: Int) : TempoChangeType
    data class Accelerando(override val numberOfCounts: Int) : TempoChangeType
}

private fun String.readFileFromZip(fileName: String): String {
    val zipPath = toPath()

    return FileSystem.SYSTEM.openZip(zipPath).use { zipFile ->
        val files = zipFile.listRecursively("/".toPath())
        val path = files
            .first { it.name == fileName && zipFile.metadata(it).isRegularFile }
        zipFile.source(path).buffer().use { source ->
            source.readUtf8()
        }
    }
}

private data class TempoGroup(
    val tempoChangeType: TempoChangeType?,
    val measures: List<Measure>
)

private data class RehearsalSection(
    val rehearsalMark: String,
    val tempoGroups: List<TempoGroup>
)

private fun List<Measure>.groupMeasuresByRehearsalAndTempo(): List<RehearsalSection> {
    val sections = mutableListOf<RehearsalSection>()
    var currentMark: String? = null
    var currentMeasures = mutableListOf<Measure>()

    for (measure in this) {
        if (measure.rehearsalMark != null) {
            // Save previous section
            if (currentMark != null) {
                sections.add(RehearsalSection(currentMark, subgroupByTempoChange(currentMeasures)))
                currentMeasures = mutableListOf()
            }
            currentMark = measure.rehearsalMark
        }
        if (currentMark != null) {
            currentMeasures.add(measure)
        }
    }

    // Add last one
    if (currentMark != null) {
        sections.add(RehearsalSection(currentMark, subgroupByTempoChange(currentMeasures)))
    }

    return sections
}

private fun subgroupByTempoChange(measures: List<Measure>): List<TempoGroup> {
    val groups = mutableListOf<TempoGroup>()
    var i = 0

    while (i < measures.size) {
        val currentMeasure = measures[i]
        val tempoChange = currentMeasure.tempoChangeType

        if (tempoChange != null) {
            // Tempo change applies to this measure + next (numberOfCounts - 1)
            val endIndex = (i + tempoChange.numberOfCounts).coerceAtMost(measures.size)
            val subgroup = measures.subList(i, endIndex)
            groups.add(TempoGroup(tempoChange, subgroup))
            i = endIndex // move past this group
        } else {
            // Normal measure (no tempo change)
            groups.add(TempoGroup(null, listOf(currentMeasure)))
            i++
        }
    }

    return groups
}
