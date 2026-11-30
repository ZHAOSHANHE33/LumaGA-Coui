package com.bugenzhao.mnga.ui.screens.topicdetails

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import com.bugenzhao.mnga.ui.coui.AppBottomSheet
import com.itos.coui.segmentbutton.SegmentedControl
import com.itos.coui.slider.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.bugenzhao.mnga.util.Constants
import com.bugenzhao.mnga.util.L
import kotlin.math.roundToInt

private const val MAX_JUMP_SLIDER_STEPS = 100

/** 每个离散步都会生成并绘制刻度。长帖使用连续滑块，精确跳转仍可输入数字。 */
internal fun jumpSliderSteps(min: Int, max: Int): Int {
    val steps = max - min - 1
    return if (steps in 1..MAX_JUMP_SLIDER_STEPS) steps else 0
}

internal fun pageForFloor(floor: Int): Int = floor / Constants.postPerPage + 1

/**
 * Jump-to-floor/page selector, ported from
 * `Shared/Views/TopicJumpSelectorView.swift`. The selected floor is the only
 * source of truth; the page is derived (`floor / 20 + 1`) and setting a page
 * maps back to `(page - 1) * 20`.
 */
enum class TopicJumpSelectorMode(val label: String) {
    FLOOR("Floor"),
    PAGE("Page"),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TopicJumpSelector(
    maxFloor: Int,
    mode: TopicJumpSelectorMode,
    initialFloor: Int,
    onModeChange: (TopicJumpSelectorMode) -> Unit,
    onDismiss: () -> Unit,
    onJump: (floor: Int, page: Int) -> Unit,
) {
    val context = LocalContext.current
    val maxPage = pageForFloor(maxFloor.coerceAtLeast(0))

    // The only source of truth, clamped to the valid floor range.
    var selectedFloor by remember {
        // NGA 没有 0 楼，楼层下限是 1（1 楼即楼主）
        mutableIntStateOf(initialFloor.coerceIn(1, maxOf(maxFloor, 1)))
    }
    var floorText by remember { mutableStateOf(selectedFloor.toString()) }
    var pageText by remember { mutableStateOf(pageForFloor(selectedFloor).toString()) }

    // Keep the text fields in sync when the other control drives the change.
    LaunchedEffect(selectedFloor) {
        floorText = selectedFloor.toString()
        pageText = pageForFloor(selectedFloor).toString()
    }

    AppBottomSheet(onDismissRequest = onDismiss) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
            SegmentedControl(
                modifier = Modifier.fillMaxWidth(),
                labels = TopicJumpSelectorMode.entries.map { L.str(context, it.label) },
                selectedIndex = TopicJumpSelectorMode.entries.indexOf(mode),
                onSelected = { onModeChange(TopicJumpSelectorMode.entries[it]) },
            )

            Spacer(Modifier.height(14.dp))

when (mode) {
                TopicJumpSelectorMode.FLOOR -> {
                    JumpTargetRow(
                        value = floorText,
                        onValueChange = { text ->
                            floorText = text
                            text.toIntOrNull()?.let {
                                selectedFloor = it.coerceIn(1, maxOf(maxFloor, 1))
                            }
                        },
                        unit = "层",
                        totalLabel = "共 $maxFloor 层",
                    )
                    if (maxFloor > 1) {
                        JumpSliderRow(
                            value = selectedFloor.toFloat(),
                            valueRange = 1f..maxFloor.toFloat(),
                            steps = jumpSliderSteps(1, maxFloor),
                            onValueChange = { selectedFloor = it.roundToInt().coerceIn(1, maxFloor) },
                            startLabel = "1",
                            endLabel = maxFloor.toString(),
                        )
                    }
                }

                TopicJumpSelectorMode.PAGE -> {
                    JumpTargetRow(
                        value = pageText,
                        onValueChange = { text ->
                            pageText = text
                            text.toIntOrNull()?.let { page ->
                                val clamped = page.coerceIn(1, maxPage)
                                selectedFloor = (clamped - 1) * Constants.postPerPage
                            }
                        },
                        unit = "页",
                        totalLabel = "共 $maxPage 页",
                    )
                    if (maxPage > 1) {
                        JumpSliderRow(
                            value = pageForFloor(selectedFloor).toFloat(),
                            valueRange = 1f..maxPage.toFloat(),
                            steps = jumpSliderSteps(1, maxPage),
                            onValueChange = {
                                val page = it.roundToInt().coerceIn(1, maxPage)
                                selectedFloor = (page - 1) * Constants.postPerPage
                            },
                            startLabel = "1",
                            endLabel = maxPage.toString(),
                        )
                    }
                }
            }

            Button(
                onClick = {
                    onJump(selectedFloor, pageForFloor(selectedFloor))
                    onDismiss()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp, bottom = 24.dp),
                shape = RoundedCornerShape(24.dp),
            ) {
                Text(
                    L.str(context, "Jump"),
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}

@Composable
private fun JumpTargetRow(
    value: String,
    onValueChange: (String) -> Unit,
    unit: String,
    totalLabel: String,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            "跳转到第",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.width(8.dp))
        NumberField(value = value, onValueChange = onValueChange)
        Spacer(Modifier.width(8.dp))
        Text(
            unit,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.weight(1f))
        Text(
            totalLabel,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun JumpSliderRow(
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    steps: Int,
    onValueChange: (Float) -> Unit,
    startLabel: String,
    endLabel: String,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            startLabel,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.width(10.dp))
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            steps = steps,
            modifier = Modifier.weight(1f),
        )
        Spacer(Modifier.width(10.dp))
        Text(
            endLabel,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** Number-pad text field, trailing aligned. */
@Composable
private fun NumberField(value: String, onValueChange: (String) -> Unit) {
    Surface(
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        TextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier
                .width(60.dp)
                .heightIn(min = 44.dp),
            singleLine = true,
            textStyle = MaterialTheme.typography.bodyLarge.copy(textAlign = TextAlign.End),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        )
    }
}
