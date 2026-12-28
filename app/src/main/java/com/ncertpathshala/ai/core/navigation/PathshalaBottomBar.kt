package com.ncertpathshala.ai.core.navigation

import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow

/** Stateless bottom bar, so it can be tested without a navigation graph. */
@Composable
fun PathshalaBottomBar(
    selectedRoute: String?,
    onDestinationClick: (TopLevelDestination) -> Unit,
    modifier: Modifier = Modifier,
) {
    NavigationBar(modifier = modifier) {
        TopLevelDestination.entries.forEach { destination ->
            NavigationBarItem(
                selected = destination.route == selectedRoute,
                onClick = { onDestinationClick(destination) },
                // The visible label already describes the item to screen readers.
                icon = { Icon(painterResource(destination.iconRes), contentDescription = null) },
                label = {
                    // Tamil labels are long, so allow a second line instead of clipping.
                    Text(
                        text = stringResource(destination.labelRes),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                    )
                },
                modifier = Modifier.testTag("nav_${destination.route}"),
            )
        }
    }
}
