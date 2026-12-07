package com.nearbarbers.app.core.localization

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.background
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.nearbarbers.app.domain.language.AppLanguage

@Composable
fun AppLanguageSwitch(
    onLanguageChanged: (AppLanguage) -> Unit,
    modifier: Modifier = Modifier
) {
    val isSpanish = LocalAppLanguage.current == AppLanguage.SPANISH

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "English",
            color = if (isSpanish) Color.Gray else Color.White,
            style = MaterialTheme.typography.labelSmall
        )
        Switch(
            checked = isSpanish,
            onCheckedChange = { checked ->
                onLanguageChanged(if (checked) AppLanguage.SPANISH else AppLanguage.ENGLISH)
            },
            modifier = Modifier.padding(horizontal = 8.dp)
        )
        Text(
            text = "Español",
            color = if (isSpanish) Color.White else Color.Gray,
            style = MaterialTheme.typography.labelSmall
        )
    }

}

@Composable
fun CompactLanguageSwitch(
    onLanguageChanged: (AppLanguage) -> Unit,
    modifier: Modifier = Modifier
) {
    val currentLanguage = LocalAppLanguage.current
    Row(
        modifier = modifier.background(Color(0xFF101820), RoundedCornerShape(50)),
        verticalAlignment = Alignment.CenterVertically
    ) {
        listOf(AppLanguage.SPANISH to "ES", AppLanguage.ENGLISH to "EN").forEach { (language, label) ->
            val selected = language == currentLanguage
            Text(
                text = label,
                color = if (selected) Color.White else Color(0xFF9BA7AE),
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .background(if (selected) Color(0xFF10BC70) else Color.Transparent, RoundedCornerShape(50))
                    .selectable(selected = selected, role = Role.RadioButton, onClick = { onLanguageChanged(language) })
                    .padding(horizontal = 14.dp, vertical = 7.dp)
            )
        }
    }
}
