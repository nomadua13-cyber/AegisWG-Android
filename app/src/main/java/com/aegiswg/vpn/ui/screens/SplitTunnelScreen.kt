package com.aegiswg.vpn.ui.screens

import android.graphics.drawable.Drawable
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import com.aegiswg.vpn.data.InstalledAppInfo
import com.aegiswg.vpn.data.SplitTunnelMode
import com.aegiswg.vpn.ui.theme.AegisColors

@Composable
fun SplitTunnelScreen(
    initialMode: SplitTunnelMode,
    initialSelectedPackages: Set<String>,
    apps: List<InstalledAppInfo>,
    isLoading: Boolean,
    onLoadApps: () -> Unit,
    getAppIcon: (String) -> Drawable?,
    onBack: () -> Unit,
    onSave: (SplitTunnelMode, Set<String>) -> Unit,
    modifier: Modifier = Modifier
) {
    LaunchedEffect(Unit) { onLoadApps() }

    var mode by remember(initialMode) { mutableStateOf(initialMode) }
    var selected by remember(initialSelectedPackages) { mutableStateOf(initialSelectedPackages) }
    var query by remember { mutableStateOf("") }
    var showSystemApps by remember { mutableStateOf(false) }

    val filteredApps = remember(apps, query, showSystemApps) {
        val q = query.trim().lowercase()
        apps.filter { app ->
            (showSystemApps || !app.isSystem) &&
                (q.isEmpty() || app.label.lowercase().contains(q) || app.packageName.lowercase().contains(q))
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        // Top bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Назад",
                    tint = AegisColors.TextPrimary
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Split Tunneling",
                    style = MaterialTheme.typography.titleLarge,
                    color = AegisColors.TextPrimary
                )
                Text(
                    text = "Выбрано приложений: ${selected.size}",
                    style = MaterialTheme.typography.bodySmall,
                    color = AegisColors.TextSecondary
                )
            }
            Button(
                onClick = {
                    onSave(mode, selected)
                    onBack()
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = AegisColors.Emerald,
                    contentColor = AegisColors.Background
                ),
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
            ) {
                Text("Готово", fontWeight = FontWeight.SemiBold)
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Mode chips
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SplitTunnelMode.entries.forEach { m ->
                FilterChip(
                    selected = mode == m,
                    onClick = { mode = m },
                    label = {
                        Text(
                            text = when (m) {
                                SplitTunnelMode.ALL_APPS -> "Все"
                                SplitTunnelMode.EXCLUDE -> "Исключить"
                                SplitTunnelMode.INCLUDE -> "Только"
                            },
                            maxLines = 1
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = AegisColors.EmeraldDim,
                        selectedLabelColor = AegisColors.Emerald,
                        containerColor = AegisColors.Surface,
                        labelColor = AegisColors.TextSecondary
                    ),
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Text(
            text = mode.subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = AegisColors.TextMuted,
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp)
        )

        if (mode != SplitTunnelMode.ALL_APPS) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Поиск приложения...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = AegisColors.Emerald,
                    unfocusedBorderColor = AegisColors.Border,
                    focusedTextColor = AegisColors.TextPrimary,
                    unfocusedTextColor = AegisColors.TextPrimary
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Switch(
                        checked = showSystemApps,
                        onCheckedChange = { showSystemApps = it },
                        colors = SwitchDefaults.colors(checkedThumbColor = AegisColors.Emerald)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Системные",
                        style = MaterialTheme.typography.bodySmall,
                        color = AegisColors.TextSecondary
                    )
                }
                Row {
                    TextButton(onClick = { selected = selected + filteredApps.map { it.packageName } }) {
                        Text("Все", color = AegisColors.Indigo)
                    }
                    TextButton(onClick = { selected = emptySet() }) {
                        Text("Сброс", color = AegisColors.TextMuted)
                    }
                }
            }

            if (isLoading) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) {
                    CircularProgressIndicator(color = AegisColors.Emerald)
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 16.dp)
                ) {
                    items(filteredApps, key = { it.packageName }) { appInfo ->
                        val checked = selected.contains(appInfo.packageName)
                        AppRow(
                            info = appInfo,
                            checked = checked,
                            icon = getAppIcon(appInfo.packageName),
                            onToggle = {
                                selected = if (checked) {
                                    selected - appInfo.packageName
                                } else {
                                    selected + appInfo.packageName
                                }
                            }
                        )
                    }
                }
            }
        } else {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(24.dp)
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Rounded.Apps,
                        contentDescription = null,
                        tint = AegisColors.TextMuted,
                        modifier = Modifier.size(48.dp)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Выберите «Исключить» или «Только» сверху,\nчтобы настроить приложения для VPN.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = AegisColors.TextSecondary
                    )
                }
            }
        }
    }
}

@Composable
private fun AppRow(
    info: InstalledAppInfo,
    checked: Boolean,
    icon: Drawable?,
    onToggle: () -> Unit
) {
    val shape = RoundedCornerShape(14.dp)
    val bitmap = remember(info.packageName, icon) {
        icon?.let {
            runCatching { it.toBitmap(width = 96, height = 96).asImageBitmap() }.getOrNull()
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(AegisColors.Surface)
            .border(
                width = 1.dp,
                color = if (checked) AegisColors.Emerald.copy(alpha = 0.5f) else AegisColors.Border,
                shape = shape
            )
            .clickable(onClick = onToggle)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = null,
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(10.dp))
            )
        } else {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(AegisColors.SurfaceElevated)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Apps,
                    contentDescription = null,
                    tint = AegisColors.TextMuted,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = info.label,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                color = AegisColors.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = info.packageName,
                style = MaterialTheme.typography.bodySmall,
                color = AegisColors.TextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Checkbox(
            checked = checked,
            onCheckedChange = { onToggle() },
            colors = CheckboxDefaults.colors(
                checkedColor = AegisColors.Emerald,
                checkmarkColor = AegisColors.Background,
                uncheckedColor = AegisColors.TextMuted
            )
        )
    }
}
