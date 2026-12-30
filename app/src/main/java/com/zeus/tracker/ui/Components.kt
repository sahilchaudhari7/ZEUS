package com.zeus.tracker.ui

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.zeus.tracker.data.ZeusLogic
import java.time.LocalDate

/** Subtle press-scale feedback used by interactive cards and buttons. */
@Composable
fun Modifier.zeusPressable(onClick: () -> Unit): Modifier {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.97f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = 500f),
        label = "pressScale"
    )
    return this
        .scale(scale)
        .clip(RoundedCornerShape(20.dp))
        .clickable(interactionSource = interactionSource, indication = null, onClick = onClick)
}

@Composable
fun ZeusCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    brush: Brush? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val base = CardDefaults.cardColors(containerColor = ZeusColors.Charcoal)
    val clickModifier = if (onClick != null) Modifier.zeusPressable(onClick) else Modifier
    Card(
        modifier = modifier
            .then(clickModifier)
            .border(1.dp, ZeusColors.Hairline, RoundedCornerShape(20.dp)),
        shape = RoundedCornerShape(20.dp),
        colors = base,
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .let { if (brush != null) it.background(brush) else it }
        ) {
            Column(content = content)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ZeusScreen(
    title: String,
    onBack: () -> Unit,
    actions: @Composable RowScope.() -> Unit = {},
    content: @Composable (PaddingValues) -> Unit
) {
    Scaffold(
        containerColor = ZeusColors.Obsidian,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        title,
                        style = MaterialTheme.typography.titleLarge,
                        color = ZeusColors.Ivory
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.Rounded.ArrowBack,
                            contentDescription = "Back to Home",
                            tint = ZeusColors.Gold
                        )
                    }
                },
                actions = actions,
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = ZeusColors.Obsidian,
                    titleContentColor = ZeusColors.Ivory,
                    navigationIconContentColor = ZeusColors.Gold,
                    actionIconContentColor = ZeusColors.Gold
                )
            )
        },
        content = content
    )
}

@Composable
fun SectionLabel(
    text: String,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = text.uppercase(),
            style = MaterialTheme.typography.labelMedium,
            color = ZeusColors.Gold
        )
        trailing?.invoke()
    }
}

@Composable
fun EmptyState(
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 36.dp, horizontal = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(CircleShape)
                .background(ZeusColors.Charcoal)
                .border(1.dp, ZeusColors.Hairline, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = ZeusColors.Gold, modifier = Modifier.size(28.dp))
        }
        Spacer(Modifier.height(14.dp))
        Text(title, style = MaterialTheme.typography.titleMedium, color = ZeusColors.Ivory)
        Spacer(Modifier.height(6.dp))
        Text(
            subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = ZeusColors.Muted,
            textAlign = TextAlign.Center
        )
    }
}

/** Date navigator capped at today so future dates cannot be logged. */
@Composable
fun DateStrip(
    selected: LocalDate,
    onSelect: (LocalDate) -> Unit,
    modifier: Modifier = Modifier
) {
    val today = ZeusLogic.today()
    val isToday = selected == today
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        IconButton(onClick = { onSelect(selected.minusDays(1)) }) {
            Icon(Icons.Rounded.ChevronLeft, contentDescription = "Previous day", tint = ZeusColors.Ivory)
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                ZeusLogic.displayDate(ZeusLogic.toIso(selected)),
                style = MaterialTheme.typography.titleMedium,
                color = ZeusColors.Ivory
            )
            if (!isToday) {
                TextButton(onClick = { onSelect(today) }) {
                    Text("Today", color = ZeusColors.Gold, style = MaterialTheme.typography.labelMedium)
                }
            }
        }
        IconButton(
            onClick = { if (!isToday) onSelect(selected.plusDays(1)) },
            enabled = !isToday
        ) {
            Icon(
                Icons.Rounded.ChevronRight,
                contentDescription = "Next day",
                tint = if (isToday) ZeusColors.Muted.copy(alpha = 0.4f) else ZeusColors.Ivory
            )
        }
    }
}

@Composable
fun ZeusTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    leadingIcon: (@Composable () -> Unit)? = null,
    singleLine: Boolean = true,
    maxLines: Int = if (singleLine) 1 else Int.MAX_VALUE
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        placeholder = placeholder?.let { { Text(it, color = ZeusColors.Muted.copy(alpha = 0.6f)) } },
        leadingIcon = leadingIcon,
        singleLine = singleLine,
        maxLines = maxLines,
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        textStyle = MaterialTheme.typography.bodyLarge.copy(color = ZeusColors.Ivory),
        colors = TextFieldDefaults.colors(
            focusedTextColor = ZeusColors.Ivory,
            unfocusedTextColor = ZeusColors.Ivory,
            cursorColor = ZeusColors.Gold,
            focusedContainerColor = ZeusColors.CharcoalLight,
            unfocusedContainerColor = ZeusColors.CharcoalLight,
            focusedIndicatorColor = ZeusColors.Gold,
            unfocusedIndicatorColor = ZeusColors.Hairline,
            focusedLabelColor = ZeusColors.Gold,
            unfocusedLabelColor = ZeusColors.Muted
        )
    )
}

@Composable
fun ZeusPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = ZeusColors.Gold,
            contentColor = ZeusColors.Obsidian,
            disabledContainerColor = ZeusColors.CharcoalLight,
            disabledContentColor = ZeusColors.Muted
        )
    ) {
        Text(text, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
fun ZeusSecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, ZeusColors.Hairline),
        colors = ButtonDefaults.outlinedButtonColors(
            contentColor = ZeusColors.Gold,
            disabledContentColor = ZeusColors.Muted
        )
    ) {
        Text(text, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
fun ZeusDialog(
    title: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
    confirmLabel: String = "Save",
    confirmEnabled: Boolean = true,
    destructive: Boolean = false,
    content: @Composable ColumnScope.() -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ZeusColors.Charcoal,
        shape = RoundedCornerShape(24.dp),
        title = {
            Text(
                title,
                style = MaterialTheme.typography.titleLarge,
                color = ZeusColors.Ivory
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                content = content
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirm, enabled = confirmEnabled) {
                Text(
                    confirmLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (destructive) ZeusColors.Danger else ZeusColors.Gold
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", style = MaterialTheme.typography.labelLarge, color = ZeusColors.Muted)
            }
        }
    )
}

@Composable
fun ZeusListRow(
    title: String,
    subtitle: String? = null,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable RowScope.() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        leading?.invoke()
        if (leading != null) Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                title,
                style = MaterialTheme.typography.bodyLarge,
                color = ZeusColors.Ivory,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = ZeusColors.Muted)
            }
        }
        if (trailing != null) {
            Spacer(Modifier.width(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically, content = trailing)
        }
    }
}
