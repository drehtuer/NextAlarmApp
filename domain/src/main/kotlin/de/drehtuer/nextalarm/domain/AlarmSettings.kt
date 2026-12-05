package de.drehtuer.nextalarm.domain

import java.net.URI
import java.net.URISyntaxException
import kotlin.math.roundToInt

// What screen 5 says and offers. The wording is specified in openspec/specs/alarm-settings-screen/spec.md.

/** The phone's alarm stream volume, in its own steps. */
data class AlarmVolume(
    val current: Int,
    val max: Int,
)

data class BannerText(
    val title: String,
    val body: String,
)

/** Why a picked sound file was not taken. */
enum class SoundRejection { UNSUPPORTED_TYPE, UNREADABLE, NOT_PLAYABLE }

data class PickerOption<T>(
    val value: T,
    val label: String,
)

/** A setting with a fixed choice of values. [label] is the current one. */
data class ValuePicker<T>(
    val label: String,
    val options: List<PickerOption<T>>,
)

data class AlarmSettingsModel(
    /** Only when the phone's alarm volume is low. */
    val lowVolume: BannerText?,
    val soundName: String,
    /** True if a file is set, which can be given up for the phone's default. */
    val usesFile: Boolean,
    /** Why the last picked file was not taken, if it was not. */
    val soundRejection: String?,
    val volumeRamp: ValuePicker<Int>,
    val maxVolume: ValuePicker<Float?>,
    val vibrate: Boolean,
    val ringFor: ValuePicker<Int>,
    val snoozeLength: ValuePicker<Int>,
    val speakTitle: Boolean,
    val news: String,
    /** True while the sound plays on the screen, which turns its Play button into Stop. */
    val previewing: Boolean,
    /** The line below the sound's buttons: how the sound plays, or why it didn't. */
    val previewLine: String?,
    /** Only for the phone's default sound, when no copy of it could be kept for the time before the first unlock. */
    val copyNote: String? = null,
    val weather: String = weatherLabel(null),
)

const val DEFAULT_SOUND_COPY_NOTE = "NextAlarm couldn't keep a copy of this sound. Right after a restart, until the " +
    "phone is first unlocked, NextAlarm's own alarm sound may ring instead."

private const val LOW_ALARM_VOLUME_STEPS = 2
private const val PERCENT = 100
private const val SECONDS_PER_MINUTE = 60
private const val TENTHS = 10f
private const val WWW_PREFIX = "www."

private val RAMP_SECONDS = listOf(0, 15, 30, 60, 120, 300)
private val RING_MINUTES = listOf(1, 2, 3, 5, 10, 15)
private val SNOOZE_MINUTES = listOf(1, 5, 10, 15, 20, 30)

/** No option is silent: an alarm nobody can hear is worse than none. 100% sets the phone's stream to its top, "Not set" leaves it. */
private val MAX_VOLUME_TENTHS = 10 downTo 1

/** The threshold of the low-volume banner. */
fun isAlarmVolumeLow(volume: AlarmVolume): Boolean = volume.current <= LOW_ALARM_VOLUME_STEPS

/** The maximum volume sets the phone's alarm stream while an alarm rings, so it is a way out of a low volume too. */
fun lowVolumeBanner(volume: AlarmVolume): BannerText? = if (isAlarmVolumeLow(volume)) {
    BannerText(
        "Your phone's alarm volume is low (${volume.current} of ${volume.max}).",
        "Alarms may be too quiet to wake you. Turn it up in the phone's sound settings, or set a maximum volume below.",
    )
} else {
    null
}

fun soundRejectionText(reason: SoundRejection, fileName: String): String = when (reason) {
    SoundRejection.UNSUPPORTED_TYPE -> "“$fileName” isn't a sound file. Choose an MP3, WAV, OGG or M4A file."
    SoundRejection.UNREADABLE -> "“$fileName” can't be opened. It may have been moved or deleted. Choose it again."
    SoundRejection.NOT_PLAYABLE -> "“$fileName” has no sound NextAlarm can play. Choose another file."
}

/** The button of the "Alarm sound" row that opens the phone's own picker of alarm sounds. */
const val PHONE_SOUNDS_BUTTON = "Phone sounds"

/** The content descriptions of the "Alarm sound" row's button. */
const val PLAY_SOUND_DESCRIPTION = "Play the alarm sound"
const val STOP_SOUND_DESCRIPTION = "Stop the alarm sound"

/** What screen 5 says about the preview of the sound. The maximum volume is named, as it can make an alarm louder. */
fun soundPreviewLine(status: SoundPreviewStatus): String? = when (status) {
    SoundPreviewStatus.IDLE -> null
    SoundPreviewStatus.PLAYING ->
        "Playing at the phone's alarm volume, without the ramp or the maximum volume. Stops after ${SOUND_PREVIEW_LIMIT.seconds} s."
    SoundPreviewStatus.IN_CALL -> "The sound can't play during a call."
    SoundPreviewStatus.ALARM_RINGING -> "The sound can't play while an alarm rings."
}

/** Screen 5 with the preview of the sound at [status]. */
fun AlarmSettingsModel.withPreview(status: SoundPreviewStatus): AlarmSettingsModel =
    copy(previewing = status == SoundPreviewStatus.PLAYING, previewLine = soundPreviewLine(status))

/** The title of the phone's picker of alarm sounds. */
const val PHONE_SOUNDS_TITLE = "Alarm sound"

/** What the phone's own picker of alarm sounds gave back. */
sealed interface PhoneSoundPick {
    /** Closed without a choice. Nothing changes. */
    data object Cancelled : PhoneSoundPick

    /** Its "Default" entry, which is the same as "Use the phone's default sound". */
    data object PhoneDefault : PhoneSoundPick

    /** One of the phone's sounds, at [address]. It is copied like a picked file. */
    data class Sound(val address: String) : PhoneSoundPick
}

/**
 * Reads the picker's answer. [picked] is the address it gave back, or null if it was closed without a choice.
 * [defaultAddress] is the address that stands for its "Default" entry.
 */
fun phoneSoundPick(picked: String?, defaultAddress: String): PhoneSoundPick = when (picked) {
    null -> PhoneSoundPick.Cancelled
    defaultAddress -> PhoneSoundPick.PhoneDefault
    else -> PhoneSoundPick.Sound(picked)
}

/** The value of the "Alarm sound" row. [defaultName] is empty if the phone does not say what its default is called. */
fun soundName(sound: SoundRef, defaultName: String?): String = when (sound) {
    SoundRef.SystemDefault -> if (defaultName != null) "Phone default ($defaultName)" else "Phone default"
    is SoundRef.File -> sound.displayName
}

private fun rampLabel(seconds: Int): String {
    val minutes = seconds / SECONDS_PER_MINUTE
    val rest = seconds % SECONDS_PER_MINUTE
    return when {
        seconds == 0 -> "None"
        minutes == 0 -> "$rest s"
        rest == 0 -> "$minutes min"
        else -> "$minutes min $rest s"
    }
}

internal fun minutesLabel(minutes: Int) = "$minutes min"

private fun volumeLabel(volume: Float?): String =
    if (volume != null) "${(volume * PERCENT).roundToInt()}%" else "Not set"

internal fun <T> picker(current: T, values: List<T>, label: (T) -> String) =
    ValuePicker(label(current), values.map { PickerOption(it, label(it)) })

/** The value of the "News" row: the feed's title, or its host for a source stored before titles were. */
fun newsLabel(news: NewsSource?): String {
    val name = news?.title?.ifBlank { null } ?: news?.let { feedHost(it.url) }
    return when (news?.type) {
        null -> "Off"
        NewsType.RSS -> "RSS · $name"
        NewsType.PODCAST -> "Podcast · $name"
    }
}

private fun feedHost(url: String): String {
    val host = try {
        URI(url).host
    } catch (_: URISyntaxException) {
        null
    }
    return host?.removePrefix(WWW_PREFIX) ?: url
}

fun buildAlarmSettings(
    settings: Settings,
    defaultSoundName: String?,
    volume: AlarmVolume?,
    soundRejection: String?,
    preview: SoundPreviewStatus = SoundPreviewStatus.IDLE,
    /** Whether there is a copy of the phone's default sound. See [AlarmSettingsModel.copyNote]. */
    defaultCopied: Boolean = true,
): AlarmSettingsModel = AlarmSettingsModel(
    lowVolume = volume?.let(::lowVolumeBanner),
    soundName = soundName(settings.sound, defaultSoundName),
    usesFile = settings.sound is SoundRef.File,
    soundRejection = soundRejection,
    volumeRamp = picker(settings.volumeRampSeconds, RAMP_SECONDS, ::rampLabel),
    maxVolume = picker(settings.maxVolume, listOf<Float?>(null) + MAX_VOLUME_TENTHS.map { it / TENTHS }, ::volumeLabel),
    vibrate = settings.vibrate,
    ringFor = picker(settings.ringTimeoutMinutes, RING_MINUTES, ::minutesLabel),
    snoozeLength = picker(settings.snoozeMinutes, SNOOZE_MINUTES, ::minutesLabel),
    speakTitle = settings.speakReason,
    news = newsLabel(settings.news),
    previewing = preview == SoundPreviewStatus.PLAYING,
    previewLine = soundPreviewLine(preview),
    copyNote = DEFAULT_SOUND_COPY_NOTE.takeIf { settings.sound == SoundRef.SystemDefault && !defaultCopied },
    weather = weatherLabel(settings.weather),
)
