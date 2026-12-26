package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.model.AppNotification
import com.example.model.LocalizedLabels
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.NavyTopBar
import com.example.ui.components.StatusPill
import com.example.ui.theme.GoldBorder
import com.example.ui.theme.GoldDeep
import com.example.ui.theme.GoldSoft
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.PureWhite
import com.example.ui.theme.StatusInfo

@Composable
fun NotificationsScreen(
    labels: LocalizedLabels,
    notifications: List<AppNotification>,
    onMarkRead: (String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        NavyTopBar(title = labels.notifications, subtitle = "${notifications.count { !it.read }} unread", onBack = onBack)
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (notifications.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Default.Notifications,
                        title = "No Notifications Yet",
                        subtitle = "Attendance IN/OUT, visits, photos, enquiries, agreements, and payments appear here."
                    )
                }
            } else {
                items(notifications, key = { it.id }) { n ->
                    Card(
                        modifier = Modifier.fillMaxWidth().clickable { if (!n.read) onMarkRead(n.id) },
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = if (n.read) PureWhite else GoldSoft.copy(alpha = 0.65f)),
                        border = BorderStroke(1.dp, if (n.read) MaterialTheme.colorScheme.outline else GoldBorder)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(n.title, style = MaterialTheme.typography.titleSmall, color = NavyDeep)
                                if (!n.read) StatusPill("NEW", GoldDeep, GoldSoft)
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(n.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(Modifier.height(6.dp))
                            Text("${n.employeeName}  ·  ${n.eventTimeText}", style = MaterialTheme.typography.labelSmall, color = StatusInfo)
                        }
                    }
                }
            }
        }
    }
}
