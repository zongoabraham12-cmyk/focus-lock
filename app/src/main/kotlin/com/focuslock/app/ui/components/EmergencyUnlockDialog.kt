package com.focuslock.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

private const val COOLDOWN_SECONDS = 60
private const val CHALLENGE_CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"

private fun generateChallengeCode(): String {
    return (1..4).joinToString("-") {
        (1..4).map { CHALLENGE_CHARS.random() }.joinToString("")
    }
}

@Composable
fun EmergencyUnlockDialog(
    onDismiss: () -> Unit,
    onConfirmEmergencyUnlock: () -> Unit
) {
    var secondsLeft by remember { mutableIntStateOf(COOLDOWN_SECONDS) }
    val challengeCode = remember { generateChallengeCode() }
    var typedCode by remember { mutableStateOf("") }
    var pasteWarning by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        while (secondsLeft > 0) {
            delay(1000L)
            secondsLeft--
        }
    }

    val isCooldownDone = secondsLeft == 0
    val normalizedInput = typedCode.trim().uppercase()
    val isCodeValid = normalizedInput == challengeCode

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Default.Warning,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(32.dp)
            )
        },
        title = {
            Text(
                text = "Déblocage d'urgence",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Ce mode est réservé aux vraies urgences. Pour éviter un déblocage impulsif, attendez la fin du compte à rebours puis recopiez le code manuellement.",
                    style = MaterialTheme.typography.bodyMedium
                )

                if (!isCooldownDone) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.4f))
                            .padding(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Délai de réflexion : ${secondsLeft}s",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.error
                        )
                        LinearProgressIndicator(
                            progress = { (COOLDOWN_SECONDS - secondsLeft).toFloat() / COOLDOWN_SECONDS.toFloat() },
                            modifier = Modifier.fillMaxWidth(),
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                } else {
                    Text(
                        text = "Recopiez exactement ce code (avec les tirets) :",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )

                    Text(
                        text = challengeCode,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .border(
                                1.dp,
                                MaterialTheme.colorScheme.outline,
                                RoundedCornerShape(10.dp)
                            )
                            .padding(vertical = 12.dp, horizontal = 8.dp),
                        textAlign = TextAlign.Center,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        letterSpacing = 1.5.sp
                    )

                    OutlinedTextField(
                        value = typedCode,
                        onValueChange = { newValue ->
                            // Reject pasted strings (more than 2 chars inserted at once)
                            if (newValue.length - typedCode.length > 2) {
                                pasteWarning = true
                            } else {
                                pasteWarning = false
                                typedCode = newValue.uppercase()
                            }
                        },
                        label = { Text("Saisir le code de sécurité") },
                        placeholder = { Text("XXXX-XXXX-XXXX-XXXX") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        isError = pasteWarning
                    )

                    if (pasteWarning) {
                        Text(
                            text = "Le copier-coller est désactivé. Tapez le code caractère par caractère.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = onDismiss) {
                    Text("Annuler")
                }
                Spacer(modifier = Modifier.height(0.dp))
                Button(
                    onClick = onConfirmEmergencyUnlock,
                    enabled = isCooldownDone && isCodeValid,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    Text("Débloquer")
                }
            }
        }
    )
}
