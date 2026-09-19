package com.cydoniancitizen.mindora.app

import android.content.Intent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfo
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffold
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffoldDefaults
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteType
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.cydoniancitizen.mindora.core.reminder.ReminderNotificationPublisher
import com.cydoniancitizen.mindora.navigation.MindoraDestination
import com.cydoniancitizen.mindora.navigation.MindoraNavHost
import com.cydoniancitizen.mindora.ui.theme.MindoraTheme
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

@Composable
fun MindoraApp(
    intentFlow: StateFlow<Intent?> = MutableStateFlow(null),
) {
    MindoraTheme {
        val navController = rememberNavController()
        val navBackStackEntry by navController.currentBackStackEntryAsState()
        val currentRoute = navBackStackEntry?.destination?.route
        val showTopLevelNavigation = shouldShowBottomBar(currentRoute)

        val intent by intentFlow.collectAsStateWithLifecycle()
        LaunchedEffect(intent) {
            val currentIntent = intent ?: return@LaunchedEffect
            if (currentIntent.action == ReminderNotificationPublisher.ACTION_REMINDER_NOTIFICATION) {
                navController.navigate(MindoraDestination.PRACTICE.route) {
                    popUpTo(navController.graph.findStartDestination().id) {
                        saveState = true
                    }
                    launchSingleTop = true
                    restoreState = true
                }
            }
        }

        NavigationSuiteScaffold(
            layoutType = if (showTopLevelNavigation) {
                NavigationSuiteScaffoldDefaults.calculateFromAdaptiveInfo(
                    currentWindowAdaptiveInfo(),
                )
            } else {
                NavigationSuiteType.None
            },
            navigationSuiteItems = {
                if (showTopLevelNavigation) {
                    MindoraDestination.entries.forEach { destination ->
                        item(
                            selected = currentRoute == destination.route,
                            onClick = {
                                navController.navigate(destination.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = {
                                Icon(
                                    imageVector = destination.icon,
                                    contentDescription = null,
                                )
                            },
                            label = { Text(text = stringResource(destination.labelResId)) },
                        )
                    }
                }
            },
        ) {
            // The scaffold itself consumes the navigation insets it handles (bar bottom / rail
            // start). Content stays full-bleed edge-to-edge; each screen applies and consumes its
            // own remaining insets, so nothing is applied twice.
            Box(modifier = Modifier.fillMaxSize()) {
                MindoraNavHost(navController = navController)
            }
        }
    }
}

internal fun shouldShowBottomBar(route: String?): Boolean =
    MindoraDestination.entries.any { it.route == route }
