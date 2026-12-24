package com.aegiswg.vpn.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.aegiswg.vpn.ui.theme.AegisColors

@Composable
fun ImportUrlDialog(
    isLoading: Boolean,
    errorMessage: String?,
    onDismiss: () -> Unit,
    onImport: (url: String, customName: String) -> Unit
) {
    val clipboardManager = LocalClipboardManager.current
    var url by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = AegisColors.Emerald,
        unfocusedBorderColor = AegisColors.Border,
        focusedLabelColor = AegisColors.Emerald,
        unfocusedLabelColor = AegisColors.TextSecondary,
        focusedTextColor = AegisColors.TextPrimary,
        unfocusedTextColor = AegisColors.TextPrimary,
        cursorColor = AegisColors.Emerald
    )

    AlertDialog(
        onDismissRequest = { if (!isLoading) onDismiss() },
        containerColor = AegisColors.SurfaceElevated,
        icon = {
            Icon(
                imageVector = Icons.Rounded.Link,
                contentDescription = null,
                tint = AegisColors.Emerald
            )
        },
        title = {
            Text(
                text = "Импорт по ссылке",
                color = AegisColors.TextPrimary
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Вставьте прямую ссылку (https://...) на файл конфигурации WireGuard (.conf).",
                    style = MaterialTheme.typography.bodySmall,
                    color = AegisColors.TextSecondary
                )
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it },
                    label = { Text("URL конфигурации") },
                    placeholder = { Text("https://example.com/wg0.conf") },
                    singleLine = true,
                    enabled = !isLoading,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(
                        enabled = !isLoading,
                        onClick = {
                            val clip = clipboardManager.getText()?.text?.trim().orEmpty()
                            if (clip.isNotEmpty()) {
                                url = clip
                            }
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ContentPaste,
                            contentDescription = null,
                            tint = AegisColors.Indigo,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Вставить из буфера", color = AegisColors.Indigo)
                    }
                }
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Название (необязательно)") },
                    singleLine = true,
                    enabled = !isLoading,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )
                if (errorMessage != null) {
                    Text(
                        text = errorMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = AegisColors.Coral
                    )
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !isLoading && url.isNotBlank(),
                onClick = { onImport(url, name) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = AegisColors.Emerald,
                    contentColor = AegisColors.Background
                ),
                shape = RoundedCornerShape(10.dp)
            ) {
                if (isLoading) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = AegisColors.Background
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Загрузка...")
                    }
                } else {
                    Text("Импортировать", fontWeight = FontWeight.SemiBold)
                }
            }
        },
        dismissButton = {
            TextButton(enabled = !isLoading, onClick = onDismiss) {
                Text("Отмена", color = AegisColors.TextSecondary)
            }
        }
    )
}
