package com.kbseyam.prayertimes.core.ui.components

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonGroup
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ButtonGroupScope
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButtonShapes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Composable
fun ExpressiveConnectedButtonGroup(
    modifier: Modifier = Modifier,
    verticalAlignment: Alignment.Vertical = Alignment.Top,
    content: ButtonGroupScope.() -> Unit,
) {
    ButtonGroup(
        overflowIndicator = { ButtonGroupDefaults.OverflowIndicator(menuState = it) },
        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
        verticalAlignment = verticalAlignment,
        modifier = modifier,
        content = content,
    )
}

@Composable
fun defaultConnectedToggleButtonShapes(
    index: Int,
    count: Int,
): ToggleButtonShapes = when {
    count <= 1 -> ButtonGroupDefaults.connectedMiddleButtonShapes()
    index == 0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
    index == count - 1 -> ButtonGroupDefaults.connectedTrailingButtonShapes()
    else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
}

@Composable
fun cardOptionConnectedToggleButtonShapes(
    index: Int,
    count: Int,
    outerCorner: Dp = 16.dp,
    innerCorner: Dp = 6.dp,
    pressedCorner: Dp = 10.dp,
): ToggleButtonShapes {
    val checkedShape = MaterialTheme.shapes.large
    val pressedShape = RoundedCornerShape(pressedCorner)
    return when {
        count <= 1 -> ButtonGroupDefaults.connectedMiddleButtonShapes(
            shape = RoundedCornerShape(outerCorner),
            pressedShape = pressedShape,
            checkedShape = checkedShape,
        )
        index == 0 -> ButtonGroupDefaults.connectedLeadingButtonShapes(
            shape = RoundedCornerShape(
                topStart = outerCorner,
                bottomStart = outerCorner,
                topEnd = innerCorner,
                bottomEnd = innerCorner,
            ),
            pressedShape = pressedShape,
            checkedShape = checkedShape,
        )
        index == count - 1 -> ButtonGroupDefaults.connectedTrailingButtonShapes(
            shape = RoundedCornerShape(
                topStart = innerCorner,
                bottomStart = innerCorner,
                topEnd = outerCorner,
                bottomEnd = outerCorner,
            ),
            pressedShape = pressedShape,
            checkedShape = checkedShape,
        )
        else -> ButtonGroupDefaults.connectedMiddleButtonShapes(
            shape = RoundedCornerShape(innerCorner),
            pressedShape = pressedShape,
            checkedShape = checkedShape,
        )
    }
}

@Composable
fun <T> ExpressiveToggleButtonGroup(
    items: List<T>,
    selectedItem: T,
    onSelectItem: (T) -> Unit,
    itemLabel: @Composable (T) -> String,
    modifier: Modifier = Modifier,
    haptic: HapticFeedback = LocalHapticFeedback.current,
    compressionLimit: Dp = 8.dp,
    shapesForIndex: @Composable (index: Int, count: Int) -> ToggleButtonShapes = { index, count ->
        defaultConnectedToggleButtonShapes(index = index, count = count)
    },
    menuItemTextStyle: TextStyle = LocalTextStyle.current,
    buttonContent: @Composable (
        item: T,
        label: String,
        isSelected: Boolean,
        shapes: ToggleButtonShapes,
        interactionSource: MutableInteractionSource,
        onSelect: () -> Unit,
        itemModifier: Modifier,
    ) -> Unit,
) {
    val resolvedItems = items.mapIndexed { index, item ->
        Triple(
            item,
            itemLabel(item),
            shapesForIndex(index, items.size),
        )
    }

    ButtonGroup(
        overflowIndicator = { ButtonGroupDefaults.OverflowIndicator(menuState = it) },
        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
        modifier = modifier,
    ) {
        resolvedItems.forEach { triple ->
            val item = triple.first
            val label = triple.second
            val buttonShapes = triple.third
            val isSelected = item == selectedItem
            val handleSelect = {
                if (!isSelected) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onSelectItem(item)
                }
            }
            customItem(
                buttonGroupContent = {
                    val interactionSource = remember { MutableInteractionSource() }
                    buttonContent(
                        item,
                        label,
                        isSelected,
                        buttonShapes,
                        interactionSource,
                        handleSelect,
                        Modifier
                            .weight(1f)
                            .animateWidth(
                                interactionSource = interactionSource,
                                compressionLimit = compressionLimit,
                            )
                            .pointerHoverIcon(PointerIcon.Hand),
                    )
                },
                menuContent = { menuState ->
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = label,
                                style = menuItemTextStyle,
                            )
                        },
                        onClick = {
                            handleSelect()
                            menuState.dismiss()
                        },
                    )
                },
            )
        }
    }
}
