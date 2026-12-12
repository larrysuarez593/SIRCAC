package com.larrysuarez.sirca.core.di

import android.app.Application

/** Android bootstrap; dependencias de la aplicación viven en [AppContainer]. */
class SIRCAApplication : Application() {
    val container: AppContainer by lazy { AppContainer(this) }
}
