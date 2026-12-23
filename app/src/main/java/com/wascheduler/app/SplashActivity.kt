package com.wascheduler.app

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.view.animation.OvershootInterpolator
import androidx.appcompat.app.AppCompatActivity

class SplashActivity : AppCompatActivity() {

    private val handler = Handler(Looper.getMainLooper())
    private val openMain = Runnable {
        startActivity(Intent(this, MainActivity::class.java))
        finish()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_splash)

        val logo = findViewById<View>(R.id.splashLogo)
        logo.scaleX = 0.4f
        logo.scaleY = 0.4f
        logo.animate().alpha(1f).scaleX(1f).scaleY(1f)
            .setInterpolator(OvershootInterpolator())
            .setDuration(900)
            .withEndAction {
                logo.animate().translationY(-18f).setDuration(600).withEndAction {
                    logo.animate().translationY(0f).setDuration(600)
                }
            }

        val name = findViewById<View>(R.id.splashName)
        name.translationY = 60f
        name.animate().alpha(1f).translationY(0f).setStartDelay(700).setDuration(700)

        findViewById<View>(R.id.splashCredit)
            .animate().alpha(1f).setStartDelay(1400).setDuration(700)
    }

    override fun onResume() {
        super.onResume()
        handler.postDelayed(openMain, 3500)
    }

    override fun onPause() {
        handler.removeCallbacks(openMain)
        super.onPause()
    }
}
