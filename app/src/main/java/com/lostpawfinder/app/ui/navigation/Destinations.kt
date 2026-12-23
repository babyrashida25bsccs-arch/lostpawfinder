package com.lostpawfinder.app.ui.navigation

object Dest {
    const val MAIN_GRAPH = "main_graph"
    const val ONBOARDING = "onboarding"
    const val LOGIN = "login"
    const val REGISTER = "register"
    const val FORGOT_PASSWORD = "forgot_password"

    const val HOME = "home"
    const val EXPLORE = "explore"
    const val REPORT_HUB = "report_hub"
    const val ALERTS = "alerts"
    const val PROFILE = "profile"

    const val REPORT_MISSING = "report_missing"
    const val REPORT_FOUND = "report_found"
    const val REPORT_DETAIL = "report_detail/{reportId}"
    fun reportDetail(reportId: String) = "report_detail/$reportId"

    const val NOTIFICATION_HISTORY = "notification_history"
    const val PHOTO_MATCHES = "photo_matches"
    const val MATCH_DETAIL = "match_detail/{matchId}"
    fun matchDetail(matchId: String) = "match_detail/$matchId"

    const val CONVERSATIONS = "conversations"
    const val CHAT = "chat/{conversationId}"
    fun chat(conversationId: String) = "chat/$conversationId"

    const val EDIT_PROFILE = "edit_profile"
    const val SETTINGS = "settings"
    const val MAP = "map"
    const val SIGHTING = "sighting/{reportId}"
    fun sighting(reportId: String) = "sighting/$reportId"

    const val ARG_REPORT_ID = "reportId"
    const val ARG_MATCH_ID = "matchId"
    const val ARG_CONVERSATION_ID = "conversationId"
}

data class BottomTab(
    val route: String,
    val label: String,
    val iconRes: Int
)
