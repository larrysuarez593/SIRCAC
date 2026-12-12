package com.larrysuarez.sirca.ui.dashboard.activities.components

import android.app.DatePickerDialog
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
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
    val context = LocalContext.current
    Row(horizontalArrangement = Arrangement.SpaceBetween) {
        Column(Modifier.weight(1f)) {
            Text("Rotación automática mensual")
            Text("Inicio: ${DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(startMillis))}")
        }
        Switch(checked = enabled, onCheckedChange = onEnabledChange, enabled = canEnable)
    }
    OutlinedButton(onClick = { context.seleccionarMesRotacion(startMillis, onDateSelected) }) {
        Text("Elegir mes de inicio")
    }
}

private fun android.content.Context.seleccionarMesRotacion(startMillis: Long, onSelected: (Long) -> Unit) {
    val calendar = Calendar.getInstance().apply { timeInMillis = startMillis }
    DatePickerDialog(this, { _, year, month, day ->
        val selected = Calendar.getInstance().apply {
            set(year, month, day, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
            set(Calendar.DAY_OF_MONTH, 1)
        }.timeInMillis
        onSelected(selected)
    }, calendar.get(Calendar.YEAR), calendar.get(Calendar.MONTH), calendar.get(Calendar.DAY_OF_MONTH)).show()
}
