package com.aegiswg.vpn.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults.SecondaryIndicator
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aegiswg.vpn.data.ConfigParser
import com.aegiswg.vpn.data.ManualConfigDraft
import com.aegiswg.vpn.data.TunnelProfile
import com.aegiswg.vpn.ui.theme.AegisColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileEditorSheet(
    editingProfile: TunnelProfile?,
    onDismiss: () -> Unit,
    onSave: (editingId: String?, name: String, rawConfig: String) -> String?
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val initialDraft = remember(editingProfile) {
        if (editingProfile != null) {
            ConfigParser.draftFromConfig(editingProfile.name, editingProfile.configText)
        } else {
            ManualConfigDraft()
        }
    }

    var selectedTab by remember { mutableIntStateOf(0) }
    var name by remember { mutableStateOf(initialDraft.name) }
    var draft by remember { mutableStateOf(initialDraft) }
    var rawText by remember { mutableStateOf(editingProfile?.configText ?: ConfigParser.buildFromDraft(initialDraft)) }
    var generatedPubKey by remember { mutableStateOf<String?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = AegisColors.Emerald,
        unfocusedBorderColor = AegisColors.Border,
        focusedLabelColor = AegisColors.Emerald,
        unfocusedLabelColor = AegisColors.TextSecondary,
        focusedTextColor = AegisColors.TextPrimary,
        unfocusedTextColor = AegisColors.TextPrimary,
        cursorColor = AegisColors.Emerald
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = AegisColors.Surface,
        contentColor = AegisColors.TextPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
        ) {
            Text(
                text = if (editingProfile == null) "Новый профиль WireGuard" else "Редактирование профиля",
                style = MaterialTheme.typography.titleLarge,
                color = AegisColors.TextPrimary
            )
            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Название (например, Германия VPS)") },
                singleLine = true,
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(12.dp))

            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = AegisColors.SurfaceElevated,
                contentColor = AegisColors.Emerald,
                indicator = { positions ->
                    SecondaryIndicator(
                        modifier = Modifier.tabIndicatorOffset(positions[selectedTab]),
                        color = AegisColors.Emerald
                    )
                }
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = {
                        if (selectedTab == 1) {
                            draft = ConfigParser.draftFromConfig(name, rawText)
                        }
                        selectedTab = 0
                    },
                    text = { Text("Поля") }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = {
                        if (selectedTab == 0) {
                            rawText = ConfigParser.buildFromDraft(draft)
                        }
                        selectedTab = 1
                    },
                    text = { Text("Текст .conf") }
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (selectedTab == 0) {
                    SectionCaption("[Interface]")
                    OutlinedTextField(
                        value = draft.privateKey,
                        onValueChange = { draft = draft.copy(privateKey = it) },
                        label = { Text("PrivateKey") },
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )
                    TextButton(
                        onClick = {
                            val (priv, pub) = ConfigParser.generateKeyPair()
                            draft = draft.copy(privateKey = priv)
                            generatedPubKey = pub
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoFixHigh,
                            contentDescription = null,
                            tint = AegisColors.Indigo
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Сгенерировать новую пару ключей", color = AegisColors.Indigo)
                    }
                    if (generatedPubKey != null) {
                        Text(
                            text = "Ваш PublicKey (добавьте на сервер): $generatedPubKey",
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                            color = AegisColors.Emerald,
                            modifier = Modifier
                                .background(AegisColors.EmeraldDim, RoundedCornerShape(8.dp))
                                .padding(10.dp)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = draft.address,
                            onValueChange = { draft = draft.copy(address = it) },
                            label = { Text("Address") },
                            singleLine = true,
                            colors = fieldColors,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = draft.mtu,
                            onValueChange = { draft = draft.copy(mtu = it.filter(Char::isDigit)) },
                            label = { Text("MTU (авто)") },
                            singleLine = true,
                            colors = fieldColors,
                            modifier = Modifier.weight(0.6f)
                        )
                    }
                    OutlinedTextField(
                        value = draft.dns,
                        onValueChange = { draft = draft.copy(dns = it) },
                        label = { Text("DNS (через запятую)") },
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(6.dp))
                    SectionCaption("[Peer]")
                    OutlinedTextField(
                        value = draft.peerPublicKey,
                        onValueChange = { draft = draft.copy(peerPublicKey = it) },
                        label = { Text("PublicKey сервера") },
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = draft.presharedKey,
                        onValueChange = { draft = draft.copy(presharedKey = it) },
                        label = { Text("PresharedKey (необязательно)") },
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = draft.endpoint,
                        onValueChange = { draft = draft.copy(endpoint = it) },
                        label = { Text("Endpoint (host:port)") },
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = draft.allowedIps,
                            onValueChange = { draft = draft.copy(allowedIps = it) },
                            label = { Text("AllowedIPs") },
                            singleLine = true,
                            colors = fieldColors,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = draft.persistentKeepalive,
                            onValueChange = {
                                draft = draft.copy(persistentKeepalive = it.filter(Char::isDigit))
                            },
                            label = { Text("Keepalive") },
                            singleLine = true,
                            colors = fieldColors,
                            modifier = Modifier.weight(0.55f)
                        )
                    }
                } else {
                    OutlinedTextField(
                        value = rawText,
                        onValueChange = { rawText = it },
                        label = { Text("Содержимое файла WireGuard (.conf)") },
                        minLines = 10,
                        maxLines = 16,
                        textStyle = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = FontFamily.Monospace,
                            fontSize = 13.sp,
                            lineHeight = 18.sp
                        ),
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            if (errorMessage != null) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = errorMessage!!,
                    style = MaterialTheme.typography.bodySmall,
                    color = AegisColors.Coral,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(AegisColors.CoralDim, RoundedCornerShape(10.dp))
                        .padding(10.dp)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Отмена", color = AegisColors.TextSecondary)
                }
                Button(
                    onClick = {
                        val finalConfig = if (selectedTab == 0) {
                            ConfigParser.buildFromDraft(draft)
                        } else {
                            rawText
                        }
                        val err = onSave(editingProfile?.id, name, finalConfig)
                        if (err == null) {
                            onDismiss()
                        } else {
                            errorMessage = err
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AegisColors.Emerald,
                        contentColor = AegisColors.Background
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1.4f)
                ) {
                    Text("Сохранить", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun SectionCaption(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium.copy(
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold
        ),
        color = AegisColors.Emerald
    )
}
