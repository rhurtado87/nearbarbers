package com.nearbarbers.app.presentation.settings

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.nearbarbers.app.core.localization.CompactLanguageSwitch
import com.nearbarbers.app.core.localization.LocalAppLanguage
import com.nearbarbers.app.domain.language.AppLanguage

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onBackClick: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsState()
    val spanish = LocalAppLanguage.current == AppLanguage.SPANISH
    var showPasswordDialog by remember { mutableStateOf(false) }

    LaunchedEffect(state.passwordChangeVersion) {
        if (state.passwordChangeVersion > 0) {
            showPasswordDialog = false
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (spanish) "Configuración" else "Settings") },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = if (spanish) "Volver" else "Back")
                    }
                }
            )
        },
        containerColor = Color(0xFF121212)
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(if (spanish) "Idioma" else "Language", color = Color.White, style = MaterialTheme.typography.titleLarge)
            CompactLanguageSwitch(onLanguageChanged = viewModel::changeLanguage)
            if (state.languageError) {
                Text(
                    if (spanish) "No se pudo guardar el idioma. Inténtalo de nuevo." else "Could not save language. Please try again.",
                    color = MaterialTheme.colorScheme.error
                )
            }
            HorizontalDivider()
            Text(if (spanish) "Cambiar contraseña" else "Change password", color = Color.White, style = MaterialTheme.typography.titleLarge)
            if (state.passwordAvailable) {
                Button(
                    onClick = {
                        viewModel.clearPasswordMessage()
                        showPasswordDialog = true
                    },
                    enabled = !state.changingPassword
                ) {
                    Text(if (spanish) "Cambiar contraseña" else "Change password")
                }
            } else {
                Text(
                    if (spanish) "Disponible para cuentas con correo y contraseña. Para otras cuentas, cambia la contraseña con tu proveedor de acceso."
                    else "Available for email/password accounts. For other accounts, change your password with your sign-in provider.",
                    color = Color.LightGray
                )
            }
            if (!showPasswordDialog) state.passwordMessage?.let { message ->
                Text(
                    passwordMessage(message, spanish),
                    color = if (message == PasswordMessage.SUCCESS) Color(0xFF4CAF50) else Color(0xFFFF8A80)
                )
            }
        }
        if (showPasswordDialog) {
            var currentPassword by remember { mutableStateOf("") }
            var newPassword by remember { mutableStateOf("") }
            var confirmation by remember { mutableStateOf("") }
            val dismiss = {
                if (!state.changingPassword) {
                    showPasswordDialog = false
                    viewModel.clearPasswordMessage()
                }
            }
            AlertDialog(
                onDismissRequest = dismiss,
                containerColor = Color(0xFF1E1E1E),
                title = { Text(if (spanish) "Cambiar contraseña" else "Change password", color = Color.White) },
                text = {
                    Column(
                        Modifier.verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        PasswordField(
                            currentPassword, { currentPassword = it; viewModel.clearPasswordMessage() },
                            if (spanish) "Contraseña actual" else "Current password", state.changingPassword
                        )
                        PasswordField(
                            newPassword, { newPassword = it; viewModel.clearPasswordMessage() },
                            if (spanish) "Nueva contraseña" else "New password", state.changingPassword
                        )
                        PasswordField(
                            confirmation, { confirmation = it; viewModel.clearPasswordMessage() },
                            if (spanish) "Confirmar nueva contraseña" else "Confirm new password", state.changingPassword
                        )
                        state.passwordMessage?.let { message ->
                            if (message != PasswordMessage.SUCCESS) {
                                Text(passwordMessage(message, spanish), color = Color(0xFFFF8A80))
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(
                        onClick = { viewModel.changePassword(currentPassword, newPassword, confirmation) },
                        enabled = !state.changingPassword
                    ) {
                        Text(if (state.changingPassword) {
                            if (spanish) "Guardando..." else "Saving..."
                        } else {
                            if (spanish) "Guardar" else "Save"
                        })
                    }
                },
                dismissButton = {
                    TextButton(onClick = dismiss, enabled = !state.changingPassword) {
                        Text(if (spanish) "Cancelar" else "Cancel")
                    }
                }
            )
        }
    }
}

@Composable
private fun PasswordField(value: String, onChange: (String) -> Unit, label: String, busy: Boolean) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        enabled = !busy,
        singleLine = true,
        visualTransformation = PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
        modifier = Modifier.fillMaxWidth(),
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = Color.White,
            unfocusedTextColor = Color.White,
            focusedLabelColor = Color.LightGray,
            unfocusedLabelColor = Color.LightGray,
            focusedBorderColor = Color(0xFF4CAF50),
            unfocusedBorderColor = Color.Gray
        )
    )
}

private fun passwordMessage(message: PasswordMessage, spanish: Boolean): String = when (message) {
    PasswordMessage.CURRENT_REQUIRED -> if (spanish) "Introduce tu contraseña actual." else "Enter your current password."
    PasswordMessage.TOO_SHORT -> if (spanish) "La nueva contraseña debe tener al menos 6 caracteres." else "The new password must be at least 6 characters."
    PasswordMessage.MISMATCH -> if (spanish) "Las contraseñas nuevas no coinciden." else "The new passwords do not match."
    PasswordMessage.UNAVAILABLE -> if (spanish) "Inicia sesión con una cuenta de correo y contraseña." else "Sign in with an email/password account."
    PasswordMessage.INVALID_CREDENTIALS -> if (spanish) "No se pudo verificar la contraseña actual." else "Could not verify the current password."
    PasswordMessage.FAILED -> if (spanish) "No se pudo cambiar la contraseña. Inténtalo de nuevo." else "Could not change the password. Please try again."
    PasswordMessage.SUCCESS -> if (spanish) "Contraseña cambiada correctamente." else "Password changed successfully."
}
