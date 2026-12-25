package com.larrysuarez.sirca.acceso.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp

@Composable
fun PantallaAccesoSupabase(cargando: Boolean, mensaje: String?, ingresar: (String, String) -> Unit) {
    var correo by remember { mutableStateOf("") }
    var contrasena by remember { mutableStateOf("") }
    Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.Center) {
        Text("Acceso a SIRCAC", style = MaterialTheme.typography.headlineMedium)
        Spacer(Modifier.height(16.dp))
        OutlinedTextField(correo, { correo = it }, label = { Text("Correo de Supabase") },
            singleLine = true, enabled = !cargando, modifier = Modifier.fillMaxWidth(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email))
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(contrasena, { contrasena = it }, label = { Text("Contraseña") },
            singleLine = true, enabled = !cargando, modifier = Modifier.fillMaxWidth(),
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password))
        Spacer(Modifier.height(16.dp))
        Button(onClick = {
            val clave = contrasena
            contrasena = ""
            ingresar(correo.trim(), clave)
        }, enabled = !cargando && correo.isNotBlank() && contrasena.isNotEmpty(),
            modifier = Modifier.fillMaxWidth()) { Text(if (cargando) "Validando…" else "Continuar") }
        if (mensaje != null) Text(mensaje, color = MaterialTheme.colorScheme.error)
    }
}
