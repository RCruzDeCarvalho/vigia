package pt.ricardo.vigia

import android.app.Application

class VigiaApp : Application() {
    override fun onCreate() {
        super.onCreate()
        Boletim.criarCanais(this)
        Boletim.agendar(this)
    }
}
