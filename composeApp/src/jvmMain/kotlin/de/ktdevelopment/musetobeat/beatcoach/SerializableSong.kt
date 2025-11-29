@file:OptIn(ExperimentalUuidApi::class)

package de.ktdevelopment.musetobeat.beatcoach

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

@Serializable
@SerialName("BeatCoachSong")
data class SerializableSong(
    val id: Uuid,
    val name: String,
    val parts: List<SerializablePart>
)

@Serializable
@SerialName("BeatCoachPart")
sealed class SerializablePart {
    abstract val id: Uuid
    abstract val name: String
    abstract val songId: Uuid
    abstract val numberOfCounts: Int

    @Serializable
    @SerialName("BeatCoachPhraseV1")
    data class Phrase(
        override val id: Uuid = Uuid.random(),
        override val name: String,
        override val songId: Uuid,
        override val numberOfCounts: Int,
        val bpm: BPM,
    ) : SerializablePart()

    @Serializable
    @SerialName("BeatCoachAccelerandoV1")
    data class Accelerando(
        override val id: Uuid = Uuid.random(),
        override val name: String,
        override val songId: Uuid,
        override val numberOfCounts: Int,
        val startBpm: BPM,
        val endBpm: BPM,
    ) : SerializablePart()

    @Serializable
    @SerialName("BeatCoachRitardandoV1")
    data class Ritardando(
        override val id: Uuid = Uuid.random(),
        override val name: String,
        override val songId: Uuid,
        override val numberOfCounts: Int,
        val startBpm: BPM,
        val endBpm: BPM,
    ) : SerializablePart()
}

@Serializable
data class BPM(
    val value: Int,
) {
    init {
        require(value <= 250) { "250 is max bpm but it is $value" }
        require(value >= 40) { "40 is min bpm but it is $value" }
    }
}
