package com.yourcompany.mymessenger

import android.app.Application
import android.os.Build
import androidx.core.splashscreen.SplashScreen
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import dagger.hilt.android.HiltAndroidApp
import timber.log.Timber

@HiltAndroidApp
class MyApplication : Application() {

    override fun onCreate() {
        super.onCreate()

        // Инициализация Timber для логгирования
        if (BuildConfig.DEBUG) {
            Timber.plant(Timber.DebugTree())
        }

        // Инициализация Splash Screen (используем правильный метод)
        initSplashScreen()
    }

    private fun initSplashScreen() {
        // В Android 12+ используем SplashScreen API
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val splashScreen = installSplashScreen()
            setupSplashScreen(splashScreen)
        }
    }

    private fun setupSplashScreen(splashScreen: SplashScreen) {
        splashScreen.setKeepOnScreenCondition {
            // Здесь можно добавить логику ожидания загрузки данных
            false // Возвращаем false, когда можно закрыть splash screen
        }
    }
}