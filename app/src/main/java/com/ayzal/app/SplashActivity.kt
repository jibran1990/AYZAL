package com.ayzal.app

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.appcompat.app.AppCompatActivity

/**
 * Splash Screen Activity for AYZAL.
 * 
 * Displays the AYZAL logo and branding on app launch,
 * then transitions to the main activity after a brief delay.
 */
class SplashActivity : AppCompatActivity() {

    private val SPLASH_DELAY_MS = 2000L

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_splash)

        // Auto-navigate to main activity after splash delay
        Handler(Looper.getMainLooper()).postDelayed({
            val intent = Intent(this, MainActivity::class.java)
            startActivity(intent)
            finish()
        }, SPLASH_DELAY_MS)
    }
}