package fr.matrix.notifier

import android.app.Application

class MatrixNotifierApp : Application() {

    override fun onCreate() {
        super.onCreate()
        MatrixSessionManager.init(this)
    }
}