package com.larrysuarez.sirca

import android.app.Application
import com.larrysuarez.sirca.data.security.AlmacenIntentosPinCifrado
import com.larrysuarez.sirca.domain.security.LimitadorIntentos

/** Punto de composición de dependencias que deben vivir mientras se ejecuta la app. */
class SIRCAApplication : Application() {

    /** Se comparte el mismo limitador entre las pantallas que autentican socios. */
    val limitadorIntentosPin: LimitadorIntentos by lazy {
        LimitadorIntentos(AlmacenIntentosPinCifrado(this))
    }
}
