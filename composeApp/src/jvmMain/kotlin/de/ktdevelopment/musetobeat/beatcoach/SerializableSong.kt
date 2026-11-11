package de.ktdevelopment.musetobeat.beatcoach

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

const val BEAT_COACH_BINARY_FILE_EXTENSION = "beatcb"
const val BEAT_COACH_ARCHIVE_FILE_EXTENSION = "beatcz"


val songSerializer = Json {
    prettyPrint = true
    ignoreUnknownKeys = true
}

@Serializable
@SerialName("BeatCoachSong")
data class SerializableSong(
    val name: String,
    val audioFileExtension: String? = null,
    val audioTracks: List<SerializableAudioTrack> = emptyList(),
    val parts: List<SerializablePartV2> = emptyList(),
    val folders: List<SerializableDocumentFolder> = emptyList(),
    val documents: List<SerializableDocument> = emptyList(),
)

@Serializable
@SerialName("BeatCoachAudioTrack")
data class SerializableAudioTrack(
    val id: String,
    val name: String,
    val audioFileExtension: String,
    val fileNameInZip: String,
)

@Serializable
@SerialName("BeatCoachDocumentFolder")
data class SerializableDocumentFolder(
    val id: String,
    val parentFolderId: String? = null,
    val name: String,
    val sortOrder: Int = 0
)

@Serializable
@SerialName("BeatCoachDocument")
data class SerializableDocument(
    val id: String,
    val parentFolderId: String? = null,
    val name: String,
    val sortOrder: Int = 0,
    val fileNameInZip: String
)

@Serializable
@SerialName("BeatCoachPartV2")
sealed class SerializablePartV2 {
    abstract val name: String
    abstract val timeSignature: SerializableTimeSignature

    @Serializable
    @SerialName("BeatCoachPhraseV2")
    data class Phrase(
        override val name: String,
        val serializableBpm: SerializableBPM,
        override val timeSignature: SerializableTimeSignature,
    ) : SerializablePartV2()

    @Serializable
    @SerialName("BeatCoachAccelerandoV2")
    data class Accelerando(
        override val name: String,
        val startSerializableBpm: SerializableBPM,
        val endSerializableBpm: SerializableBPM,
        override val timeSignature: SerializableTimeSignature,
    ) : SerializablePartV2()

    @Serializable
    @SerialName("BeatCoachRitardandoV2")
    data class Ritardando(
        override val name: String,
        val startSerializableBpm: SerializableBPM,
        val endSerializableBpm: SerializableBPM,
        override val timeSignature: SerializableTimeSignature,
    ) : SerializablePartV2()
}

@Serializable
data class SerializableTimeSignature(
    val beatsPerBar: Int,
    val beatUnit: Int = 4,
    val numberOfBars: Int,
)

@Serializable
data class SerializableBPM(
    val value: Int,
) {
    init {
        require(value <= 250) { "250 is max bpm but it is $value" }
        require(value >= 40) { "40 is min bpm but it is $value" }
    }
}
