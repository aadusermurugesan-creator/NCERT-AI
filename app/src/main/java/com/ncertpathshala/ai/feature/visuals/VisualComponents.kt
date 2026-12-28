package com.ncertpathshala.ai.feature.visuals

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.ncertpathshala.ai.R
import com.ncertpathshala.ai.domain.model.Visual
import com.ncertpathshala.ai.domain.model.VisualItem
import com.ncertpathshala.ai.domain.model.VisualType
import com.ncertpathshala.ai.feature.learning.localized

/*
 * Timelines and diagrams drawn from content pack data. Everything is laid out top to
 * bottom with no fixed heights, so large fonts and long Tamil text wrap instead of
 * being cut off, and no screen needs sideways scrolling. Colours come from the theme.
 * Each entry is read by a screen reader as one item; lines and dots are decoration.
 */

@Composable
fun VisualDiagram(visual: Visual, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxWidth().testTag("visual_${visual.id}"),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            visual.title.localized(),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.semantics { heading() },
        )
        Text(
            stringResource(visual.type.labelRes),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        when (visual.type) {
            VisualType.TIMELINE -> Timeline(visual.items)
            VisualType.FLOW -> Flow(visual.items)
            VisualType.CONCEPT_MAP -> ConceptMap(visual)
            VisualType.COMPARISON -> Comparison(visual)
        }
    }
}

private val VisualType.labelRes: Int
    get() = when (this) {
        VisualType.TIMELINE -> R.string.visual_timeline
        VisualType.FLOW -> R.string.visual_flow
        VisualType.CONCEPT_MAP -> R.string.visual_concept_map
        VisualType.COMPARISON -> R.string.visual_comparison
    }

/** Dates down a vertical line. */
@Composable
private fun Timeline(items: List<VisualItem>) {
    val line = MaterialTheme.colorScheme.primary
    Column {
        items.forEach { item ->
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .drawBehind {
                        val x = 6.dp.toPx()
                        drawLine(line, Offset(x, 0f), Offset(x, size.height), 2.dp.toPx())
                    }
                    .semantics(mergeDescendants = true) {},
            ) {
                Box(Modifier.padding(top = 4.dp).size(12.dp).background(line, CircleShape))
                Column(modifier = Modifier.padding(start = 24.dp, bottom = 16.dp)) {
                    item.label?.let {
                        Text(
                            it.localized(),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    Text(item.title.localized(), style = MaterialTheme.typography.bodyLarge)
                    item.detail?.let { Text(it.localized(), style = MaterialTheme.typography.bodyMedium) }
                }
            }
        }
    }
}

/** A title and optional explanation in an outlined box. */
@Composable
private fun Node(title: String, detail: String?, modifier: Modifier = Modifier, step: String? = null) {
    OutlinedCard(modifier = modifier.fillMaxWidth().semantics(mergeDescendants = true) {}) {
        Column(modifier = Modifier.padding(12.dp)) {
            step?.let {
                Text(it, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            }
            Text(title, style = MaterialTheme.typography.titleSmall)
            detail?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
        }
    }
}

/** Numbered steps joined by arrows. */
@Composable
private fun Flow(items: List<VisualItem>) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        items.forEachIndexed { index, item ->
            if (index > 0) {
                Text(
                    "↓",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.primary,
                    // The step numbers already give the order to a screen reader.
                    modifier = Modifier.clearAndSetSemantics {},
                )
            }
            Node(
                title = item.title.localized(),
                detail = item.detail?.localized(),
                step = stringResource(R.string.visual_step, index + 1),
            )
        }
    }
}

/** The subject in the middle of a trunk, with its branches hanging from it. */
@Composable
private fun ConceptMap(visual: Visual) {
    val line = MaterialTheme.colorScheme.primary
    Column {
        Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = MaterialTheme.shapes.medium) {
            Text(
                visual.title.localized(),
                style = MaterialTheme.typography.titleSmall,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(12.dp),
            )
        }
        visual.items.forEachIndexed { index, item ->
            val last = index == visual.items.lastIndex
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .drawBehind {
                        val x = 8.dp.toPx()
                        val joint = size.height / 2
                        drawLine(line, Offset(x, 0f), Offset(x, if (last) joint else size.height), 2.dp.toPx())
                        drawLine(line, Offset(x, joint), Offset(24.dp.toPx(), joint), 2.dp.toPx())
                    },
            ) {
                Node(
                    title = item.title.localized(),
                    detail = item.detail?.localized(),
                    modifier = Modifier.padding(start = 24.dp, top = 8.dp),
                )
            }
        }
    }
}

/** One card per row with "column: value" lines, which stays readable where a table would not. */
@Composable
private fun Comparison(visual: Visual) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        visual.items.forEach { row ->
            OutlinedCard(modifier = Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(row.title.localized(), style = MaterialTheme.typography.titleSmall)
                    visual.columns.zip(row.cells).forEach { (column, cell) ->
                        Column {
                            Text(
                                column.localized(),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Text(cell.localized(), style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
        }
    }
}
