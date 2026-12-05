package de.drehtuer.nextalarm.domain

import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

// What the wake-up screen and the media notification say. The wording is specified in
// openspec/specs/wake-up-screen/spec.md and openspec/specs/notifications/spec.md.

private val GREETING_DATE = DateTimeFormatter.ofPattern("EEEE d MMMM", Locale.ENGLISH)
private const val SECONDS_PER_MINUTE = 60
private const val SECONDS_PER_HOUR = 3600

enum class PlayingKind { SPEECH, NEWS, PODCAST }

/** The "now playing" card. */
data class NowPlayingModel(
    val kind: PlayingKind,
    val kindLine: String,
    val mainLine: String,
    /** How far it has got. Empty while there is nothing to count. */
    val elapsed: String?,
    /** "18:30" or "up to 15:00". Empty if nothing is known. */
    val total: String?,
    /** Between 0 and 1. Empty if there is no telling, for which the bar just shows that something is happening. */
    val progress: Float?,
)

/** What the wake-up screen (screen 9) shows. */
data class WakeUpScreenModel(
    val greeting: String,
    val time: String,
    /** An entry is empty if the event has no title. */
    val titles: List<String?>,
    /** Empty for the moment between two steps. */
    val playing: NowPlayingModel?,
)

/** The wake-up screen's and the notification's words while the weather is got or said. */
const val WEATHER_TITLE = "The weather"

/** The wake-up screen's and the notifications' words for a feed that can't be had. */
const val NEWS_UNAVAILABLE_TITLE = "The feed isn't available"

/** The screen at [now], to the minute, like the alarm screen. */
fun wakeUpScreenModel(now: Instant, zone: ZoneId, status: WakeUpStatus): WakeUpScreenModel = WakeUpScreenModel(
    greeting = "${greeting(now, zone)} · ${now.atZone(zone).format(GREETING_DATE)}",
    time = formatTime(now.truncatedTo(ChronoUnit.MINUTES), zone),
    titles = status.titles,
    playing = status.playing?.let { nowPlaying(it, now) },
)

private fun nowPlaying(playing: WakeUpPlaying, now: Instant): NowPlayingModel = when (playing) {
    is WakeUpPlaying.Speaking -> NowPlayingModel(
        PlayingKind.SPEECH,
        if (playing.count > 1) "Speaking the titles" else "Speaking the title",
        if (playing.count > 1) "${playing.index} of ${playing.count}: ${playing.title}" else playing.title,
        formatPlayTime(Duration.between(playing.startedAt, now)),
        null,
        null,
    )
    is WakeUpPlaying.GettingNews -> NowPlayingModel(PlayingKind.NEWS, "Getting the news", playing.source, null, null, null)
    is WakeUpPlaying.NewsUnavailable ->
        NowPlayingModel(PlayingKind.NEWS, NEWS_UNAVAILABLE_TITLE, playing.source, null, null, null)
    is WakeUpPlaying.Weather -> NowPlayingModel(PlayingKind.SPEECH, WEATHER_TITLE, playing.place, null, null, null)
    is WakeUpPlaying.ReadingNews -> {
        val elapsed = Duration.between(playing.startedAt, now)
        NowPlayingModel(
            PlayingKind.NEWS,
            "Reading the news · ${playing.feedName}",
            "Headline ${playing.index} of ${playing.count}",
            formatPlayTime(elapsed),
            "up to ${formatPlayTime(playing.limit)}",
            fraction(elapsed, playing.limit),
        )
    }
    is WakeUpPlaying.PlayingPodcast -> NowPlayingModel(
        PlayingKind.PODCAST,
        "Podcast · ${playing.author ?: playing.feedName}",
        playing.episodeTitle,
        formatPlayTime(playing.position),
        playing.duration?.let(::formatPlayTime) ?: "up to ${formatPlayTime(playing.limit)}",
        if (playing.started) fraction(playing.position, playing.duration ?: playing.limit) else null,
    )
}

internal fun fraction(part: Duration, whole: Duration): Float =
    (part.toMillis().toFloat() / whole.toMillis()).coerceIn(0f, 1f)

/** "4:12", and "1:02:03" for an hour or more. */
fun formatPlayTime(time: Duration): String {
    val seconds = time.seconds.coerceAtLeast(0)
    val minutes = seconds / SECONDS_PER_MINUTE % SECONDS_PER_MINUTE
    val rest = seconds % SECONDS_PER_MINUTE
    return if (seconds >= SECONDS_PER_HOUR) {
        "%d:%02d:%02d".format(Locale.ROOT, seconds / SECONDS_PER_HOUR, minutes, rest)
    } else {
        "%d:%02d".format(Locale.ROOT, minutes, rest)
    }
}

/**
 * A greeting that fits the time of day, as an alarm can be for any hour. Between midnight and 05:00 none of the usual
 * ones fits, so it is a plain "Hello".
 */
fun greeting(now: Instant, zone: ZoneId): String = when (now.atZone(zone).hour) {
    in MORNING_FROM until AFTERNOON_FROM -> "Good morning"
    in AFTERNOON_FROM until EVENING_FROM -> "Good afternoon"
    in EVENING_FROM..LAST_HOUR -> "Good evening"
    else -> "Hello"
}

private const val MORNING_FROM = 5
private const val AFTERNOON_FROM = 12
private const val EVENING_FROM = 18
private const val LAST_HOUR = 23

/** For a notification that cannot be about anything yet, because Android demands one before there is something to show. */
fun wakeUpPlaceholderText(now: Instant, zone: ZoneId): NotificationText = NotificationText("NextAlarm", greeting(now, zone))

/** The media notification. */
fun wakeUpNotificationText(status: WakeUpStatus, zone: ZoneId, now: Instant): NotificationText {
    val stopsBy = status.newsStopsAt?.let { "stops by ${formatTime(it, zone)} at the latest" }.orEmpty()
    return when (val playing = status.playing) {
        null -> wakeUpPlaceholderText(now, zone)
        is WakeUpPlaying.Speaking -> NotificationText(
            if (playing.count > 1) "Speaking the titles" else "Speaking the title",
            playing.title,
        )
        is WakeUpPlaying.GettingNews -> NotificationText("Getting the news", "${playing.source} · $stopsBy")
        is WakeUpPlaying.NewsUnavailable -> NotificationText(NEWS_UNAVAILABLE_TITLE, playing.source)
        is WakeUpPlaying.Weather -> NotificationText(WEATHER_TITLE, playing.place)
        is WakeUpPlaying.ReadingNews -> NotificationText("Playing: ${playing.feedName}", "Reading the news · $stopsBy")
        is WakeUpPlaying.PlayingPodcast ->
            NotificationText("Playing: ${playing.feedName}", "${playing.author ?: playing.feedName} podcast · $stopsBy")
    }
}
