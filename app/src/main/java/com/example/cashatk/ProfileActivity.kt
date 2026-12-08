package com.example.cashatk

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import com.example.cashatk.data.PreferenceHelper
import com.google.android.material.button.MaterialButton
import com.google.android.material.imageview.ShapeableImageView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

class ProfileActivity : AppCompatActivity() {
    private lateinit var prefs: PreferenceHelper
    private lateinit var profileImage: ShapeableImageView
    private lateinit var profileName: TextView
    private var photoJob: Job? = null
    private var photoLoaded = false
    private val photoFile get() = File(filesDir, "profile-photo.jpg")

    private val imagePicker = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) importPhoto(uri)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_profile)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            WindowInsetsCompat.CONSUMED
        }
        prefs = PreferenceHelper(this)
        profileImage = findViewById(R.id.iv_profile_image)
        profileName = findViewById(R.id.tv_profile_name)
        profileImage.setImageResource(R.drawable.ic_profile_placeholder)
        val openPicker = { imagePicker.launch(arrayOf("image/*")) }
        profileImage.setOnClickListener { openPicker() }
        findViewById<MaterialButton>(R.id.btn_change_photo).setOnClickListener { openPicker() }
        findViewById<android.view.View>(R.id.closeProfile).setOnClickListener { finish() }
        setupMenu()
    }

    override fun onResume() {
        super.onResume()
        profileName.text = prefs.getUserName().ifEmpty { getString(R.string.profile_default_name) }
        if (!photoLoaded && photoJob?.isActive != true) loadPhoto()
    }

    private fun loadPhoto() {
        photoJob = lifecycleScope.launch {
            val result = withContext(Dispatchers.IO) {
                val local = photoFile
                if (local.exists()) {
                    BitmapFactory.decodeFile(local.absolutePath)?.let { return@withContext it }
                }
                val legacy = prefs.getProfileImageUri()?.let(Uri::parse) ?: return@withContext null
                try {
                    val decoded = decodePhoto(this@ProfileActivity, legacy, 512)
                    persistPhoto(decoded)
                    decoded
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    null
                }
            }
            if (result != null) profileImage.setImageBitmap(result)
            else profileImage.setImageResource(R.drawable.ic_profile_placeholder)
            photoLoaded = true
        }
    }

    private fun importPhoto(uri: Uri) {
        val previous = photoJob
        photoJob = lifecycleScope.launch {
            try {
                previous?.cancelAndJoin()
                val bitmap = withContext(Dispatchers.IO) {
                    decodePhoto(this@ProfileActivity, uri, 512).also(::persistPhoto)
                }
                profileImage.setImageBitmap(bitmap)
                photoLoaded = true
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                Toast.makeText(this@ProfileActivity, "Could not save photo", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun persistPhoto(bitmap: Bitmap) {
        val temp = File(filesDir, "profile-photo.tmp")
        try {
            FileOutputStream(temp).use { output ->
                check(bitmap.compress(Bitmap.CompressFormat.JPEG, 86, output)) { "JPEG encoding failed" }
                output.fd.sync()
            }
            check(temp.renameTo(photoFile)) { "Could not replace profile photo" }
            prefs.clearProfileImageUri()
        } finally {
            if (temp.exists()) temp.delete()
        }
    }

    private fun setupMenu() {
        findViewById<android.view.View>(R.id.menu_categories).setOnClickListener {
            startActivity(Intent(this, CategoriesActivity::class.java))
        }
        findViewById<android.view.View>(R.id.menu_login_security).setOnClickListener {
            startActivity(Intent(this, LoginSecurityActivity::class.java))
        }
        findViewById<android.view.View>(R.id.menu_data_privacy).setOnClickListener {
            startActivity(Intent(this, DataPrivacyActivity::class.java))
        }
    }
}
