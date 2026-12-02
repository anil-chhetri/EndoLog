package com.example.ui

import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Timeline
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import java.time.LocalDate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.fragment.app.FragmentActivity
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.endolog.core.domain.config.EmergencyGuidanceConfig
import com.endolog.core.domain.model.CheckIn
import com.endolog.core.domain.model.FertilityStatus
import com.endolog.core.domain.model.Profile
import com.endolog.core.domain.model.TopQuestion
import com.endolog.core.domain.state.VisibilityState
import com.example.R
import androidx.compose.runtime.remember
import com.example.navigation.CheckInCalendarRoute
import com.example.navigation.CheckInRoute
import com.example.navigation.DataBackupRoute
import com.example.navigation.DbDiagnosticsRoute
import com.example.navigation.ExportRoute
import com.example.navigation.HelpRoute
import com.example.navigation.HomeRoute
import com.example.navigation.InsightsRoute
import com.example.navigation.OnboardingRoute
import com.example.navigation.SettingsRoute
import com.example.navigation.TimelineRoute
import com.example.notifications.TrackerReminderConstants
import com.example.security.BiometricCapability
import com.example.security.BiometricLockHelper
import com.example.BuildConfig
import com.example.ui.screens.CheckInCalendarScreen
import com.example.ui.screens.CheckInScreen
import com.example.ui.screens.DataBackupScreen
import com.example.ui.screens.DbDiagnosticsScreen
import com.example.ui.screens.ExportPrepScreen
import com.example.ui.screens.HelpScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.InsightsScreen
import com.example.ui.screens.LockScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TimelineScreen
import com.example.ui.theme.EndoLogTheme

private data class TopLevelDestination(
  val route: Any,
  val labelRes: Int,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
  val testTag: String,
)

private val topLevelDestinations =
  listOf(
    TopLevelDestination(
      route = HomeRoute,
      labelRes = R.string.nav_home,
      selectedIcon = Icons.Filled.Home,
      unselectedIcon = Icons.Outlined.Home,
      testTag = "nav_home_tab",
    ),
    TopLevelDestination(
      route = CheckInRoute,
      labelRes = R.string.nav_checkin,
      selectedIcon = Icons.Filled.EditNote,
      unselectedIcon = Icons.Outlined.EditNote,
      testTag = "nav_checkin_tab",
    ),
    TopLevelDestination(
      route = TimelineRoute,
      labelRes = R.string.nav_timeline,
      selectedIcon = Icons.Filled.Timeline,
      unselectedIcon = Icons.Outlined.Timeline,
      testTag = "nav_timeline_tab",
    ),
    TopLevelDestination(
      route = InsightsRoute,
      labelRes = R.string.nav_insights,
      selectedIcon = Icons.Filled.Insights,
      unselectedIcon = Icons.Outlined.Insights,
      testTag = "nav_insights_tab",
    ),
  )

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EndoLogApp(
  widthSizeClass: WindowWidthSizeClass,
  pendingNotificationDestination: String? = null,
  onConsumeNotificationDestination: () -> Unit = {},
  viewModel: MainViewModel = hiltViewModel(),
) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val loadedState = uiState as? MainUiState.Loaded
  val isFlareMode = loadedState?.isFlareModeEnabled ?: false
  val isLocked = loadedState?.isLocked ?: false
  val hasCompletedOnboarding = loadedState?.hasCompletedOnboarding ?: false
  val emergencyConfig =
    loadedState?.emergencyGuidanceConfig ?: EmergencyGuidanceConfig.ukDefault()
  val context = LocalContext.current

  DisposableEffect(viewModel) {
    val observer =
      object : DefaultLifecycleObserver {
        override fun onStop(owner: LifecycleOwner) {
          viewModel.onAppBackgrounded()
        }

        override fun onStart(owner: LifecycleOwner) {
          viewModel.onAppForegrounded()
        }
      }
    val processLifecycle = ProcessLifecycleOwner.get().lifecycle
    processLifecycle.addObserver(observer)
    onDispose {
      processLifecycle.removeObserver(observer)
    }
  }

  EndoLogTheme(flareMode = isFlareMode) {
    if (isLocked) {
      LockScreen(
        statusMessage = loadedState.lockStatusMessage,
        onUnlockClick = {
          triggerUnlockPrompt(
            context = context,
            onSuccess = viewModel::onUnlockSucceeded,
            onFailure = viewModel::onUnlockError,
          )
        },
      )
      return@EndoLogTheme
    }

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination
    var pendingCheckInTargetDateToken by rememberSaveable { mutableStateOf<String?>(null) }

    LaunchedEffect(loadedState, hasCompletedOnboarding) {
      if (loadedState != null && !hasCompletedOnboarding &&
        currentDestination?.hasRoute<OnboardingRoute>() != true
      ) {
        navController.navigate(OnboardingRoute) {
          popUpTo(navController.graph.findStartDestination().id) {
            inclusive = true
          }
          launchSingleTop = true
        }
      }
    }

    LaunchedEffect(loadedState, hasCompletedOnboarding, isLocked, pendingNotificationDestination) {
      if (loadedState != null &&
        hasCompletedOnboarding &&
        !isLocked &&
        pendingNotificationDestination == TrackerReminderConstants.NAV_DESTINATION_CHECKIN_TODAY
      ) {
        pendingCheckInTargetDateToken = "TODAY"
        navigateToTopLevel(navController, CheckInRoute)
        onConsumeNotificationDestination()
      }
    }

    val isOnboarding = currentDestination?.hasRoute<OnboardingRoute>() == true
    val isTopLevel =
      !isOnboarding && (
        currentDestination == null ||
          currentDestination.hasRoute<HomeRoute>() ||
          currentDestination.hasRoute<CheckInRoute>() ||
          currentDestination.hasRoute<TimelineRoute>() ||
          currentDestination.hasRoute<InsightsRoute>()
      )

    val topBarTitle =
      when {
        isOnboarding -> stringResource(R.string.onboarding_screen_bar_title)
        currentDestination?.hasRoute<CheckInRoute>() == true -> stringResource(R.string.checkin_title)
        currentDestination?.hasRoute<CheckInCalendarRoute>() == true -> stringResource(R.string.checkin_calendar_title)
        currentDestination?.hasRoute<TimelineRoute>() == true -> stringResource(R.string.timeline_title)
        currentDestination?.hasRoute<InsightsRoute>() == true -> stringResource(R.string.insights_title)
        currentDestination?.hasRoute<ExportRoute>() == true -> stringResource(R.string.export_title)
        currentDestination?.hasRoute<SettingsRoute>() == true -> stringResource(R.string.settings_title)
        currentDestination?.hasRoute<HelpRoute>() == true -> stringResource(R.string.help_screen_title)
        currentDestination?.hasRoute<DataBackupRoute>() == true -> stringResource(R.string.backup_screen_title)
        currentDestination?.hasRoute<DbDiagnosticsRoute>() == true -> stringResource(R.string.db_diag_title)
        else -> stringResource(R.string.home_title)
      }

    val useNavigationRail = widthSizeClass != WindowWidthSizeClass.Compact

    Scaffold(
      modifier = Modifier.fillMaxSize(),
      containerColor = MaterialTheme.colorScheme.background,
      contentWindowInsets = WindowInsets.safeDrawing,
      topBar = {
        TopAppBar(
          title = {
            Text(
              text = topBarTitle,
              style = MaterialTheme.typography.titleLarge,
            )
          },
          navigationIcon = {
            if (!isTopLevel && (!isOnboarding || hasCompletedOnboarding)) {
              IconButton(
                onClick = { navController.popBackStack() },
                modifier =
                  Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("top_bar_back_button"),
              ) {
                Icon(
                  imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                  contentDescription = stringResource(R.string.cd_navigate_back),
                )
              }
            }
          },
          actions = {
            if (isTopLevel) {
              IconButton(
                onClick = { navController.navigate(SettingsRoute) },
                modifier =
                  Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("top_bar_settings_button"),
              ) {
                Icon(
                  imageVector = Icons.Outlined.Settings,
                  contentDescription = stringResource(R.string.cd_open_settings),
                )
              }
            }
          },
          colors =
            TopAppBarDefaults.topAppBarColors(
              containerColor = MaterialTheme.colorScheme.background,
              titleContentColor = MaterialTheme.colorScheme.onBackground,
            ),
        )
      },
      bottomBar = {
        if (!useNavigationRail && isTopLevel) {
          NavigationBar(
            containerColor = MaterialTheme.colorScheme.surface,
          ) {
            topLevelDestinations.forEach { dest ->
              val selected = currentDestination?.hasRoute(dest.route::class) == true
              val label = stringResource(dest.labelRes)
              NavigationBarItem(
                selected = selected,
                onClick = { navigateToTopLevel(navController, dest.route) },
                icon = {
                  Icon(
                    imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                    contentDescription = label,
                  )
                },
                label = { Text(text = label) },
                modifier = Modifier.minimumInteractiveComponentSize().testTag(dest.testTag),
              )
            }
          }
        }
      },
    ) { innerPadding ->
      Row(
        modifier = Modifier.fillMaxSize().padding(innerPadding),
      ) {
        if (useNavigationRail && isTopLevel) {
          NavigationRail(
            containerColor = MaterialTheme.colorScheme.surface,
          ) {
            topLevelDestinations.forEach { dest ->
              val selected = currentDestination?.hasRoute(dest.route::class) == true
              val label = stringResource(dest.labelRes)
              NavigationRailItem(
                selected = selected,
                onClick = { navigateToTopLevel(navController, dest.route) },
                icon = {
                  Icon(
                    imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                    contentDescription = label,
                  )
                },
                label = { Text(text = label) },
                modifier = Modifier.minimumInteractiveComponentSize().testTag(dest.testTag),
              )
            }
          }
        }

        Box(modifier = Modifier.weight(1f).fillMaxSize()) {
          EndoLogNavHost(
            navController = navController,
            pendingCheckInTargetDateToken = pendingCheckInTargetDateToken,
            onConsumePendingCheckInTargetDate = {
              pendingCheckInTargetDateToken = null
            },
            onRequestCheckInTargetDateToken = { token -> pendingCheckInTargetDateToken = token },
            isFlareModeEnabled = isFlareMode,
            shouldSuggestFlareMode = loadedState?.shouldSuggestFlareMode ?: false,
            isBiometricLockEnabled = loadedState?.isBiometricLockEnabled ?: false,
            showTrackerNotificationDetails =
              loadedState?.preferences?.showTrackerNotificationDetails ?: true,
            lockStatusMessage = loadedState?.lockStatusMessage,
            profile = loadedState?.profile,
            visibilityState = loadedState?.visibilityState,
            todayCheckIn = loadedState?.todayCheckIn,
            lastLoggedText = loadedState?.lastLoggedText ?: stringResource(R.string.home_last_logged_placeholder),
            activeTopQuestion = loadedState?.activeTopQuestion,
            topQuestionValidationError = loadedState?.topQuestionValidationError,
            emergencyGuidanceConfig = emergencyConfig,
            onToggleFlareMode = viewModel::onToggleFlareMode,
            onDismissFlareSuggestion = viewModel::onDismissFlareSuggestion,
            onLogBadDayFromHome = {
              viewModel.onStartFlareBadDay {
                pendingCheckInTargetDateToken = "TODAY"
                navigateToTopLevel(navController, CheckInRoute)
              }
            },
            onToggleBiometricLock = { enabled ->
              if (enabled) {
                when (BiometricLockHelper.checkCapability(context)) {
                  BiometricCapability.Available -> viewModel.onToggleBiometricLock(true)
                  BiometricCapability.NotEnrolled ->
                    viewModel.onBiometricHardwareUnavailable(
                      context.getString(R.string.biometric_not_enrolled_error),
                    )
                  BiometricCapability.NoHardware ->
                    viewModel.onBiometricHardwareUnavailable(
                      context.getString(R.string.biometric_no_hardware_error),
                    )
                  BiometricCapability.TemporarilyUnavailable ->
                    viewModel.onBiometricHardwareUnavailable(
                      context.getString(R.string.biometric_unavailable_error),
                    )
                }
              } else {
                viewModel.onToggleBiometricLock(false)
              }
            },
            onUpdateFertilityStatus = viewModel::onUpdateFertilityStatus,
            onSaveTopQuestion = viewModel::saveTopQuestion,
            onClearTopQuestion = viewModel::clearTopQuestion,
            onClearTopQuestionError = viewModel::clearTopQuestionError,
          )
        }
      }
    }
  }
}

private fun triggerUnlockPrompt(
  context: Context,
  onSuccess: () -> Unit,
  onFailure: (String) -> Unit,
) {
  val activity = context.findFragmentActivity()
  if (activity == null) {
    onFailure(context.getString(R.string.biometric_unavailable_error))
    return
  }
  when (BiometricLockHelper.checkCapability(context)) {
    BiometricCapability.Available ->
      BiometricLockHelper.authenticate(
        activity = activity,
        title = context.getString(R.string.lock_prompt_title),
        subtitle = context.getString(R.string.lock_prompt_subtitle),
        onSuccess = onSuccess,
        onFailure = onFailure,
      )
    BiometricCapability.NotEnrolled ->
      onFailure(context.getString(R.string.biometric_not_enrolled_error))
    BiometricCapability.NoHardware ->
      onFailure(context.getString(R.string.biometric_no_hardware_error))
    BiometricCapability.TemporarilyUnavailable ->
      onFailure(context.getString(R.string.biometric_unavailable_error))
  }
}

private tailrec fun Context.findFragmentActivity(): FragmentActivity? =
  when (this) {
    is FragmentActivity -> this
    is ContextWrapper -> baseContext.findFragmentActivity()
    else -> null
  }

private fun navigateToTopLevel(
  navController: NavHostController,
  route: Any,
) {
  navController.navigate(route) {
    popUpTo(navController.graph.findStartDestination().id) {
      saveState = true
    }
    launchSingleTop = true
    restoreState = true
  }
}

@Composable
private fun EndoLogNavHost(
  navController: NavHostController,
  pendingCheckInTargetDateToken: String?,
  onConsumePendingCheckInTargetDate: () -> Unit,
  onRequestCheckInTargetDateToken: (String) -> Unit,
  isFlareModeEnabled: Boolean,
  shouldSuggestFlareMode: Boolean,
  isBiometricLockEnabled: Boolean,
  showTrackerNotificationDetails: Boolean,
  lockStatusMessage: String?,
  profile: Profile?,
  visibilityState: VisibilityState?,
  todayCheckIn: CheckIn?,
  lastLoggedText: String,
  activeTopQuestion: TopQuestion?,
  topQuestionValidationError: String?,
  emergencyGuidanceConfig: EmergencyGuidanceConfig,
  onToggleFlareMode: (Boolean) -> Unit,
  onDismissFlareSuggestion: () -> Unit,
  onLogBadDayFromHome: () -> Unit,
  onToggleBiometricLock: (Boolean) -> Unit,
  onUpdateFertilityStatus: (FertilityStatus) -> Unit,
  onSaveTopQuestion: (questionText: String, onSuccess: () -> Unit) -> Unit,
  onClearTopQuestion: (onComplete: () -> Unit) -> Unit,
  onClearTopQuestionError: () -> Unit,
) {
  NavHost(
    navController = navController,
    startDestination = HomeRoute,
  ) {
    composable<OnboardingRoute> {
      val onboardingViewModel: OnboardingViewModel = hiltViewModel()
      val onboardingState by onboardingViewModel.uiState.collectAsStateWithLifecycle()
      OnboardingScreen(
        uiState = onboardingState,
        onSelectPreset = onboardingViewModel::selectPreset,
        onSelectFertilityStatus = onboardingViewModel::selectFertilityStatus,
        onSetOnHrt = onboardingViewModel::setOnHrt,
        onSetSuppressionTherapy = onboardingViewModel::setSuppressionTherapy,
        onTopGoalsChanged = onboardingViewModel::updateTopGoalsText,
        onSaveClick = {
          onboardingViewModel.saveOnboarding {
            navController.navigate(HomeRoute) {
              popUpTo(navController.graph.findStartDestination().id) {
                inclusive = true
              }
              launchSingleTop = true
            }
          }
        },
      )
    }

    composable<HomeRoute> {
      val trackerViewModel: HomeTrackerViewModel = hiltViewModel()
      val trackerState by trackerViewModel.uiState.collectAsStateWithLifecycle()
      HomeScreen(
        isFlareModeEnabled = isFlareModeEnabled,
        shouldSuggestFlareMode = shouldSuggestFlareMode,
        profile = profile,
        visibilityState = visibilityState,
        todayCheckIn = todayCheckIn,
        lastLoggedText = lastLoggedText,
        activeTopQuestion = activeTopQuestion,
        topQuestionValidationError = topQuestionValidationError,
        onToggleFlareMode = onToggleFlareMode,
        onDismissFlareSuggestion = onDismissFlareSuggestion,
        onOpenCheckIn = {
          onRequestCheckInTargetDateToken("TODAY")
          navigateToTopLevel(navController, CheckInRoute)
        },
        onLogBadDay = onLogBadDayFromHome,
        onOpenExportPrep = { navController.navigate(ExportRoute) },
        onOpenDataBackup = { navController.navigate(DataBackupRoute) },
        onSaveTopQuestion = onSaveTopQuestion,
        onClearTopQuestion = onClearTopQuestion,
        onClearTopQuestionError = onClearTopQuestionError,
        trackerState = trackerState,
        onTapMarkTrackerTaken = trackerViewModel::markTrackerTaken,
        onSetTrackerStatus = trackerViewModel::setTrackerStatus,
        onSaveTracker = trackerViewModel::saveTracker,
        onToggleTrackerActive = trackerViewModel::toggleTrackerActive,
        onDeleteTracker = trackerViewModel::deleteTracker,
        onClearTrackerValidationError = trackerViewModel::clearEditorValidationError,
        onRefreshTrackerPermissions = trackerViewModel::refreshPermissionStatusAndReschedule,
      )
    }

    composable<CheckInRoute> {
      val checkInViewModel: CheckInViewModel = hiltViewModel()
      val checkInState by checkInViewModel.uiState.collectAsStateWithLifecycle()
      LaunchedEffect(pendingCheckInTargetDateToken) {
        val token = pendingCheckInTargetDateToken ?: return@LaunchedEffect
        if (token == "TODAY") {
          checkInViewModel.selectToday()
        } else {
          runCatching { LocalDate.parse(token) }.getOrNull()?.let { targetDate ->
            checkInViewModel.selectDate(targetDate)
          }
        }
        onConsumePendingCheckInTargetDate()
      }
      CheckInScreen(
        uiState = checkInState,
        onSelectOverallPain = checkInViewModel::selectOverallPain,
        onTogglePainLocation = checkInViewModel::togglePainLocation,
        onSelectFunctionImpact = checkInViewModel::selectFunctionImpact,
        onSelectGoodDay = checkInViewModel::selectGoodDay,
        onSameAsYesterday = checkInViewModel::applySameAsYesterday,
        onLogBadDay = checkInViewModel::logBadDay,
        onToggleSection = checkInViewModel::toggleSection,
        onTogglePainQuality = checkInViewModel::togglePainQuality,
        onSelectPainPattern = checkInViewModel::selectPainPattern,
        onSelectFatigue = checkInViewModel::selectFatigue,
        onSelectBrainFog = checkInViewModel::selectBrainFog,
        onSelectBleeding = checkInViewModel::selectBleeding,
        onToggleGiSymptom = checkInViewModel::toggleGiSymptom,
        onToggleBladderSymptom = checkInViewModel::toggleBladderSymptom,
        onSelectSleepQuality = checkInViewModel::selectSleepQuality,
        onSelectMood = checkInViewModel::selectMood,
        onSelectAnxiety = checkInViewModel::selectAnxiety,
        onSelectSexualPain = checkInViewModel::selectSexualPain,
        onToggleRedFlagSymptom = checkInViewModel::toggleRedFlagSymptom,
        onEnableFlareMode = checkInViewModel::acceptFlareSuggestion,
        onDismissFlareSuggestion = checkInViewModel::dismissFlareSuggestion,
        onDismissRedFlagPrompt = checkInViewModel::dismissRedFlagPrompt,
        onStartVoiceRecording = checkInViewModel::startVoiceRecording,
        onStopAndSaveVoiceRecording = checkInViewModel::stopAndSaveVoiceRecording,
        onCancelVoiceRecording = checkInViewModel::cancelVoiceRecording,
        onMicPermissionDenied = checkInViewModel::onMicPermissionDenied,
        onUseTextInsteadOfVoice = checkInViewModel::onUseTextInsteadOfVoice,
        onPlayOrStopVoiceNote = checkInViewModel::playOrStopVoiceNote,
        onRetryVoiceTranscription = checkInViewModel::retryVoiceTranscription,
        onDeleteVoiceNote = checkInViewModel::deleteVoiceNote,
        onStopAudioPlayback = checkInViewModel::stopAudioPlayback,
        onFreeTextChanged = checkInViewModel::onFreeTextChanged,
        onFlushFreeText = checkInViewModel::flushFreeTextNote,
        onRotatePrompt = checkInViewModel::rotatePrompt,
        onConfirmSuggestedTag = checkInViewModel::confirmSuggestedTag,
        onDismissSuggestedTag = checkInViewModel::dismissSuggestedTag,
        onRemoveConfirmedTag = checkInViewModel::removeConfirmedTag,
        onPinCustomQuestion = checkInViewModel::pinCustomQuestion,
        onUnpinCustomQuestion = checkInViewModel::unpinCustomQuestion,
        onClearCustomQuestionError = checkInViewModel::clearCustomQuestionError,
        onSaveCustomAnswer = checkInViewModel::saveCustomAnswer,
        onSetTopQuestionFromPrompt = checkInViewModel::setTopQuestionFromPrompt,
        onClearTopQuestionFeedback = checkInViewModel::clearTopQuestionFeedback,
        onSaveLifeEventFromOverflow = checkInViewModel::saveLifeEventFromOverflow,
        onClearLifeEventFeedback = checkInViewModel::clearLifeEventFeedback,
        onSelectToday = checkInViewModel::selectToday,
        onOpenCalendar = { navController.navigate(CheckInCalendarRoute) },
        onSaveCheckIn = checkInViewModel::saveCheckInExplicitly,
        onTapMarkTrackerTaken = checkInViewModel::markTrackerTaken,
        onSetTrackerStatus = checkInViewModel::setTrackerStatus,
        onBackHome = { navigateToTopLevel(navController, HomeRoute) },
      )
    }

    composable<CheckInCalendarRoute> { calendarEntry ->
      val checkInBackStackEntry =
        remember(calendarEntry) {
          runCatching { navController.getBackStackEntry<CheckInRoute>() }.getOrNull()
        }
      val checkInViewModel: CheckInViewModel =
        if (checkInBackStackEntry != null) hiltViewModel(checkInBackStackEntry) else hiltViewModel()
      val checkInState by checkInViewModel.uiState.collectAsStateWithLifecycle()
      CheckInCalendarScreen(
        uiState = checkInState,
        onSelectDateAndOpenLog = { date ->
          checkInViewModel.selectDate(date)
          navController.popBackStack()
        },
        onSelectTodayAndOpenLog = {
          checkInViewModel.selectToday()
          navController.popBackStack()
        },
        onPreviousMonth = checkInViewModel::previousMonth,
        onNextMonth = checkInViewModel::nextMonth,
        onOpenSelectedDayLog = { navController.popBackStack() },
        onBackToCheckIn = { navController.popBackStack() },
      )
    }

    composable<TimelineRoute> {
      val timelineViewModel: TimelineViewModel = hiltViewModel()
      val timelineState by timelineViewModel.uiState.collectAsStateWithLifecycle()
      TimelineScreen(
        uiState = timelineState,
        onSelectSection = timelineViewModel::selectSection,
        onSelectTimelineFilter = timelineViewModel::selectTimelineFilter,
        onClearDialogError = timelineViewModel::clearDialogError,
        onOpenExportPrep = { navController.navigate(ExportRoute) },
        onEditCheckInDate = { date ->
          onRequestCheckInTargetDateToken(date.toString())
          navigateToTopLevel(navController, CheckInRoute)
        },
        onSaveTreatment = timelineViewModel::saveTreatment,
        onSetTreatmentDoseLogDate = timelineViewModel::setTreatmentDoseLogDate,
        onPreviousTreatmentDoseDate = timelineViewModel::previousTreatmentDoseDate,
        onResetTreatmentDoseDateToToday = timelineViewModel::resetTreatmentDoseDateToToday,
        onLogTreatmentDose = timelineViewModel::logTreatmentDose,
        onLogSideEffect = { id, type, sev, date, note, onSuccess ->
          timelineViewModel.logSideEffect(
            treatmentId = id,
            sideEffectType = type,
            severity = sev,
            date = date,
            note = note,
            onSuccess = onSuccess,
          )
        },
        onDeleteSideEffect = timelineViewModel::deleteSideEffect,
        onLogMedicationDose = { drug, doseText, takenDate, timing, relief, reminder, delayMins, granted, onSuccess ->
          timelineViewModel.logMedicationDoseForDate(
            drugName = drug,
            doseText = doseText,
            takenDate = takenDate,
            timing = timing,
            reliefScore = relief,
            scheduleReminder = reminder,
            reminderDelayMinutes = delayMins,
            notificationPermissionGranted = granted,
            onSuccess = onSuccess,
          )
        },
        onLogMedicationRelief = timelineViewModel::logMedicationRelief,
        onDeleteMedicationDose = timelineViewModel::deleteMedicationDose,
        onRequestBaselineSuggestion = timelineViewModel::loadPreSurgeryBaselineSuggestion,
        onSaveSurgery = timelineViewModel::saveSurgery,
        onDeleteSurgery = timelineViewModel::deleteSurgery,
        onSaveScanReview = timelineViewModel::saveScanReview,
        onDeleteScanReview = timelineViewModel::deleteScanReview,
        onSaveCareTeamMember = timelineViewModel::saveCareTeamMember,
        onDeleteCareTeamMember = timelineViewModel::deleteCareTeamMember,
        onSavePhysioLog = timelineViewModel::savePhysioLog,
        onDeletePhysioLog = timelineViewModel::deletePhysioLog,
        onToggleComorbidityFlare = { condition, flaring, date ->
          timelineViewModel.toggleComorbidityFlare(condition, flaring, date)
        },
        onSetComorbidityDate = timelineViewModel::setComorbidityDate,
        onPreviousComorbidityDate = timelineViewModel::previousComorbidityDate,
        onResetComorbidityDateToToday = timelineViewModel::resetComorbidityDateToToday,
        onUpdateFertilityStatus = timelineViewModel::updateFertilityStatus,
        onSaveLifeEvent = timelineViewModel::saveLifeEvent,
        onDeleteLifeEvent = timelineViewModel::deleteLifeEvent,
      )
    }

    composable<InsightsRoute> {
      val insightsViewModel: InsightsViewModel = hiltViewModel()
      val insightsState by insightsViewModel.uiState.collectAsStateWithLifecycle()
      InsightsScreen(uiState = insightsState)
    }

    composable<ExportRoute> {
      val exportViewModel: ExportViewModel = hiltViewModel()
      val exportState by exportViewModel.uiState.collectAsStateWithLifecycle()
      ExportPrepScreen(
        uiState = exportState,
        activeTopQuestion = activeTopQuestion,
        topQuestionValidationError = topQuestionValidationError,
        onSelectRangePreset = exportViewModel::selectRangePreset,
        onToggleSexualPain = exportViewModel::toggleSexualPain,
        onToggleFertility = exportViewModel::toggleFertility,
        onToggleMoodAndAnxiety = exportViewModel::toggleMoodAndAnxiety,
        onToggleFreeTextAndVoice = exportViewModel::toggleFreeTextAndVoice,
        onToggleLifeEvents = exportViewModel::toggleLifeEvents,
        onGenerateSummary = exportViewModel::generateOnePageSummary,
        onGenerateTimeline = exportViewModel::generateTimeline,
        onSavePdfToSaf = exportViewModel::saveGeneratedPdfToSaf,
        onShareError = exportViewModel::reportShareError,
        onSaveTopQuestion = onSaveTopQuestion,
        onClearTopQuestion = onClearTopQuestion,
        onClearTopQuestionError = onClearTopQuestionError,
        onNavigateBack = { navController.popBackStack() },
      )
    }

    composable<SettingsRoute> {
      val trackerViewModel: HomeTrackerViewModel = hiltViewModel()
      SettingsScreen(
        isFlareModeEnabled = isFlareModeEnabled,
        isBiometricLockEnabled = isBiometricLockEnabled,
        lockMessage = lockStatusMessage,
        profile = profile,
        visibilityState = visibilityState,
        emergencyGuidanceConfig = emergencyGuidanceConfig,
        onToggleFlareMode = onToggleFlareMode,
        onToggleBiometricLock = onToggleBiometricLock,
        onUpdateFertilityStatus = onUpdateFertilityStatus,
        onOpenHelp = { navController.navigate(HelpRoute) },
        onOpenOnboarding = { navController.navigate(OnboardingRoute) },
        onOpenDataBackup = { navController.navigate(DataBackupRoute) },
        onOpenDbDiagnostics = { navController.navigate(DbDiagnosticsRoute) },
        showTrackerNotificationDetails = showTrackerNotificationDetails,
        onToggleShowTrackerNotificationDetails = trackerViewModel::setShowTrackerNotificationDetails,
      )
    }

    composable<HelpRoute> {
      HelpScreen(
        onBackToSettings = { navController.popBackStack() },
      )
    }

    composable<DataBackupRoute> {
      val backupViewModel: DataAndBackupViewModel = hiltViewModel()
      val backupState by backupViewModel.uiState.collectAsStateWithLifecycle()
      DataBackupScreen(
        uiState = backupState,
        onCreateBackup = backupViewModel::createEncryptedBackup,
        onRestoreFilePicked = backupViewModel::onRestoreFileSelected,
        onConfirmRestore = backupViewModel::confirmRestoreEncryptedBackup,
        onDismissRestore = backupViewModel::dismissRestoreDialog,
        onExportGdprJson = backupViewModel::exportFullGdprJson,
        onExportGdprPdf = backupViewModel::exportFullGdprPdf,
        onOpenPermanentDelete = backupViewModel::openPermanentDeleteDialog,
        onDismissPermanentDelete = backupViewModel::dismissPermanentDeleteDialog,
        onConfirmPermanentDelete = { typed ->
          backupViewModel.confirmPermanentDelete(typed) {
            navController.navigate(OnboardingRoute) {
              popUpTo(navController.graph.findStartDestination().id) {
                inclusive = true
              }
              launchSingleTop = true
            }
          }
        },
      )
    }

    composable<DbDiagnosticsRoute> {
      if (BuildConfig.DEBUG) {
        val diagViewModel: DataAndBackupViewModel = hiltViewModel()
        val diagState by diagViewModel.uiState.collectAsStateWithLifecycle()
        DbDiagnosticsScreen(
          uiState = diagState,
          onInsertSampleFixture = diagViewModel::insertVerificationFixture,
        )
      } else {
        LaunchedEffect(Unit) {
          navController.popBackStack()
        }
      }
    }
  }
}
