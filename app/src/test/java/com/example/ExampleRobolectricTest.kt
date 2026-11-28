package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.audio.PercussionSynthesizer
import com.example.audio.WavFileCodec
import com.example.data.DefaultPatchesFactory
import com.example.model.BuiltInSounds
import com.example.model.TaalCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `app name matches Jeeva SPD-20X Pro`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Jeeva SPD-20X Pro", appName)
    }

    @Test
    fun `patch factory seeds all 500 patch slots with 8 pads each`() {
        val patches = DefaultPatchesFactory.buildAll500Entities()
        assertEquals(500, patches.size)
        assertEquals(1, patches.first().slotNumber)
        assertEquals(500, patches.last().slotNumber)
        patches.forEach { entity ->
            val pads = DefaultPatchesFactory.deserializePads(entity.padsJson)
            assertEquals(8, pads.size)
        }
    }

    @Test
    fun `built in percussion synthesizer and wav writer produce valid audio`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val tempWav = File(context.cacheDir, "test_tabla.wav")
        val pcm = PercussionSynthesizer.synthesize("tabla_na")
        assertTrue(pcm.isNotEmpty())
        WavFileCodec.writeWavFile(tempWav, pcm)
        assertTrue(tempWav.exists())
        assertEquals(44 + pcm.size * 2L, tempWav.length())
        val readBack = WavFileCodec.readWavFile(tempWav)
        assertEquals(pcm.size, readBack?.size)
        tempWav.delete()
    }

    @Test
    fun `taal catalog and built in sound catalog are populated`() {
        assertTrue(TaalCatalog.patterns.any { it.id == "kaharwa" })
        assertTrue(TaalCatalog.patterns.any { it.id == "dadra" })
        assertTrue(BuiltInSounds.all.size >= 30)
    }
}
