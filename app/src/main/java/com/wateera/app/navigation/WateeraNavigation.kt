package com.wateera.app.navigation

import com.wateera.app.core.database.GlobalSearchFtsEntity

/**
 * Centralized typed navigation destinations across Wateera's 4 primary hubs and sub-tabs.
 */
enum class WateeraHubTab {
    TODAY,
    RHYTHM,
    GROWTH,
    STUDIO
}

data class WateeraRouteTarget(
    val tab: WateeraHubTab,
    val subTab: String? = null
)

object WateeraRouter {
    fun routeForSearchResult(item: GlobalSearchFtsEntity): WateeraRouteTarget = when (item.entityType) {
        "HABIT" -> WateeraRouteTarget(WateeraHubTab.RHYTHM, subTab = "habits")
        "NOTE" -> WateeraRouteTarget(WateeraHubTab.GROWTH, subTab = "notebook")
        "ROADMAP", "RESOURCE" -> WateeraRouteTarget(WateeraHubTab.GROWTH, subTab = "roadmaps")
        else -> WateeraRouteTarget(WateeraHubTab.TODAY)
    }

    fun routeForAppShortcut(shortcutAction: String?): WateeraRouteTarget? = when (shortcutAction?.trim()?.lowercase()) {
        "today" -> WateeraRouteTarget(WateeraHubTab.TODAY)
        "habits" -> WateeraRouteTarget(WateeraHubTab.RHYTHM, subTab = "habits")
        "worship", "prayer", "com.wateera.app.action_athkar" -> WateeraRouteTarget(WateeraHubTab.RHYTHM, subTab = "worship")
        "tasbeeh" -> WateeraRouteTarget(WateeraHubTab.RHYTHM, subTab = "tasbeeh")
        "pomodoro", "focus", "com.wateera.app.action_pomodoro" -> WateeraRouteTarget(WateeraHubTab.GROWTH, subTab = "pomodoro")
        "notebook", "notes", "com.wateera.app.action_new_note" -> WateeraRouteTarget(WateeraHubTab.GROWTH, subTab = "notebook")
        "roadmaps", "goals" -> WateeraRouteTarget(WateeraHubTab.GROWTH, subTab = "roadmaps")
        "studio", "settings" -> WateeraRouteTarget(WateeraHubTab.STUDIO)
        else -> null
    }
}
