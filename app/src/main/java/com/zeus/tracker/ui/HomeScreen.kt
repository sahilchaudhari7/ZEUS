package com.zeus.tracker.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Monitoring
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.StickyNote2
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.zeus.tracker.data.Screen
import com.zeus.tracker.data.ZeusData
import com.zeus.tracker.data.ZeusLogic
import java.util.Calendar

@Composable
fun HomeScreen(data: ZeusData, onOpen: (Screen) -> Unit) {
    val today = ZeusLogic.today()
    val (completed, scheduled) = ZeusLogic.habitProgress(data, today)
    val water = ZeusLogic.waterTotal(data, today)
    val foodCount = ZeusLogic.foodEntries(data, today).size
    val hasJournal = ZeusLogic.journalEntry(data, today) != null
    val goal = data.waterGoalMl.coerceAtLeast(1)

    val cards = listOf(
        HomeCard(Screen.Habits, Icons.Rounded.CheckCircle, "Habits", "$completed of $scheduled today"),
        HomeCard(Screen.Food, Icons.Rounded.Restaurant, "Food", "$foodCount entries today"),
        HomeCard(Screen.Water, Icons.Rounded.WaterDrop, "Water", "$water / ${data.waterGoalMl} ml"),
        HomeCard(Screen.Journal, Icons.Rounded.EditNote, "Journal", if (hasJournal) "Entry written" else "Not written yet"),
        HomeCard(Screen.Notes, Icons.Rounded.StickyNote2, "Notes", "${data.notes.size} saved"),
        HomeCard(Screen.Progress, Icons.Rounded.Monitoring, "Progress", "History & stats")
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        Column {
            Text(
                text = "ZEUS",
                style = MaterialTheme.typography.displayLarge,
                color = ZeusColors.Gold
            )
            Text(
                text = "Rise of the Fallen.",
                style = MaterialTheme.typography.labelMedium,
                color = ZeusColors.Muted
            )
            Spacer(Modifier.height(24.dp))
            Text(
                text = greeting(),
                style = MaterialTheme.typography.headlineMedium,
                color = ZeusColors.Ivory
            )
            Text(
                text = ZeusLogic.displayDate(ZeusLogic.todayIso()),
                style = MaterialTheme.typography.bodyMedium,
                color = ZeusColors.IceBlue
            )
        }

        ZeusCard(
            brush = Brush.linearGradient(
                listOf(ZeusColors.CharcoalLight, ZeusColors.Charcoal)
            )
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                SectionLabel("Today's overview")
                Spacer(Modifier.height(16.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    OverviewMetric(
                        label = "Habits",
                        value = "$completed / $scheduled",
                        modifier = Modifier.weight(1f)
                    )
                    OverviewMetric(
                        label = "Water",
                        value = "$water ml",
                        sub = "of ${data.waterGoalMl} ml",
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(14.dp))
                LinearProgressIndicator(
                    progress = { (completed.toFloat() / scheduled.coerceAtLeast(1)).coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(CircleShape),
                    color = ZeusColors.Gold,
                    trackColor = ZeusColors.CharcoalLight,
                    drawStopIndicator = {}
                )
                Spacer(Modifier.height(6.dp))
                LinearProgressIndicator(
                    progress = { (water.toFloat() / goal).coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(CircleShape),
                    color = ZeusColors.IceBlue,
                    trackColor = ZeusColors.CharcoalLight,
                    drawStopIndicator = {}
                )
                Spacer(Modifier.height(18.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    OverviewMetric(
                        label = "Food",
                        value = "$foodCount",
                        sub = if (foodCount == 1) "entry" else "entries",
                        modifier = Modifier.weight(1f)
                    )
                    OverviewMetric(
                        label = "Journal",
                        value = if (hasJournal) "Written" else "Pending",
                        tint = if (hasJournal) ZeusColors.Gold else ZeusColors.Muted,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        SectionLabel("Your space")
        for (row in cards.chunked(2)) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                for (card in row) {
                    HomeCardItem(card = card, onOpen = onOpen, modifier = Modifier.weight(1f))
                }
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun OverviewMetric(
    label: String,
    value: String,
    sub: String? = null,
    tint: Color = ZeusColors.Ivory,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Text(label.uppercase(), style = MaterialTheme.typography.labelMedium, color = ZeusColors.Muted)
        Spacer(Modifier.height(4.dp))
        Text(
            value,
            style = MaterialTheme.typography.titleLarge,
            color = tint,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (sub != null) {
            Text(sub, style = MaterialTheme.typography.bodyMedium, color = ZeusColors.Muted)
        }
    }
}

@Composable
private fun HomeCardItem(
    card: HomeCard,
    onOpen: (Screen) -> Unit,
    modifier: Modifier = Modifier
) {
    ZeusCard(modifier = modifier.height(142.dp), onClick = { onOpen(card.screen) }) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight()
                .padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(ZeusColors.Gold.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(card.icon, contentDescription = null, tint = ZeusColors.Gold, modifier = Modifier.size(20.dp))
            }
            Column {
                Text(card.title, style = MaterialTheme.typography.titleMedium, color = ZeusColors.Ivory)
                Text(
                    card.subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = ZeusColors.Muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

private data class HomeCard(
    val screen: Screen,
    val icon: ImageVector,
    val title: String,
    val subtitle: String
)

private fun greeting(): String = when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
    in 5..11 -> "Good morning"
    in 12..16 -> "Good afternoon"
    in 17..21 -> "Good evening"
    else -> "Good night"
}
