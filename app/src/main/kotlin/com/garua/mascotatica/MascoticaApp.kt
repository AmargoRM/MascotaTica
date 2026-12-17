package com.garua.mascotatica

import android.app.Application
import com.garua.mascotatica.work.Tareas

class MascoticaApp : Application() {
    override fun onCreate() {
        super.onCreate()
        Tareas.programar(this)
    }
}
