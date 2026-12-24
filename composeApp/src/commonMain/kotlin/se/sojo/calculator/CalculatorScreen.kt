package se.sojo.calculator

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs

internal sealed interface CalculatorKey {
    data class Digit(val value: Char) : CalculatorKey
    data object Decimal : CalculatorKey
    data object ToggleSign : CalculatorKey
    data class OperatorKey(val value: Operator) : CalculatorKey
    data object Equals : CalculatorKey
    data object Backspace : CalculatorKey
    data object Clear : CalculatorKey
    data class Unary(val value: UnaryOperation) : CalculatorKey
    data object Pi : CalculatorKey
    data object Random : CalculatorKey
    data class Memory(val value: MemoryKey) : CalculatorKey
}

internal enum class MemoryKey {
    CLEAR,
    RECALL,
    STORE,
    ADD,
    SUBTRACT,
}

/** Applies one calculator key action to the engine. */
internal fun CalculatorEngine.applyKey(key: CalculatorKey) {
    when (key) {
        is CalculatorKey.Digit -> inputDigit(key.value)
        CalculatorKey.Decimal -> inputDecimalSeparator()
        CalculatorKey.ToggleSign -> toggleSign()
        is CalculatorKey.OperatorKey -> setOperator(key.value)
        CalculatorKey.Equals -> equals()
        CalculatorKey.Backspace -> backspace()
        CalculatorKey.Clear -> clearEntryOrAll()
        is CalculatorKey.Unary -> applyUnary(key.value)
        CalculatorKey.Pi -> inputPi()
        CalculatorKey.Random -> inputRandom()
        is CalculatorKey.Memory -> when (key.value) {
            MemoryKey.CLEAR -> memoryClear()
            MemoryKey.RECALL -> memoryRecall()
            MemoryKey.STORE -> memoryStore()
            MemoryKey.ADD -> memoryAdd()
            MemoryKey.SUBTRACT -> memorySubtract()
        }
    }
}

/**
 * Shared calculator layout.
 *
 * Landscape uses a 50/50 row with the display on the left; portrait uses a
 * column. Every keypad click calls [onFeedback] before changing engine state.
 */
@Composable
internal fun CalculatorView(
    state: CalculatorState,
    region: RegionalSettings,
    onKey: (CalculatorKey) -> Unit,
    onOpenHistory: () -> Unit,
    onFeedback: () -> Unit,
    feedbackEnabled: Boolean,
    showFeedbackToggle: Boolean,
    onToggleFeedback: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(modifier = modifier) {
        val landscape = maxWidth > maxHeight

        if (landscape) {
            Row(Modifier.fillMaxSize()) {
                DisplayPanel(
                    state = state,
                    onOpenHistory = onOpenHistory,
                    onFeedback = onFeedback,
                    feedbackEnabled = feedbackEnabled,
                    showFeedbackToggle = showFeedbackToggle,
                    onToggleFeedback = onToggleFeedback,
                    modifier = Modifier
                        .weight(0.5f)
                        .fillMaxHeight(),
                )

                Spacer(Modifier.width(12.dp))

                Keypad(
                    decimalSeparator = region.decimalSeparator,
                    onKey = onKey,
                    spacing = 6.dp,
                    modifier = Modifier
                        .weight(0.5f)
                        .fillMaxHeight(),
                )
            }
        } else {
            Column(Modifier.fillMaxSize()) {
                DisplayPanel(
                    state = state,
                    onOpenHistory = onOpenHistory,
                    onFeedback = onFeedback,
                    feedbackEnabled = feedbackEnabled,
                    showFeedbackToggle = showFeedbackToggle,
                    onToggleFeedback = onToggleFeedback,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1.05f),
                )

                Spacer(Modifier.height(12.dp))

                Keypad(
                    decimalSeparator = region.decimalSeparator,
                    onKey = onKey,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(2.3f),
                )
            }
        }
    }
}

/**
 * Main display and gesture surface.
 *
 * A vertical swipe anywhere on the panel opens history. The top-right icon
 * toggles interaction feedback and the centre arrow remains a large, explicit
 * tap target for the same action.
 */
@Composable
private fun DisplayPanel(
    state: CalculatorState,
    onOpenHistory: () -> Unit,
    onFeedback: () -> Unit,
    feedbackEnabled: Boolean,
    showFeedbackToggle: Boolean,
    onToggleFeedback: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalCalculatorPalette.current

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(26.dp),
        color = palette.displayBackground,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                // Taps still reach the arrow and feedback toggle; only a
                // deliberate vertical drag is consumed to open history.
                .pointerInput(Unit) {
                    var dragDistance = 0f
                    detectVerticalDragGestures(
                        onDragStart = { dragDistance = 0f },
                        onVerticalDrag = { change, dragAmount ->
                            change.consume()
                            dragDistance += dragAmount
                        },
                        onDragEnd = {
                            if (abs(dragDistance) >= 40.dp.toPx()) {
                                onFeedback()
                                onOpenHistory()
                            }
                        },
                    )
                },
        ) {
            if (state.memoryActive) {
                Text(
                    text = "M",
                    color = palette.memoryContent,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(start = 18.dp, top = 12.dp),
                )
            }

            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 4.dp)
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable(
                        role = Role.Button,
                        onClickLabel = "Öppna historik",
                        onClick = {
                            onFeedback()
                            onOpenHistory()
                        },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                ChevronIcon(
                    up = false,
                    color = palette.displayContent.copy(alpha = 0.8f),
                    modifier = Modifier.size(20.dp),
                )
            }

            // Feedback preference toggle. The icon is a vibrating phone and
            // shows a slash while feedback is disabled.
            if (showFeedbackToggle) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 8.dp, end = 10.dp)
                        .size(48.dp)
                        .clip(CircleShape)
                        .semantics {
                            contentDescription = if (feedbackEnabled) {
                                "Knappfeedback på"
                            } else {
                                "Knappfeedback av"
                            }
                        }
                        .clickable(
                            role = Role.Button,
                            onClickLabel = if (feedbackEnabled) {
                                "Stäng av knappfeedback"
                            } else {
                                "Slå på knappfeedback"
                            },
                            onClick = onToggleFeedback,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    FeedbackIcon(
                        enabled = feedbackEnabled,
                        color = palette.displayContent.copy(
                            alpha = if (feedbackEnabled) 0.85f else 0.35f,
                        ),
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 20.dp, bottom = 18.dp),
                horizontalAlignment = Alignment.End,
            ) {
                if (state.expression.isNotBlank()) {
                    Text(
                        text = state.expression,
                        color = if (state.isError) {
                            palette.deleteButton
                        } else {
                            palette.expressionContent
                        },
                        autoSize = TextAutoSize.StepBased(
                            minFontSize = 14.sp,
                            maxFontSize = 20.sp,
                            stepSize = 1.sp,
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.End,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(6.dp))
                }

                Text(
                    text = state.display,
                    color = if (state.isError) palette.deleteContent else palette.displayContent,
                    autoSize = TextAutoSize.StepBased(
                        minFontSize = 12.sp,
                        maxFontSize = 64.sp,
                        stepSize = 1.sp,
                    ),
                    fontWeight = FontWeight.Normal,
                    maxLines = 1,
                    overflow = TextOverflow.Clip,
                    textAlign = TextAlign.End,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

/**
 * Five-column keypad. Rows are weighted so the scientific and memory rows stay
 * compact while the number rows remain easy to hit in portrait and landscape.
 */
@Composable
private fun Keypad(
    decimalSeparator: Char,
    onKey: (CalculatorKey) -> Unit,
    modifier: Modifier = Modifier,
    spacing: Dp = 8.dp,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(spacing),
    ) {
        KeyRow(Modifier.weight(0.8f)) {
            Key("MC", KeyStyle.Memory, { onKey(CalculatorKey.Memory(MemoryKey.CLEAR)) })
            Key("MR", KeyStyle.Memory, { onKey(CalculatorKey.Memory(MemoryKey.RECALL)) })
            Key("MS", KeyStyle.Memory, { onKey(CalculatorKey.Memory(MemoryKey.STORE)) })
            Key("M+", KeyStyle.Memory, { onKey(CalculatorKey.Memory(MemoryKey.ADD)) })
            Key("M−", KeyStyle.Memory, { onKey(CalculatorKey.Memory(MemoryKey.SUBTRACT)) })
        }

        KeyRow(Modifier.weight(0.8f)) {
            Key("^", KeyStyle.Function, { onKey(CalculatorKey.OperatorKey(Operator.POWER)) })
            Key("x³", KeyStyle.Function, { onKey(CalculatorKey.Unary(UnaryOperation.CUBE)) })
            Key("³√", KeyStyle.Function, { onKey(CalculatorKey.Unary(UnaryOperation.CUBE_ROOT)) })
            Key("π", KeyStyle.Function, { onKey(CalculatorKey.Pi) })
            Key("rnd", KeyStyle.Function, { onKey(CalculatorKey.Random) })
        }

        KeyRow(Modifier.weight(0.8f)) {
            Key("1/x", KeyStyle.Function, { onKey(CalculatorKey.Unary(UnaryOperation.RECIPROCAL)) })
            Key("x²", KeyStyle.Function, { onKey(CalculatorKey.Unary(UnaryOperation.SQUARE)) })
            Key("√", KeyStyle.Function, { onKey(CalculatorKey.Unary(UnaryOperation.SQUARE_ROOT)) })
            Key("mod", KeyStyle.Function, { onKey(CalculatorKey.OperatorKey(Operator.MOD)) })
            Key("%", KeyStyle.Function, { onKey(CalculatorKey.Unary(UnaryOperation.PERCENT)) })
        }

        KeyRow(Modifier.weight(1f)) {
            DigitKey('7', onKey)
            DigitKey('8', onKey)
            DigitKey('9', onKey)
            Key("DEL", KeyStyle.Delete, { onKey(CalculatorKey.Backspace) })
            Key("CE/C", KeyStyle.Clear, { onKey(CalculatorKey.Clear) })
        }

        KeyRow(Modifier.weight(1f)) {
            DigitKey('4', onKey)
            DigitKey('5', onKey)
            DigitKey('6', onKey)
            Key(Operator.MULTIPLY.symbol, KeyStyle.Operator, {
                onKey(CalculatorKey.OperatorKey(Operator.MULTIPLY))
            })
            Key(Operator.DIVIDE.symbol, KeyStyle.Operator, {
                onKey(CalculatorKey.OperatorKey(Operator.DIVIDE))
            })
        }

        KeyRow(Modifier.weight(1f)) {
            DigitKey('1', onKey)
            DigitKey('2', onKey)
            DigitKey('3', onKey)
            Key(Operator.ADD.symbol, KeyStyle.Operator, {
                onKey(CalculatorKey.OperatorKey(Operator.ADD))
            })
            Key(Operator.SUBTRACT.symbol, KeyStyle.Operator, {
                onKey(CalculatorKey.OperatorKey(Operator.SUBTRACT))
            })
        }

        KeyRow(Modifier.weight(1f)) {
            DigitKey('0', onKey)
            Key(decimalSeparator.toString(), KeyStyle.Number, { onKey(CalculatorKey.Decimal) })
            Key("+/−", KeyStyle.Number, { onKey(CalculatorKey.ToggleSign) })
            Key(
                label = "=",
                style = KeyStyle.Equals,
                onClick = { onKey(CalculatorKey.Equals) },
                weight = 2f,
            )
        }
    }
}

@Composable
private fun RowScope.DigitKey(
    digit: Char,
    onKey: (CalculatorKey) -> Unit,
) {
    Key(digit.toString(), KeyStyle.Number, { onKey(CalculatorKey.Digit(digit)) })
}

@Composable
private fun ColumnScope.KeyRow(
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        content = content,
    )
}

@Composable
private fun RowScope.Key(
    label: String,
    style: KeyStyle,
    onClick: () -> Unit,
    weight: Float = 1f,
) {
    val palette = LocalCalculatorPalette.current
    val container = when (style) {
        KeyStyle.Memory -> palette.memoryButton
        KeyStyle.Function -> palette.functionButton
        KeyStyle.Number -> palette.numberButton
        KeyStyle.Operator -> palette.operatorButton
        KeyStyle.Delete -> palette.deleteButton
        KeyStyle.Clear -> palette.clearButton
        KeyStyle.Equals -> palette.equalsButton
    }
    val content = when (style) {
        KeyStyle.Memory -> palette.memoryButtonContent
        KeyStyle.Function -> palette.functionContent
        KeyStyle.Number -> palette.numberContent
        KeyStyle.Operator -> palette.operatorContent
        KeyStyle.Delete -> palette.deleteContent
        KeyStyle.Clear -> palette.clearContent
        KeyStyle.Equals -> palette.equalsContent
    }
    val fontSize = when (style) {
        KeyStyle.Memory -> 17.sp
        KeyStyle.Function -> 17.sp
        KeyStyle.Number -> 24.sp
        KeyStyle.Operator -> 25.sp
        KeyStyle.Delete -> 17.sp
        KeyStyle.Clear -> 17.sp
        KeyStyle.Equals -> 30.sp
    }

    Box(
        modifier = Modifier
            .weight(weight)
            .fillMaxHeight()
            .clip(RoundedCornerShape(12.dp))
            .background(container)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = content,
            fontSize = fontSize,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            softWrap = false,
        )
    }
}

private enum class KeyStyle {
    Memory,
    Function,
    Number,
    Operator,
    Delete,
    Clear,
    Equals,
}

/**
 * History screen. The header is swipeable so the list below can keep its
 * normal vertical scrolling behaviour. Selecting a row is handled by the
 * clickable content column; the trash button remains an independent action.
 */
@Composable
internal fun HistoryView(
    state: CalculatorState,
    selectedIndex: Int,
    onBack: () -> Unit,
    onClear: () -> Unit,
    onDelete: (Long) -> Unit,
    onSelect: (HistoryEntry) -> Unit,
    onFeedback: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalCalculatorPalette.current
    val listState = rememberLazyListState()
    LaunchedEffect(selectedIndex, state.history.size) {
        if (selectedIndex in state.history.indices) {
            listState.animateScrollToItem(selectedIndex)
        }
    }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(26.dp),
        color = palette.displayBackground,
    ) {
        Column(Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    // Only the header is gesture-enabled, not the scrolling list.
                    .pointerInput(Unit) {
                        var dragDistance = 0f
                        detectVerticalDragGestures(
                            onDragStart = { dragDistance = 0f },
                            onVerticalDrag = { change, dragAmount ->
                                change.consume()
                                dragDistance += dragAmount
                            },
                            onDragEnd = {
                                if (abs(dragDistance) >= 40.dp.toPx()) {
                                    onFeedback()
                                    onBack()
                                }
                            },
                        )
                    },
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .clickable(
                                role = Role.Button,
                                onClickLabel = "Stäng historik",
                                onClick = {
                                    onFeedback()
                                    onBack()
                                },
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        ChevronIcon(
                            up = true,
                            color = palette.displayContent.copy(alpha = 0.85f),
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .clickable {
                                onFeedback()
                                onClear()
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        TrashIcon(
                            color = palette.displayContent.copy(alpha = 0.8f),
                            modifier = Modifier.size(24.dp),
                        )
                    }

                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "Historik",
                            color = palette.displayContent,
                            fontSize = 21.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }

                    Spacer(Modifier.size(44.dp))
                }
            }

            HorizontalDivider(color = palette.divider)

            if (state.history.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "Ingen historik än",
                        color = palette.expressionContent,
                        fontSize = 15.sp,
                    )
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                ) {
                    itemsIndexed(state.history, key = { _, entry -> entry.id }) { index, entry ->
                        HistoryRow(
                            entry = entry,
                            selected = index == selectedIndex,
                            onDelete = { id ->
                                onFeedback()
                                onDelete(id)
                            },
                            onSelect = { selected ->
                                onFeedback()
                                onSelect(selected)
                            },
                        )
                        HorizontalDivider(color = palette.divider)
                    }
                }
            }
        }
    }
}

/**
 * One history row. The delete button sits outside the clickable content column
 * so deleting and recalling can never trigger each other.
 */
@Composable
private fun HistoryRow(
    entry: HistoryEntry,
    selected: Boolean,
    onDelete: (Long) -> Unit,
    onSelect: (HistoryEntry) -> Unit,
) {
    val palette = LocalCalculatorPalette.current

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                if (selected) palette.displayContent.copy(alpha = 0.08f) else Color.Transparent,
            )
            .padding(horizontal = 8.dp, vertical = 10.dp),
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .clickable { onDelete(entry.id) },
            contentAlignment = Alignment.Center,
        ) {
            TrashIcon(
                color = palette.displayContent.copy(alpha = 0.75f),
                modifier = Modifier.size(24.dp),
            )
        }

        Spacer(Modifier.width(6.dp))

        Column(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(8.dp))
                .clickable { onSelect(entry) }
                .padding(top = 2.dp, end = 6.dp),
        ) {
            Text(
                text = entry.expression,
                color = palette.expressionContent,
                autoSize = TextAutoSize.StepBased(
                    minFontSize = 14.sp,
                    maxFontSize = 20.sp,
                    stepSize = 1.sp,
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = entry.result,
                color = palette.displayContent,
                autoSize = TextAutoSize.StepBased(
                    minFontSize = 14.sp,
                    maxFontSize = 26.sp,
                    stepSize = 1.sp,
                ),
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.End,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}


