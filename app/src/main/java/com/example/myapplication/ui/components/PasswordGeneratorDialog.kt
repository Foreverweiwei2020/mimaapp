package com.example.myapplication.ui.components

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapplication.data.PasswordGenerator
import com.example.myapplication.data.PasswordGeneratorConfig
import com.example.myapplication.ui.theme.Brand500
import com.example.myapplication.ui.theme.Slate300
import com.example.myapplication.ui.theme.Slate400
import com.example.myapplication.ui.theme.Slate600
import com.example.myapplication.ui.theme.Slate700
import com.example.myapplication.ui.theme.Slate800
import com.example.myapplication.Strings

@Composable
fun PasswordGeneratorDialog(
    onDismiss: () -> Unit,
    onPasswordSelected: (String) -> Unit,
    initialPassword: String = ""
) {
    val context = LocalContext.current

    var length by remember { mutableIntStateOf(16) }
    var includeUppercase by remember { mutableStateOf(true) }
    var includeLowercase by remember { mutableStateOf(true) }
    var includeDigits by remember { mutableStateOf(true) }
    var includeSpecial by remember { mutableStateOf(true) }
    var generatedPassword by remember {
        mutableStateOf(initialPassword.ifEmpty {
            PasswordGenerator.generate(PasswordGeneratorConfig(length, includeUppercase, includeLowercase, includeDigits, includeSpecial))
        })
    }

    fun regenerate() {
        val config = PasswordGeneratorConfig(
            length = length,
            includeUppercase = includeUppercase,
            includeLowercase = includeLowercase,
            includeDigits = includeDigits,
            includeSpecial = includeSpecial
        )
        generatedPassword = PasswordGenerator.generate(config)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = Strings.get(context, "dialog_password_generator_title"),
                fontWeight = FontWeight.SemiBold,
                fontSize = 17.sp
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(Slate700.copy(alpha = 0.08f))
                        .padding(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = generatedPassword,
                            modifier = Modifier.weight(1f),
                            color = Slate800,
                            fontSize = 15.sp,
                            fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        IconButton(
                            onClick = { regenerate() },
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Refresh,
                                contentDescription = Strings.get(context, "action_regenerate"),
                                tint = Brand500,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        IconButton(
                            onClick = {
                                val clipboard = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                                val clip = android.content.ClipData.newPlainText("password", generatedPassword)
                                clipboard.setPrimaryClip(clip)
                                Toast.makeText(context, Strings.get(context, "toast_password_copied"), Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ContentCopy,
                                contentDescription = Strings.get(context, "action_copy"),
                                tint = Brand500,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                PasswordStrengthIndicator(
                    password = generatedPassword,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )

                Text(
                    text = Strings.get(context, "label_password_length", length),
                    color = Slate600,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium
                )
                Slider(
                    value = length.toFloat(),
                    onValueChange = {
                        length = it.toInt()
                        regenerate()
                    },
                    valueRange = 6f..32f,
                    steps = 25,
                    colors = SliderDefaults.colors(
                        thumbColor = Brand500,
                        activeTrackColor = Brand500,
                        inactiveTrackColor = Slate300
                    )
                )

                SwitchRow(
                    label = Strings.get(context, "toggle_uppercase"),
                    checked = includeUppercase,
                    onCheckedChange = {
                        includeUppercase = it
                        if (!includeUppercase && !includeLowercase && !includeDigits && !includeSpecial) {
                            includeLowercase = true
                        }
                        regenerate()
                    }
                )
                SwitchRow(
                    label = Strings.get(context, "toggle_lowercase"),
                    checked = includeLowercase,
                    onCheckedChange = {
                        includeLowercase = it
                        if (!includeUppercase && !includeLowercase && !includeDigits && !includeSpecial) {
                            includeUppercase = true
                        }
                        regenerate()
                    }
                )
                SwitchRow(
                    label = Strings.get(context, "toggle_digits"),
                    checked = includeDigits,
                    onCheckedChange = {
                        includeDigits = it
                        if (!includeUppercase && !includeLowercase && !includeDigits && !includeSpecial) {
                            includeLowercase = true
                        }
                        regenerate()
                    }
                )
                SwitchRow(
                    label = Strings.get(context, "toggle_special"),
                    checked = includeSpecial,
                    onCheckedChange = {
                        includeSpecial = it
                        if (!includeUppercase && !includeLowercase && !includeDigits && !includeSpecial) {
                            includeLowercase = true
                        }
                        regenerate()
                    }
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onPasswordSelected(generatedPassword)
                    onDismiss()
                }
            ) {
                Text(Strings.get(context, "action_use_password"), color = Brand500, fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(Strings.get(context, "action_close"), color = Slate400)
            }
        }
    )
}

@Composable
private fun SwitchRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            color = Slate600,
            fontSize = 13.sp
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = Brand500,
                uncheckedThumbColor = Color.White,
                uncheckedTrackColor = Slate300
            )
        )
    }
}
