@file:OptIn(ExperimentalUuidApi::class)

package de.ktdevelopment.musetobeat.beatcoach

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlin.uuid.ExperimentalUuidApi

const val BEAT_COACH_BINARY_FILE_EXTENSION = "beatcb"

val songSerializer = Json { prettyPrint = true }

@Serializable
@SerialName("BeatCoachSong")
data class SerializableSong(
    val name: String,
    val audioFileExtension: String?,
    val parts: List<SerializablePart>
)

@Serializable
@SerialName("BeatCoachPart")
sealed class SerializablePart {
    abstract val name: String
    abstract val numberOfCounts: Int

    @Serializable
    @SerialName("BeatCoachPhraseV1")
    data class Phrase(
        override val name: String,
        override val numberOfCounts: Int,
        val serializableBpm: SerializableBPM,
    ) : SerializablePart()

    @Serializable
    @SerialName("BeatCoachAccelerandoV1")
    data class Accelerando(
        override val name: String,
        override val numberOfCounts: Int,
        val startSerializableBpm: SerializableBPM,
        val endSerializableBpm: SerializableBPM,
    ) : SerializablePart()

    @Serializable
    @SerialName("BeatCoachRitardandoV1")
    data class Ritardando(
        override val name: String,
        override val numberOfCounts: Int,
        val startSerializableBpm: SerializableBPM,
        val endSerializableBpm: SerializableBPM,
    ) : SerializablePart()
}

@Serializable
data class SerializableBPM(
    val value: Int,
) {
    init {
        require(value <= 250) { "250 is max bpm but it is $value" }
        require(value >= 40) { "40 is min bpm but it is $value" }
    }
}
