package app.otto.voice

enum class ClipSet(val folder: String) {
    Gemini("fixed_clips"),
    Sonic("fixed_clips_sonic"),
    ;

    fun path(name: String): String = "${if (name == FixedClips.LINES) Gemini.folder else folder}/$name"
}
