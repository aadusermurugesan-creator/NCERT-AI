package com.ncertpathshala.ai.core.navigation

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.ncertpathshala.ai.R

/** The destinations shown in the bottom navigation bar, in display order. */
enum class TopLevelDestination(
    val route: String,
    @StringRes val labelRes: Int,
    @DrawableRes val iconRes: Int,
) {
    HOME("home", R.string.nav_home, R.drawable.ic_nav_home),
    LEARN("learn", R.string.nav_learn, R.drawable.ic_nav_learn),
    LISTEN("listen", R.string.nav_listen, R.drawable.ic_nav_listen),
    PRACTICE("practice", R.string.nav_practice, R.drawable.ic_nav_practice),
    PROFILE("profile", R.string.nav_profile, R.drawable.ic_nav_profile),
}
