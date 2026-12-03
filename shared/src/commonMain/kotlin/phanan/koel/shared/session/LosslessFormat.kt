package phanan.koel.shared.session

/** Lossless formats the server sends as they are when the device says it can play them. */
enum class LosslessFormat(val queryValue: String) {
    FLAC("flac"),
    ALAC("alac"),
    WAV("wav"),
    AIFF("aiff"),
}
