package com.simobr.spotthechameleon

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** The copyContent task puts repo-root content/ into the APK assets. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [36], application = Application::class)
class ContentAssetsTest {

    @Test
    fun contentFolderIsPackagedAsAssets() {
        val assets = ApplicationProvider.getApplicationContext<Application>().assets
        val files = assets.list("content").orEmpty()
        assertTrue("assets/content is empty", files.isNotEmpty())
        for (name in listOf("levels.json", "species.json")) {
            assertTrue("$name missing from assets/content", name in files)
            val bytes = assets.open("content/$name").use { it.readBytes() }
            assertTrue("$name is empty", bytes.isNotEmpty())
        }
    }
}
