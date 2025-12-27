package com.syntecxhub.encryptedchat

import android.app.Application
import androidx.appcompat.app.AppCompatDelegate

class EncryptedChatApp : Application() {
    override fun onCreate() {
        super.onCreate()
        // Ensure we're using light theme
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)
    }
}
