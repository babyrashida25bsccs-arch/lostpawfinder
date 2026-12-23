package com.lostpawfinder.app.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.lostpawfinder.app.ui.screens.AlertsScreen
import com.lostpawfinder.app.ui.screens.ChatScreen
import com.lostpawfinder.app.ui.screens.ConversationsScreen
import com.lostpawfinder.app.ui.screens.EditProfileScreen
import com.lostpawfinder.app.ui.screens.ExploreScreen
import com.lostpawfinder.app.ui.screens.ForgotPasswordScreen
import com.lostpawfinder.app.ui.screens.HomeScreen
import com.lostpawfinder.app.ui.screens.LoginScreen
import com.lostpawfinder.app.ui.screens.MapScreen
import com.lostpawfinder.app.ui.screens.OnboardingScreen
import com.lostpawfinder.app.ui.screens.PhotoMatchesScreen
import com.lostpawfinder.app.ui.screens.ProfileScreen
import com.lostpawfinder.app.ui.screens.RegisterScreen
import com.lostpawfinder.app.ui.screens.ReportDetailScreen
import com.lostpawfinder.app.ui.screens.ReportFormScreen
import com.lostpawfinder.app.ui.screens.ReportHubScreen
import com.lostpawfinder.app.ui.screens.ScreenTopBar
import com.lostpawfinder.app.ui.screens.SettingsScreen
import com.lostpawfinder.app.ui.screens.SightingScreen

@Composable
fun LostPawNavHost(
    navController: NavHostController,
    startDestination: String,
    modifier: Modifier = Modifier
) {
    fun goHomeClearingAuth() {
        navController.navigate(Dest.HOME) {
            popUpTo(Dest.LOGIN) { inclusive = true }
            popUpTo(Dest.ONBOARDING) { inclusive = true }
            launchSingleTop = true
        }
    }
    fun goToLoginClearingAll() {
        navController.navigate(Dest.LOGIN) {
            popUpTo(0) { inclusive = true }
            launchSingleTop = true
        }
    }

    NavHost(
        navController = navController,
        startDestination = startDestination,
        modifier = modifier
    ) {
        composable(Dest.ONBOARDING) {
            OnboardingScreen(
                onFinish = { goHomeClearingAuth() },
                onSignIn = { navController.navigate(Dest.LOGIN) }
            )
        }
        composable(Dest.LOGIN) {
            LoginScreen(
                onSuccess = { goHomeClearingAuth() },
                onGoRegister = { navController.navigate(Dest.REGISTER) },
                onGoForgot = { navController.navigate(Dest.FORGOT_PASSWORD) }
            )
        }
        composable(Dest.REGISTER) {
            RegisterScreen(
                onSuccess = { goHomeClearingAuth() },
                onGoLogin = { navController.popBackStack() }
            )
        }
        composable(Dest.FORGOT_PASSWORD) {
            ForgotPasswordScreen(onBackToLogin = { navController.popBackStack() })
        }

        composable(Dest.HOME) {
            MainScaffold(navController) { padding ->
                Box(modifier = Modifier.padding(padding)) {
                    HomeScreen(
                        onOpenReport = { navController.navigate(Dest.reportDetail(it)) },
                        onReportMissing = { navController.navigate(Dest.REPORT_MISSING) },
                        onReportFound = { navController.navigate(Dest.REPORT_FOUND) },
                        onFindMyPet = { navController.navigate(Dest.PHOTO_MATCHES) },
                        onExplore = { navController.navigate(Dest.EXPLORE) },
                        onAlerts = { navController.navigate(Dest.ALERTS) }
                    )
                }
            }
        }
        composable(Dest.EXPLORE) {
            MainScaffold(navController) { padding ->
                Box(modifier = Modifier.padding(padding)) {
                    ExploreScreen(
                        onOpenReport = { navController.navigate(Dest.reportDetail(it)) },
                        onOpenMap = { navController.navigate(Dest.MAP) }
                    )
                }
            }
        }
        composable(Dest.REPORT_HUB) {
            MainScaffold(navController) { padding ->
                Box(modifier = Modifier.padding(padding)) {
                    ReportHubScreen(
                        onReportMissing = { navController.navigate(Dest.REPORT_MISSING) },
                        onReportFound = { navController.navigate(Dest.REPORT_FOUND) },
                        onFindMyPet = { navController.navigate(Dest.PHOTO_MATCHES) }
                    )
                }
            }
        }
        composable(Dest.ALERTS) {
            MainScaffold(navController) { padding ->
                Box(modifier = Modifier.padding(padding)) {
                    AlertsScreen(
                        onOpenReport = { navController.navigate(Dest.reportDetail(it)) },
                        onOpenMatch = { navController.navigate(Dest.matchDetail(it)) },
                        onOpenChat = { navController.navigate(Dest.chat(it)) }
                    )
                }
            }
        }
        composable(Dest.PROFILE) {
            MainScaffold(navController) { padding ->
                Box(modifier = Modifier.padding(padding)) {
                    ProfileScreen(
                        onOpenReport = { navController.navigate(Dest.reportDetail(it)) },
                        onEditProfile = { navController.navigate(Dest.EDIT_PROFILE) },
                        onSettings = { navController.navigate(Dest.SETTINGS) },
                        onOpenConversations = { navController.navigate(Dest.CONVERSATIONS) },
                        onOpenMatches = { navController.navigate(Dest.PHOTO_MATCHES) },
                        onOpenAlerts = { navController.navigate(Dest.ALERTS) },
                        onSignedOut = { goToLoginClearingAll() }
                    )
                }
            }
        }

        composable(Dest.REPORT_MISSING) {
            ReportFormScreen(
                isMissing = true,
                onBack = { navController.popBackStack() },
                onOpenReport = { navController.navigate(Dest.reportDetail(it)) },
                onOpenMatches = { navController.navigate(Dest.PHOTO_MATCHES) }
            )
        }
        composable(Dest.REPORT_FOUND) {
            ReportFormScreen(
                isMissing = false,
                onBack = { navController.popBackStack() },
                onOpenReport = { navController.navigate(Dest.reportDetail(it)) },
                onOpenMatches = { navController.navigate(Dest.PHOTO_MATCHES) }
            )
        }
        composable(
            Dest.REPORT_DETAIL,
            arguments = listOf(navArgument(Dest.ARG_REPORT_ID) { type = NavType.StringType })
        ) { entry ->
            val reportId = entry.arguments?.getString(Dest.ARG_REPORT_ID) ?: ""
            ReportDetailScreen(
                reportId = reportId,
                onBack = { navController.popBackStack() },
                onOpenChat = { navController.navigate(Dest.chat(it)) },
                onOpenSighting = { navController.navigate(Dest.sighting(it)) },
                onOpenMatches = { navController.navigate(Dest.PHOTO_MATCHES) }
            )
        }
        composable(Dest.NOTIFICATION_HISTORY) {
            AlertsScreen(
                onOpenReport = { navController.navigate(Dest.reportDetail(it)) },
                onOpenMatch = { navController.navigate(Dest.matchDetail(it)) },
                onOpenChat = { navController.navigate(Dest.chat(it)) },
                standalone = true,
                onBack = { navController.popBackStack() }
            )
        }
        composable(Dest.PHOTO_MATCHES) {
            PhotoMatchesScreen(
                matchId = null,
                onBack = { navController.popBackStack() },
                onOpenReport = { navController.navigate(Dest.reportDetail(it)) },
                onOpenChat = { navController.navigate(Dest.chat(it)) },
                onExplore = { navController.navigate(Dest.EXPLORE) }
            )
        }
        composable(
            Dest.MATCH_DETAIL,
            arguments = listOf(navArgument(Dest.ARG_MATCH_ID) { type = NavType.StringType })
        ) { entry ->
            val matchId = entry.arguments?.getString(Dest.ARG_MATCH_ID) ?: ""
            PhotoMatchesScreen(
                matchId = matchId,
                onBack = { navController.popBackStack() },
                onOpenReport = { navController.navigate(Dest.reportDetail(it)) },
                onOpenChat = { navController.navigate(Dest.chat(it)) },
                onExplore = { navController.navigate(Dest.EXPLORE) }
            )
        }
        composable(Dest.CONVERSATIONS) {
            ConversationsScreen(
                onBack = { navController.popBackStack() },
                onOpenChat = { navController.navigate(Dest.chat(it)) }
            )
        }
        composable(
            Dest.CHAT,
            arguments = listOf(navArgument(Dest.ARG_CONVERSATION_ID) { type = NavType.StringType })
        ) { entry ->
            val conversationId = entry.arguments?.getString(Dest.ARG_CONVERSATION_ID) ?: ""
            ChatScreen(
                conversationId = conversationId,
                onBack = { navController.popBackStack() },
                onOpenReport = { navController.navigate(Dest.reportDetail(it)) }
            )
        }
        composable(Dest.EDIT_PROFILE) {
            EditProfileScreen(onBack = { navController.popBackStack() })
        }
        composable(Dest.SETTINGS) {
            Scaffold(topBar = {
                ScreenTopBar("Settings", onBack = { navController.popBackStack() })
            }) { padding ->
                Box(modifier = Modifier.padding(padding)) {
                    SettingsScreen(
                        onBack = { navController.popBackStack() },
                        onSignedOut = { goToLoginClearingAll() }
                    )
                }
            }
        }
        composable(Dest.MAP) {
            MapScreen(
                onBack = { navController.popBackStack() },
                onOpenReport = { navController.navigate(Dest.reportDetail(it)) }
            )
        }
        composable(
            Dest.SIGHTING,
            arguments = listOf(navArgument(Dest.ARG_REPORT_ID) { type = NavType.StringType })
        ) { entry ->
            val reportId = entry.arguments?.getString(Dest.ARG_REPORT_ID) ?: ""
            SightingScreen(
                reportId = reportId,
                onBack = { navController.popBackStack() }
            )
        }
    }
}
