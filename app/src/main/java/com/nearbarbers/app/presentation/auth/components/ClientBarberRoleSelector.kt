package com.nearbarbers.app.presentation.auth.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.nearbarbers.app.domain.auth.UserRole

/**
 * Client vs Barber account type (used on sign-up; login resolves role from stored profile).
 */
@Composable
fun ClientBarberRoleSelector(
    selectedRole: UserRole,
    onRoleChanged: (UserRole) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        RoleChip(
            text = "Client",
            isSelected = selectedRole == UserRole.CLIENT,
            onClick = { onRoleChanged(UserRole.CLIENT) },
            modifier = Modifier.weight(1f)
        )
        RoleChip(
            text = "Barber",
            isSelected = selectedRole == UserRole.BARBER,
            onClick = { onRoleChanged(UserRole.BARBER) },
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun RoleChip(
    text: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.height(48.dp),
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(
            width = 2.dp,
            color = if (isSelected) Color(0xFF4CAF50) else Color(0xFF333333)
        ),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = if (isSelected) Color(0xFF2D5016) else Color.Transparent,
            contentColor = if (isSelected) Color.White else Color.Gray
        )
    ) {
        Text(text = text, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal)
    }
}
