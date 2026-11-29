package com.example.ui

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
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.endolog.core.domain.config.EmergencyGuidanceConfig
import com.example.R
import com.example.navigation.CheckInRoute
import com.example.navigation.ExportRoute
import com.example.navigation.HomeRoute
import com.example.navigation.InsightsRoute
import com.example.navigation.SettingsRoute
import com.example.navigation.TimelineRoute
import com.example.ui.screens.CheckInPlaceholderScreen
import com.example.ui.screens.ExportPlaceholderScreen
import com.example.ui.screens.HomePlaceholderScreen
import com.example.ui.screens.InsightsPlaceholderScreen
import com.example.ui.screens.SettingsPlaceholderScreen
import com.example.ui.screens.TimelinePlaceholderScreen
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
  viewModel: MainViewModel = hiltViewModel(),
) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val isFlareMode = (uiState as? MainUiState.Loaded)?.isFlareModeEnabled ?: false
  val emergencyConfig =
    (uiState as? MainUiState.Loaded)?.emergencyGuidanceConfig
      ?: EmergencyGuidanceConfig.ukDefault()

  EndoLogTheme(flareMode = isFlareMode) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination
    val isTopLevel =
      currentDestination == null ||
        currentDestination.hasRoute<HomeRoute>() ||
        currentDestination.hasRoute<CheckInRoute>() ||
        currentDestination.hasRoute<TimelineRoute>() ||
        currentDestination.hasRoute<InsightsRoute>()

    val topBarTitle =
      when {
        currentDestination?.hasRoute<CheckInRoute>() == true -> stringResource(R.string.checkin_title)
        currentDestination?.hasRoute<TimelineRoute>() == true -> stringResource(R.string.timeline_title)
        currentDestination?.hasRoute<InsightsRoute>() == true -> stringResource(R.string.insights_title)
        currentDestination?.hasRoute<ExportRoute>() == true -> stringResource(R.string.export_title)
        currentDestination?.hasRoute<SettingsRoute>() == true -> stringResource(R.string.settings_title)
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
            if (!isTopLevel) {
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
                modifier = Modifier.testTag(dest.testTag),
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
                modifier = Modifier.testTag(dest.testTag),
              )
            }
          }
        }

        Box(modifier = Modifier.weight(1f).fillMaxSize()) {
          EndoLogNavHost(
            navController = navController,
            isFlareModeEnabled = isFlareMode,
            emergencyGuidanceConfig = emergencyConfig,
            onToggleFlareMode = viewModel::onToggleFlareMode,
          )
        }
      }
    }
  }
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
  isFlareModeEnabled: Boolean,
  emergencyGuidanceConfig: EmergencyGuidanceConfig,
  onToggleFlareMode: (Boolean) -> Unit,
) {
  NavHost(
    navController = navController,
    startDestination = HomeRoute,
  ) {
    composable<HomeRoute> {
      HomePlaceholderScreen(
        isFlareModeEnabled = isFlareModeEnabled,
        onToggleFlareMode = onToggleFlareMode,
        onOpenCheckIn = { navigateToTopLevel(navController, CheckInRoute) },
        onOpenExportPrep = { navController.navigate(ExportRoute) },
      )
    }

    composable<CheckInRoute> {
      CheckInPlaceholderScreen(
        onBackHome = { navigateToTopLevel(navController, HomeRoute) },
      )
    }

    composable<TimelineRoute> {
      TimelinePlaceholderScreen(
        onOpenExportPrep = { navController.navigate(ExportRoute) },
      )
    }

    composable<InsightsRoute> {
      InsightsPlaceholderScreen()
    }

    composable<ExportRoute> {
      ExportPlaceholderScreen(
        onNavigateBack = { navController.popBackStack() },
      )
    }

    composable<SettingsRoute> {
      SettingsPlaceholderScreen(
        isFlareModeEnabled = isFlareModeEnabled,
        emergencyGuidanceConfig = emergencyGuidanceConfig,
        onToggleFlareMode = onToggleFlareMode,
      )
    }
  }
}
