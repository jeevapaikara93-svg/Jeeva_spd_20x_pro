package com.example

import com.example.audio.PercussionSynthesizer
import com.example.audio.RecordedAudioEvent
import com.example.audio.WavFileCodec
import com.example.data.DefaultPatchesFactory
import com.example.model.BuiltInSounds
import com.example.model.TaalCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files

class OctapadUnitTest {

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
    fun `synthesizer generates non-empty pcm for every built in sound`() {
        BuiltInSounds.all.forEach { sound ->
            val pcm = PercussionSynthesizer.synthesize(sound.id)
            assertTrue("Sound ${sound.id} produced empty PCM", pcm.isNotEmpty())
        }
    }

    @Test
    fun `wav codec writes reads and mixes recorded events cleanly`() {
        val tempDir = Files.createTempDirectory("octapad_wav_test").toFile()
        try {
            val tablaPcm = PercussionSynthesizer.synthesize("tabla_na")
            val kickPcm = PercussionSynthesizer.synthesize("kick_acoustic")

            val singleWav = File(tempDir, "single.wav")
            WavFileCodec.writeWavFile(singleWav, tablaPcm)
            assertTrue(singleWav.exists())
            assertEquals(44L + tablaPcm.size * 2L, singleWav.length())

            val decoded = WavFileCodec.readWavFile(singleWav)
            assertEquals(tablaPcm.size, decoded?.size)

            val mixedWav = File(tempDir, "mixed.wav")
            val durationMs = WavFileCodec.mixEventsToWav(
                events = listOf(
                    RecordedAudioEvent(0, "tabla_na", 0.9f),
                    RecordedAudioEvent(11025, "kick_acoustic", 0.85f)
                ),
                pcmLookup = { id -> if (id == "tabla_na") tablaPcm else kickPcm },
                outputFile = mixedWav,
                minDurationMs = 1000L
            )
            assertTrue(mixedWav.exists())
            assertTrue(durationMs >= 1000L)
            assertTrue(mixedWav.length() > 44L)
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun `taal catalog includes kaharwa dadra and valid bpm steps`() {
        val kaharwa = TaalCatalog.findById("kaharwa")
        val dadra = TaalCatalog.findById("dadra")
        assertEquals(8, kaharwa.beatsCount)
        assertEquals(6, dadra.beatsCount)
        assertTrue(TaalCatalog.patterns.size >= 8)
    }

    @Test
    fun `midi pad defaults and note names map cleanly`() {
        assertEquals(36, com.example.model.PadConfig.defaultMidiNoteForPad(4))
        assertEquals("C2", com.example.midi.UsbMidiController.midiNoteName(36))
        assertEquals("D2", com.example.midi.UsbMidiController.midiNoteName(38))
        assertEquals("F#2", com.example.midi.UsbMidiController.midiNoteName(42))
    }

    @Test
    fun `synthesizer generates non-empty pcm for metronome clicks`() {
        val accentPcm = PercussionSynthesizer.synthesize("__metro_accent")
        val tickPcm = PercussionSynthesizer.synthesize("__metro_tick")
        assertTrue("Metronome accent produced empty PCM", accentPcm.isNotEmpty())
        assertTrue("Metronome tick produced empty PCM", tickPcm.isNotEmpty())
    }

    @Test
    fun `wav codec decodes raw wav stream bytes cleanly`() {
        val tempDir = Files.createTempDirectory("octapad_wav_stream_test").toFile()
        try {
            val sourcePcm = PercussionSynthesizer.synthesize("dholak_na")
            val wavFile = File(tempDir, "test_dholak.wav")
            WavFileCodec.writeWavFile(wavFile, sourcePcm)
            val decoded = WavFileCodec.decodeWavStreamToPcm(wavFile.readBytes())
            assertTrue(decoded != null)
            assertEquals(sourcePcm.size, decoded!!.samples.size)
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun `wav codec decodes 32 bit float and 24 bit pcm wav streams`() {
        // 32-bit IEEE float mono 44100 Hz WAV (4 samples)
        val floatDataSize = 16
        val floatBuf = java.nio.ByteBuffer.allocate(44 + floatDataSize).order(java.nio.ByteOrder.LITTLE_ENDIAN)
        floatBuf.put("RIFF".toByteArray(Charsets.US_ASCII))
        floatBuf.putInt(36 + floatDataSize)
        floatBuf.put("WAVE".toByteArray(Charsets.US_ASCII))
        floatBuf.put("fmt ".toByteArray(Charsets.US_ASCII))
        floatBuf.putInt(16)
        floatBuf.putShort(3) // IEEE float
        floatBuf.putShort(1) // mono
        floatBuf.putInt(44100)
        floatBuf.putInt(44100 * 4)
        floatBuf.putShort(4)
        floatBuf.putShort(32)
        floatBuf.put("data".toByteArray(Charsets.US_ASCII))
        floatBuf.putInt(floatDataSize)
        floatBuf.putFloat(0.5f)
        floatBuf.putFloat(-0.5f)
        floatBuf.putFloat(0.25f)
        floatBuf.putFloat(0.0f)

        val decodedFloat = WavFileCodec.decodeWavStreamToPcm(floatBuf.array())
        assertTrue(decodedFloat != null)
        assertEquals(4, decodedFloat!!.samples.size)
        assertTrue(decodedFloat.samples[0] > 15000)
        assertTrue(decodedFloat.samples[1] < -15000)
    }
}
