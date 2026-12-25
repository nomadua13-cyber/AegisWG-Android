package com.aegiswg.vpn.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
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
    val clipboard = LocalClipboardManager.current

    val initialDraft = remember(editingProfile) {
        if (editingProfile != null) {
            ConfigParser.draftFromConfig(editingProfile.name, editingProfile.configText)
        } else {
            ManualConfigDraft(
                address = "10.0.0.2/32",
                dns = "1.1.1.1, 1.0.0.1",
                mtu = "1280",
                allowedIps = "0.0.0.0/0",
                persistentKeepalive = "25"
            )
        }
    }

    var selectedTab by remember { mutableIntStateOf(0) }
    var showAdvanced by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf(initialDraft.name) }
    var draft by remember { mutableStateOf(initialDraft) }
    var rawText by remember {
        mutableStateOf(editingProfile?.configText ?: ConfigParser.buildFromDraft(initialDraft))
    }
    var generatedPubKey by remember { mutableStateOf<String?>(null) }
    var copiedNotice by remember { mutableStateOf(false) }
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
                text = if (editingProfile == null) "Новый профиль" else "Редактировать профиль",
                style = MaterialTheme.typography.titleLarge,
                color = AegisColors.TextPrimary
            )
            Spacer(modifier = Modifier.height(10.dp))

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Название (например, Мой VPN)") },
                singleLine = true,
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(10.dp))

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
                        errorMessage = null
                    },
                    text = { Text("Просто") }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = {
                        if (selectedTab == 0) {
                            rawText = ConfigParser.buildFromDraft(draft)
                        }
                        selectedTab = 1
                        errorMessage = null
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
                    Text(
                        text = "Обязательно заполните 4 поля ниже (все остальные уже настроены).",
                        style = MaterialTheme.typography.bodySmall,
                        color = AegisColors.TextMuted
                    )

                    // 1. Client Private Key
                    OutlinedTextField(
                        value = draft.privateKey,
                        onValueChange = {
                            draft = draft.copy(privateKey = it)
                            errorMessage = null
                        },
                        label = { Text("1. Ваш PrivateKey (ключ клиента)") },
                        singleLine = true,
                        trailingIcon = {
                            IconButton(onClick = {
                                val clip = clipboard.getText()?.text.orEmpty()
                                if (clip.isNotBlank()) {
                                    draft = draft.copy(privateKey = ConfigParser.cleanKey(clip))
                                }
                            }) {
                                Icon(
                                    Icons.Rounded.ContentPaste,
                                    contentDescription = "Вставить",
                                    tint = AegisColors.Indigo,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        },
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )

                    TextButton(
                        onClick = {
                            val (priv, pub) = ConfigParser.generateKeyPair()
                            draft = draft.copy(privateKey = priv)
                            generatedPubKey = pub
                            copiedNotice = false
                            errorMessage = null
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
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(AegisColors.AmberDim, RoundedCornerShape(12.dp))
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Это ВАШ ключ клиента — добавьте его НА СЕРВЕР. НЕ вставляйте его в поле «PublicKey сервера» ниже!",
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                color = AegisColors.Amber
                            )
                            Text(
                                text = generatedPubKey!!,
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                                color = AegisColors.TextPrimary
                            )
                            TextButton(
                                onClick = {
                                    clipboard.setText(AnnotatedString(generatedPubKey!!))
                                    copiedNotice = true
                                }
                            ) {
                                Icon(
                                    Icons.Rounded.ContentCopy,
                                    contentDescription = null,
                                    tint = AegisColors.Emerald,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    if (copiedNotice) "Скопировано ✓" else "Скопировать мой PublicKey",
                                    color = AegisColors.Emerald
                                )
                            }
                        }
                    }

                    // 2. Client Address
                    OutlinedTextField(
                        value = draft.address,
                        onValueChange = {
                            draft = draft.copy(address = it)
                            errorMessage = null
                        },
                        label = { Text("2. Ваш IP-адрес (Address)") },
                        placeholder = { Text("10.0.0.2/32") },
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )

                    // 3. Server Public Key
                    OutlinedTextField(
                        value = draft.peerPublicKey,
                        onValueChange = {
                            draft = draft.copy(peerPublicKey = it)
                            errorMessage = null
                        },
                        label = { Text("3. PublicKey сервера (из wg0.conf / панели)") },
                        singleLine = true,
                        trailingIcon = {
                            IconButton(onClick = {
                                val clip = clipboard.getText()?.text.orEmpty()
                                if (clip.isNotBlank()) {
                                    draft = draft.copy(peerPublicKey = ConfigParser.cleanKey(clip))
                                }
                            }) {
                                Icon(
                                    Icons.Rounded.ContentPaste,
                                    contentDescription = "Вставить",
                                    tint = AegisColors.Indigo,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        },
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )

                    // 4. Server Endpoint
                    OutlinedTextField(
                        value = draft.endpoint,
                        onValueChange = {
                            draft = draft.copy(endpoint = it)
                            errorMessage = null
                        },
                        label = { Text("4. Адрес и порт сервера (Endpoint)") },
                        placeholder = { Text("1.2.3.4:51820") },
                        singleLine = true,
                        trailingIcon = {
                            IconButton(onClick = {
                                val clip = clipboard.getText()?.text?.trim().orEmpty()
                                if (clip.isNotBlank()) {
                                    draft = draft.copy(endpoint = clip)
                                }
                            }) {
                                Icon(
                                    Icons.Rounded.ContentPaste,
                                    contentDescription = "Вставить",
                                    tint = AegisColors.Indigo,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        },
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )

                    // Collapsible advanced fields
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(AegisColors.SurfaceElevated)
                            .clickable { showAdvanced = !showAdvanced }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Дополнительные параметры (DNS, MTU, PSK)",
                            style = MaterialTheme.typography.labelMedium,
                            color = AegisColors.TextSecondary
                        )
                        Icon(
                            imageVector = if (showAdvanced) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = null,
                            tint = AegisColors.TextMuted
                        )
                    }

                    AnimatedVisibility(visible = showAdvanced) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedTextField(
                                    value = draft.dns,
                                    onValueChange = { draft = draft.copy(dns = it) },
                                    label = { Text("DNS") },
                                    singleLine = true,
                                    colors = fieldColors,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = draft.mtu,
                                    onValueChange = { draft = draft.copy(mtu = it.filter(Char::isDigit)) },
                                    label = { Text("MTU") },
                                    singleLine = true,
                                    colors = fieldColors,
                                    modifier = Modifier.weight(0.55f)
                                )
                            }
                            OutlinedTextField(
                                value = draft.presharedKey,
                                onValueChange = { draft = draft.copy(presharedKey = it) },
                                label = { Text("PresharedKey (если выдал сервер)") },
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
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(onClick = {
                            val clip = clipboard.getText()?.text.orEmpty()
                            if (clip.isNotBlank()) {
                                rawText = clip
                                errorMessage = null
                            }
                        }) {
                            Icon(
                                Icons.Rounded.ContentPaste,
                                contentDescription = null,
                                tint = AegisColors.Indigo,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Вставить из буфера", color = AegisColors.Indigo)
                        }
                    }
                    OutlinedTextField(
                        value = rawText,
                        onValueChange = {
                            rawText = it
                            errorMessage = null
                        },
                        label = { Text("Вставьте весь текст .conf") },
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
                        .padding(12.dp)
                )
            }

            Spacer(modifier = Modifier.height(14.dp))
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
                        if (selectedTab == 0) {
                            val draftErr = ConfigParser.validateDraft(draft)
                            if (draftErr != null) {
                                errorMessage = draftErr
                                return@Button
                            }
                        }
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
