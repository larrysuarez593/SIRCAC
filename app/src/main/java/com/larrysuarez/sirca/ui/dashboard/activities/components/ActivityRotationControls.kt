package com.larrysuarez.sirca.ui.dashboard.activities.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.larrysuarez.sirca.ui.components.SelectorFechaDialog
import java.text.DateFormat
import java.util.Calendar
import java.util.Date

@Composable
internal fun ActivityRotationControls(
    startMillis: Long,
    enabled: Boolean,
    canEnable: Boolean,
    onDateSelected: (Long) -> Unit,
    onEnabledChange: (Boolean) -> Unit
) {
    var mostrarSelector by remember { mutableStateOf(false) }
    Row(horizontalArrangement = Arrangement.SpaceBetween) {
        Column(Modifier.weight(1f)) {
            Text("Rotación automática mensual")
            Text("Inicio: ${DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(startMillis))}")
        }
        Switch(checked = enabled, onCheckedChange = onEnabledChange, enabled = canEnable)
    }
    OutlinedButton(onClick = { mostrarSelector = true }) {
        Text("Elegir mes de inicio")
    }
    if (mostrarSelector) SelectorFechaDialog(
        fechaInicialMillis = startMillis,
        onSeleccionar = { millis ->
            val primerDia = Calendar.getInstance().apply {
                timeInMillis = millis
                set(Calendar.DAY_OF_MONTH, 1)
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis
            onDateSelected(primerDia)
        },
        onCerrar = { mostrarSelector = false }
    )
}
