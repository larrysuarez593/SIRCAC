package com.larrysuarez.sirca

import android.app.Application
import com.larrysuarez.sirca.data.security.AlmacenIntentosPinCifrado
import com.larrysuarez.sirca.data.security.RepositorioCredencialesPinCifrado
import com.larrysuarez.sirca.domain.security.AutenticarPinUseCase
import com.larrysuarez.sirca.domain.security.ConfigurarPinUseCase
import com.larrysuarez.sirca.domain.security.HashPin
import com.larrysuarez.sirca.domain.security.LimitadorIntentos

/** Punto de composición de dependencias que deben vivir mientras se ejecuta la app. */
class SIRCAApplication : Application() {

    /** Se comparte el mismo limitador entre las pantallas que autentican socios. */
    val limitadorIntentosPin: LimitadorIntentos by lazy {
        LimitadorIntentos(AlmacenIntentosPinCifrado(this))
    }

    /** Autenticador local que combina credenciales cifradas y bloqueo progresivo. */
    val autenticarPinUseCase: AutenticarPinUseCase by lazy {
        AutenticarPinUseCase(
            RepositorioCredencialesPinCifrado(this),
            HashPin(),
            limitadorIntentosPin
        )
    }

    /** Configura una sola vez el PIN inicial de cada socio. */
    val configurarPinUseCase: ConfigurarPinUseCase by lazy {
        ConfigurarPinUseCase(
            RepositorioCredencialesPinCifrado(this),
            HashPin()
        )
    }
}
