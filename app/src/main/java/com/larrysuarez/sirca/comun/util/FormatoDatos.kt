package com.larrysuarez.sirca.comun.util

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation

internal fun formatearDni(dni: String?): String {
    val limpio = dni?.trim().orEmpty()
    val digitos = limpio.filter(Char::isDigit)
    return if (digitos.length == 13) {
        "${digitos.substring(0, 4)}-${digitos.substring(4, 8)}-${digitos.substring(8, 13)}"
    } else {
        limpio
    }
}

internal fun formatearTelefono(telefono: String?): String {
    val limpio = telefono?.trim().orEmpty()
    val digitos = limpio.filter(Char::isDigit)
    return if (digitos.length == 8) {
        "${digitos.substring(0, 4)}-${digitos.substring(4, 8)}"
    } else {
        limpio
    }
}

internal class DniVisualTransformation : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val digitos = text.text.filter(Char::isDigit).take(13)
        val out = buildString {
            for (i in digitos.indices) {
                append(digitos[i])
                if (i == 3 || i == 7) {
                    if (i < digitos.lastIndex) append('-')
                }
            }
        }
        val offsetMapping = object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int {
                val clamped = offset.coerceIn(0, digitos.length)
                return when {
                    clamped <= 4 -> clamped
                    clamped <= 8 -> clamped + 1
                    else -> clamped + 2
                }.coerceAtMost(out.length)
            }

            override fun transformedToOriginal(offset: Int): Int {
                val clamped = offset.coerceIn(0, out.length)
                return when {
                    clamped <= 4 -> clamped
                    clamped <= 9 -> clamped - 1
                    else -> clamped - 2
                }.coerceIn(0, digitos.length)
            }
        }
        return TransformedText(AnnotatedString(out), offsetMapping)
    }
}
