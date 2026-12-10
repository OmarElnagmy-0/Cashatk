package com.example.cashatk

import android.graphics.Bitmap
import android.net.Uri
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.*
import org.junit.Test
import java.io.File

class PhotoTest {
    @Test fun largeImagesWithoutAnExtensionAreSampled() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val file = File.createTempFile("test", ".bin", context.cacheDir)
        try {
            val original = Bitmap.createBitmap(3200, 1600, Bitmap.Config.ARGB_8888)
            file.outputStream().use { original.compress(Bitmap.CompressFormat.JPEG, 90, it) }
            original.recycle()
            val photo = decodePhoto(context, Uri.fromFile(file), 512)
            assertTrue(photo.width in 1..512)
            assertEquals(photo.width, photo.height * 2)
        } finally {
            file.delete()
        }
    }
}
