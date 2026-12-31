package com.example.data.ai

data class VideoScene(
    val sceneNumber: Int,
    val durationSeconds: Int,
    val visualDirection: String,
    val cameraMovement: String,
    val voiceoverLine: String,
    val audioCue: String
)

data class VideoProductionPlan(
    val title: String,
    val hook: String,
    val style: String,
    val aspectRatio: String,
    val totalDurationSeconds: Int,
    val musicMood: String,
    val caption: String,
    val hashtags: List<String>,
    val scenes: List<VideoScene>,
    val directorPrompt: String
) {
    fun toFormattedScript(): String = buildString {
        appendLine("TITLE: $title")
        appendLine("STYLE: $style | RATIO: $aspectRatio | DURATION: ${totalDurationSeconds}s")
        appendLine("HOOK: $hook")
        appendLine("MUSIC: $musicMood")
        appendLine()
        appendLine("STORYBOARD:")
        scenes.forEach { scene ->
            appendLine("Scene ${scene.sceneNumber} (${scene.durationSeconds}s)")
            appendLine("  Visual: ${scene.visualDirection}")
            appendLine("  Camera: ${scene.cameraMovement}")
            appendLine("  Voiceover: \"${scene.voiceoverLine}\"")
            appendLine("  Audio: ${scene.audioCue}")
            appendLine()
        }
        appendLine("DIRECTOR PROMPT:")
        appendLine(directorPrompt)
        appendLine()
        appendLine("CAPTION: $caption")
        if (hashtags.isNotEmpty()) {
            appendLine(hashtags.joinToString(" ") { if (it.startsWith("#")) it else "#$it" })
        }
    }.trim()

    fun toVoiceoverScript(): String =
        scenes.joinToString(" ") { it.voiceoverLine.trim() }.trim()
}
