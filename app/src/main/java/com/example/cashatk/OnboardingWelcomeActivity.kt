package com.example.cashatk

import android.content.Intent
import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.AppCompatButton
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

class OnboardingWelcomeActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_onboarding_welcome)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        resources.openRawResource(R.drawable.pip).use { stream ->
            val poses = android.graphics.BitmapFactory.decodeStream(stream)
            val pip = android.graphics.Bitmap.createBitmap(poses, 0, 0, poses.width / 2, poses.height / 2)
            findViewById<android.widget.ImageView>(R.id.ivOnboardingIllustration).setImageBitmap(pip)
        }
        findViewById<AppCompatButton>(R.id.btnGetStarted).setOnClickListener {
            startActivity(Intent(this, OnboardingNameActivity::class.java))
        }
    }
}
