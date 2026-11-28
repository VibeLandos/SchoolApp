package com.arzabc.school.ui

object FeatureFlags {
    /**
     * Grades UI is hidden from navigation, lesson cards, and lesson actions,
     * while keeping GradesScreen, Room schema v4, DAO, Repository, and ViewModel intact.
     */
    const val GRADES_UI_ENABLED: Boolean = false
}
