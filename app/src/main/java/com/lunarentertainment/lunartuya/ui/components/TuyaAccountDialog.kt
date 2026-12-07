package com.lunarentertainment.lunartuya.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.lunarentertainment.lunartuya.domain.model.TuyaAccountState
import com.lunarentertainment.lunartuya.ui.theme.GlassBorderSoft
import com.lunarentertainment.lunartuya.ui.theme.LunarAmber
import com.lunarentertainment.lunartuya.ui.theme.LunarCyan
import com.lunarentertainment.lunartuya.ui.theme.LunarMagenta
import com.lunarentertainment.lunartuya.ui.theme.LunarViolet
import com.lunarentertainment.lunartuya.ui.theme.SurfaceNight
import com.lunarentertainment.lunartuya.ui.theme.TextPrimary
import com.lunarentertainment.lunartuya.ui.theme.TextSecondary

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TuyaAccountDialog(
    accountState: TuyaAccountState,
    onLoginWithEmail: (countryCode: String, email: String, password: String) -> Unit,
    onLoginWithPhone: (countryCode: String, phone: String, password: String) -> Unit,
    onSelectHome: (Long) -> Unit,
    onRefresh: () -> Unit,
    onLogout: () -> Unit,
    onDismiss: () -> Unit
) {
    var useEmail by remember { mutableStateOf(true) }
    var countryCode by remember { mutableStateOf("1") }
    var identifier by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceNight,
        titleContentColor = TextPrimary,
        textContentColor = TextSecondary,
        title = {
            Text(
                text = if (accountState.isLoggedIn) "Tuya Account & Homes" else "Sign in to Tuya",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (!accountState.isSdkConfigured) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(LunarAmber.copy(alpha = 0.14f))
                            .border(1.dp, LunarAmber.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                            .padding(10.dp)
                    ) {
                        Text(
                            text = "Tuya AppKey/AppSecret or t_s.bmp is not configured yet. Add THING_SMART_APPKEY & THING_SMART_SECRET to local.properties and run ./scripts/setup_tuya.sh.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = LunarAmber
                        )
                    }
                }

                if (accountState.isLoggedIn) {
                    Text(
                        text = "Signed in as ${accountState.userLabel ?: "Tuya User"}",
                        style = MaterialTheme.typography.bodyLarge,
                        color = TextPrimary
                    )

                    if (accountState.availableHomes.isNotEmpty()) {
                        Text(
                            text = "Select Home",
                            style = MaterialTheme.typography.labelLarge,
                            color = TextSecondary
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            accountState.availableHomes.forEach { home ->
                                val selected = home.homeId == accountState.currentHomeId
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(
                                            if (selected) LunarCyan.copy(alpha = 0.22f)
                                            else Color.White.copy(alpha = 0.06f)
                                        )
                                        .border(
                                            1.dp,
                                            if (selected) LunarCyan else GlassBorderSoft,
                                            RoundedCornerShape(12.dp)
                                        )
                                        .clickable { onSelectHome(home.homeId) }
                                        .padding(horizontal = 12.dp, vertical = 8.dp)
                                ) {
                                    Text(
                                        text = home.name,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (selected) TextPrimary else TextSecondary
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onRefresh,
                            enabled = !accountState.isLoading,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Refresh", color = LunarCyan)
                        }
                        OutlinedButton(
                            onClick = onLogout,
                            enabled = !accountState.isLoading,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Sign Out", color = LunarMagenta)
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.White.copy(alpha = 0.06f))
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        AuthModeButton(
                            label = "Email",
                            selected = useEmail,
                            onClick = { useEmail = true },
                            modifier = Modifier.weight(1f)
                        )
                        AuthModeButton(
                            label = "Phone",
                            selected = !useEmail,
                            onClick = { useEmail = false },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = countryCode,
                            onValueChange = { countryCode = it },
                            label = { Text("Code") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(0.28f)
                        )
                        OutlinedTextField(
                            value = identifier,
                            onValueChange = { identifier = it },
                            label = { Text(if (useEmail) "Email" else "Phone") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = if (useEmail) KeyboardType.Email else KeyboardType.Phone
                            ),
                            modifier = Modifier.weight(0.72f)
                        )
                    }

                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text("Password") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                accountState.errorMessage?.let { err ->
                    Text(
                        text = err,
                        style = MaterialTheme.typography.bodyMedium,
                        color = LunarMagenta
                    )
                }

                if (accountState.isLoading) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(
                            color = LunarCyan,
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp
                        )
                    }
                }
            }
        },
        confirmButton = {
            if (!accountState.isLoggedIn) {
                Button(
                    onClick = {
                        if (useEmail) {
                            onLoginWithEmail(countryCode, identifier, password)
                        } else {
                            onLoginWithPhone(countryCode, identifier, password)
                        }
                    },
                    enabled = accountState.isSdkConfigured &&
                        identifier.isNotBlank() &&
                        password.isNotBlank() &&
                        !accountState.isLoading,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = LunarCyan,
                        contentColor = Color(0xFF061018)
                    )
                ) {
                    Text("Sign In", fontWeight = FontWeight.Bold)
                }
            } else {
                TextButton(onClick = onDismiss) {
                    Text("Done", color = LunarCyan)
                }
            }
        },
        dismissButton = {
            if (!accountState.isLoggedIn) {
                TextButton(onClick = onDismiss) {
                    Text("Close", color = TextSecondary)
                }
            }
        }
    )
}

@Composable
private fun AuthModeButton(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (selected) LunarViolet.copy(alpha = 0.35f) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(vertical = 7.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) TextPrimary else TextSecondary
        )
    }
}
