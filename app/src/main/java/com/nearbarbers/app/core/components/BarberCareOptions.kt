package com.nearbarbers.app.core.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Accessible
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.AccessibilityNew
import androidx.compose.material.icons.filled.ChildCare
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Store
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.nearbarbers.app.domain.barber.BarberCareOption

private val CareGreen = Color(0xFF30E577)

@Composable
fun BarberCareOptionsEditor(
    selected: Set<BarberCareOption>,
    isSpanish: Boolean,
    enabled: Boolean,
    onOptionChange: (BarberCareOption, Boolean) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Top) {
            Icon(Icons.Default.Settings, contentDescription = null, tint = CareGreen)
            Column {
                Text(
                    if (isSpanish) "Disponibilidad y atención inclusiva" else "Availability and inclusive care",
                    color = Color.White,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    if (isSpanish) "Selecciona las opciones que ofreces. Puedes elegir varias."
                    else "Select the options you offer. You can choose more than one.",
                    color = Color.LightGray,
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
        Text(
            if (isSpanish) "Prototipo: los cambios no se publican y se borran al reiniciar. La verificación sigue siendo necesaria para aceptar citas."
            else "Prototype: changes are not published and are lost on restart. Verification is still required to accept bookings.",
            color = Color(0xFFFFC46B),
            style = MaterialTheme.typography.bodySmall
        )
        BarberCareOption.entries.forEach { option ->
            val checked = option in selected
            Card(
                modifier = Modifier.fillMaxWidth().toggleable(
                    value = checked,
                    enabled = enabled,
                    role = Role.Checkbox,
                    onValueChange = { onOptionChange(option, it) }
                ),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, CareGreen),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1E1E1E))
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(start = 12.dp, top = 8.dp, bottom = 8.dp, end = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(careOptionIcon(option), contentDescription = null, tint = CareGreen, modifier = Modifier.size(32.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(careOptionLabel(option, isSpanish), color = Color.White, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                        Text(careOptionDescription(option, isSpanish), color = Color.LightGray, style = MaterialTheme.typography.bodySmall)
                    }
                    Checkbox(
                        checked = checked,
                        onCheckedChange = null,
                        enabled = enabled,
                        colors = CheckboxDefaults.colors(checkedColor = CareGreen, uncheckedColor = Color.LightGray, checkmarkColor = Color.Black)
                    )
                }
            }
        }
        Text(
            if (isSpanish) "${selected.size} de 6 opciones seleccionadas" else "${selected.size} of 6 options selected",
            modifier = Modifier.align(Alignment.CenterHorizontally),
            color = Color.LightGray,
            style = MaterialTheme.typography.bodySmall
        )
    }
}

@Composable
fun BarberCareOptionsPreview(selected: Set<BarberCareOption>, isSpanish: Boolean) {
    if (selected.isEmpty()) return
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            if (isSpanish) "Servicios y modalidades de atención" else "Services and care options",
            color = Color.White,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Text(
            if (isSpanish) "Vista previa del prototipo; estas opciones no están publicadas."
            else "Prototype preview; these options are not published.",
            color = Color(0xFFFFC46B),
            style = MaterialTheme.typography.bodySmall
        )
        BarberCareOption.entries.filter { it in selected }.chunked(2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                row.forEach { option ->
                    Card(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, CareGreen),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF1E1E1E))
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(careOptionIcon(option), contentDescription = null, tint = CareGreen, modifier = Modifier.size(24.dp))
                            Text(careOptionLabel(option, isSpanish), color = Color.White, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
                if (row.size == 1) androidx.compose.foundation.layout.Spacer(modifier = Modifier.weight(1f))
            }
        }
    }
}

private fun careOptionIcon(option: BarberCareOption): ImageVector = when (option) {
    BarberCareOption.AT_SHOP -> Icons.Default.Store
    BarberCareOption.WALK_INS -> Icons.Default.AccessTime
    BarberCareOption.LIMITED_MOBILITY -> Icons.AutoMirrored.Filled.Accessible
    BarberCareOption.RECOVERY -> Icons.Default.Favorite
    BarberCareOption.CHILDREN -> Icons.Default.ChildCare
    BarberCareOption.DISABILITY -> Icons.Default.AccessibilityNew
}

private fun careOptionLabel(option: BarberCareOption, spanish: Boolean): String = when (option) {
    BarberCareOption.AT_SHOP -> if (spanish) "Trabaja en barbería" else "Works at a barbershop"
    BarberCareOption.WALK_INS -> if (spanish) "Atiende sin cita" else "Offers walk-ins"
    BarberCareOption.LIMITED_MOBILITY -> if (spanish) "Movilidad limitada" else "Limited mobility"
    BarberCareOption.RECOVERY -> if (spanish) "Personas en recuperación" else "People in recovery"
    BarberCareOption.CHILDREN -> if (spanish) "Atención a niños" else "Children"
    BarberCareOption.DISABILITY -> if (spanish) "Personas con discapacidad" else "People with disabilities"
}

private fun careOptionDescription(option: BarberCareOption, spanish: Boolean): String = when (option) {
    BarberCareOption.AT_SHOP -> if (spanish) "Atiende en un establecimiento físico." else "Works at a physical location."
    BarberCareOption.WALK_INS -> if (spanish) "Ofrece atención sin cita previa." else "Offers service without an appointment."
    BarberCareOption.LIMITED_MOBILITY -> if (spanish) "Atención para personas con movilidad limitada." else "Care for people with limited mobility."
    BarberCareOption.RECOVERY -> if (spanish) "Atención para personas en recuperación." else "Care for people in recovery."
    BarberCareOption.CHILDREN -> if (spanish) "Ofrece cortes y servicios infantiles." else "Offers cuts and services for children."
    BarberCareOption.DISABILITY -> if (spanish) "Atención adaptada a sus necesidades." else "Care adapted to individual needs."
}
