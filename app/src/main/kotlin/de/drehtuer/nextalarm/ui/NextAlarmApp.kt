package de.drehtuer.nextalarm.ui

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import de.drehtuer.nextalarm.BuildConfig
import de.drehtuer.nextalarm.data.SUPPORTED_SOUND_MIME_TYPES
import de.drehtuer.nextalarm.domain.CalendarId
import de.drehtuer.nextalarm.domain.READ_CALENDARS_DESCRIPTION
import de.drehtuer.nextalarm.ui.screens.AlarmSettingsScreen
import de.drehtuer.nextalarm.ui.screens.CalendarScreen
import de.drehtuer.nextalarm.ui.screens.DiagnosticsScreen
import de.drehtuer.nextalarm.ui.screens.HomeScreen
import de.drehtuer.nextalarm.ui.screens.NewsScreen
import de.drehtuer.nextalarm.ui.screens.WeatherScreen
import de.drehtuer.nextalarm.ui.screens.OnboardingScreen
import de.drehtuer.nextalarm.ui.screens.PermissionCard
import de.drehtuer.nextalarm.ui.screens.SettingsScreen
import de.drehtuer.nextalarm.ui.screens.SettingsTargets

private const val SOURCE_CODE_URL = "https://github.com/drehtuer/NextAlarmApp"

const val VERSION_TEXT_FORMAT = "%s (build %d)"

const val LOG_MIME_TYPE = "text/plain"

enum class Route { HOME, SETTINGS, CALENDAR, ALARM_SETTINGS, NEWS, WEATHER, DIAGNOSTICS, SETUP }

/**
 * The screens and how they connect. See the navigation diagram in openspec/specs/app-navigation/spec.md.
 *
 * [diagnosticsRequests] counts the requests to open screen 7 from outside, from a notification: each new value opens it.
 */
@Composable
fun NextAlarmApp(
    state: AppState,
    resumeCount: Int,
    onToggleCalendar: (CalendarId, Boolean) -> Unit,
    onCompleteSetup: () -> Unit,
    actions: AppActions,
    diagnosticsRequests: Int = 0,
    canUseFullScreen: (Context) -> Boolean = ::canUseFullScreenIntent,
) {
    val context = LocalContext.current
    var stack by rememberSaveable { mutableStateOf(listOf(Route.HOME.name)) }
    val route = Route.valueOf(stack.last())
    val inSetup = !state.setupDone || route == Route.SETUP

    BackHandler(enabled = state.setupDone && stack.size > 1) { stack = stack.dropLast(1) }

    LaunchedEffect(diagnosticsRequests) {
        if (diagnosticsRequests > 0) stack = listOf(Route.HOME.name, Route.DIAGNOSTICS.name)
    }

    // Whichever way screens 5 and 6 are left: back, the top bar, or a notification that opens another screen.
    LaunchedEffect(route) {
        if (route != Route.NEWS) actions.closeNews()
        if (route != Route.WEATHER) actions.closeWeather()
        if (route != Route.ALARM_SETTINGS) actions.stopSoundPreview()
    }

    when {
        !state.loaded -> Surface(Modifier.fillMaxSize()) {}
        inSetup -> {
            var step by rememberSaveable { mutableIntStateOf(0) }
            OnboardingScreen(
                step = step,
                onStepChange = { step = it },
                permissions = permissionCards(resumeCount, canUseFullScreen),
                calendars = state.calendars,
                selected = state.selectedCalendars,
                onToggle = onToggleCalendar,
                onDone = {
                    onCompleteSetup()
                    step = 0
                    stack = listOf(Route.HOME.name)
                },
            )
        }
        route == Route.SETTINGS -> SettingsScreen(
            calendarSummary = state.diagnostics.calendar,
            diagnosticsSummary = state.diagnosticsSummary,
            version = VERSION_TEXT_FORMAT.format(BuildConfig.VERSION_NAME, BuildConfig.VERSION_CODE),
            targets = SettingsTargets(
                onBack = { stack = stack.dropLast(1) },
                onAlarmCalendar = { stack = stack + Route.CALENDAR.name },
                onAlarmSettings = { stack = stack + Route.ALARM_SETTINGS.name },
                onDiagnostics = { stack = stack + Route.DIAGNOSTICS.name },
                onRunSetup = { stack = stack + Route.SETUP.name },
                onSourceCode = { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(SOURCE_CODE_URL))) },
            ),
        )
        route == Route.ALARM_SETTINGS -> {
            val soundPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
                if (uri != null) actions.importSound(uri)
            }
            val phoneSoundPicker = rememberLauncherForActivityResult(PickPhoneSound(), actions::pickPhoneSound)
            StopWhenHidden(actions, AppActions::stopSoundPreview)
            AlarmSettingsScreen(
                model = state.alarmSettings,
                actions = actions,
                onBack = { stack = stack.dropLast(1) },
                onPhoneSounds = { phoneSoundPicker.launch(!state.alarmSettings.usesFile) },
                onChooseFile = { soundPicker.launch(SUPPORTED_SOUND_MIME_TYPES.toTypedArray()) },
                onNews = { stack = stack + Route.NEWS.name },
                onWeather = { stack = stack + Route.WEATHER.name },
            )
        }
        route == Route.WEATHER -> {
            LaunchedEffect(Unit) { actions.openWeather() }
            // The location is only asked for when it is wanted, and a refusal leaves the switch off.
            val locationPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
                actions.setWeatherUseCurrentLocation(granted)
            }
            WeatherScreen(
                model = state.weather,
                actions = actions,
                onBack = { stack = stack.dropLast(1) },
                onUseCurrentLocation = { use ->
                    if (use && !context.has(Manifest.permission.ACCESS_COARSE_LOCATION)) {
                        locationPermission.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                    } else {
                        actions.setWeatherUseCurrentLocation(use)
                    }
                },
            )
        }
        route == Route.NEWS -> {
            LaunchedEffect(Unit) { actions.openNews() }
            StopWhenHidden(actions, AppActions::stopNewsTest)
            NewsScreen(model = state.news, actions = actions, onBack = { stack = stack.dropLast(1) })
        }
        route == Route.DIAGNOSTICS -> {
            val logDocument = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(LOG_MIME_TYPE)) { uri ->
                if (uri != null) actions.exportLog(uri)
            }
            DiagnosticsScreen(
                model = state.diagnostics,
                testAlarmPending = state.testAlarmPending,
                logNote = state.logNote,
                onBack = { stack = stack.dropLast(1) },
                onRingTestAlarm = actions::ringTestAlarm,
                onExportLog = { logDocument.launch(state.diagnostics.logFileName) },
            )
        }
        route == Route.CALENDAR -> CalendarScreen(
            calendars = state.calendars,
            selected = state.selectedCalendars,
            onToggle = onToggleCalendar,
            onBack = { stack = stack.dropLast(1) },
        )
        else -> {
            // "Sync now" found an account it may not ask yet: Android's account chooser lets the user give access to it.
            val accountAccess = rememberLauncherForActivityResult(GrantAccountAccess(), actions::accountAccessAnswered)
            val toGrant = state.accountToGrant
            LaunchedEffect(toGrant) {
                if (toGrant != null) {
                    actions.accountAccessShown()
                    accountAccess.launch(toGrant)
                }
            }
            HomeScreen(
                state.home,
                syncPending = state.syncPending,
                onSyncNow = actions::syncNow,
                onSettings = { stack = stack + Route.SETTINGS.name },
                onDiagnostics = { stack = stack + Route.DIAGNOSTICS.name },
            )
        }
    }
}

/**
 * When the screen can no longer be seen, for instance under a ringing alarm, in another app or while it is rebuilt after
 * a rotation, what it plays must not play on: the test of the news, or the alarm sound.
 */
@Composable
private fun StopWhenHidden(actions: AppActions, onHidden: (AppActions) -> Unit) {
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(lifecycle, actions) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) onHidden(actions)
        }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }
}

private fun Context.has(permission: String) = checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED

private fun Context.appSettingsIntent() =
    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", packageName, null))

/** The cards of the permissions step. [resumeCount] re-reads them when the user comes back from the system settings. */
@Composable
private fun permissionCards(resumeCount: Int, canUseFullScreen: (Context) -> Boolean): List<PermissionCard> {
    val context = LocalContext.current
    var calendarAsked by rememberSaveable { mutableStateOf(false) }
    var notificationsAsked by rememberSaveable { mutableStateOf(false) }
    var fullScreenAsked by rememberSaveable { mutableStateOf(false) }
    var results by rememberSaveable { mutableIntStateOf(0) }

    val calendarLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        calendarAsked = true
        results++
    }
    val notificationsLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        notificationsAsked = true
        results++
    }
    // These two values are read so that the cards are rebuilt after a permission result or a return from the settings.
    remember(resumeCount, results) {}

    val openSettings = { context.startActivity(context.appSettingsIntent()) }
    return listOf(
        PermissionCard(
            title = "Read your calendars",
            description = READ_CALENDARS_DESCRIPTION,
            granted = context.has(Manifest.permission.READ_CALENDAR),
            deniedNote = if (calendarAsked) {
                "Calendar access was denied, so NextAlarm can't see any alarms and nothing will ring. Allow it in " +
                    "the app settings under Permissions."
            } else {
                null
            },
            required = true,
            onAllow = { calendarLauncher.launch(Manifest.permission.READ_CALENDAR) },
            onOpenSettings = openSettings,
        ),
        PermissionCard(
            title = "Send notifications",
            description = "To show the next alarm, and to ring when the phone is locked.",
            granted = context.has(Manifest.permission.POST_NOTIFICATIONS),
            deniedNote = if (notificationsAsked) {
                "Notifications were denied, so a ringing alarm can't show its screen or its Snooze and Dismiss " +
                    "buttons. Allow them in the app settings under Notifications."
            } else {
                null
            },
            required = true,
            onAllow = { notificationsLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
            onOpenSettings = openSettings,
        ),
        PermissionCard(
            title = "Show alarms full screen",
            description = "So a ringing alarm fills the screen, even when the phone is locked.",
            granted = canUseFullScreen(context),
            deniedNote = if (fullScreenAsked) {
                "Alarms will still ring, but only as a notification at the top of the screen. Snooze and Dismiss " +
                    "are then small buttons in that notification."
            } else {
                null
            },
            required = false,
            onAllow = {
                fullScreenAsked = true
                context.startActivity(
                    Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT, Uri.fromParts("package", context.packageName, null)),
                )
            },
            onOpenSettings = openSettings,
        ),
    )
}
