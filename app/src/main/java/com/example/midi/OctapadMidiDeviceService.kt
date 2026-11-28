package com.example.midi

import android.media.midi.MidiDeviceService
import android.media.midi.MidiReceiver
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

/**
 * Exposes Jeeva SPD-20X Pro as an Android MIDI device service so connected DAWs,
 * USB-MIDI bridges, or local synthesizer apps can receive pad Note On/Off output.
 */
class OctapadMidiDeviceService : MidiDeviceService() {

    private val inputReceiver = object : MidiReceiver() {
        override fun onSend(msg: ByteArray, offset: Int, count: Int, timestamp: Long) {
            if (count >= 3) {
                val status = msg[offset].toInt() and 0xF0
                val data1 = msg[offset + 1].toInt() and 0x7F
                val data2 = msg[offset + 2].toInt() and 0x7F
                if (status == 0x90 && data2 > 0) {
                    _incomingMidiNotes.tryEmit(data1 to data2)
                }
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        activeService = this
    }

    override fun onDestroy() {
        if (activeService === this) {
            activeService = null
        }
        super.onDestroy()
    }

    override fun onGetInputPortReceivers(): Array<MidiReceiver> {
        return arrayOf(inputReceiver)
    }

    fun sendToOutputPort(data: ByteArray) {
        val receivers = outputPortReceivers
        if (receivers.isNotEmpty()) {
            runCatching {
                receivers[0].send(data, 0, data.size)
            }
        }
    }

    companion object {
        @Volatile
        var activeService: OctapadMidiDeviceService? = null
            private set

        private val _incomingMidiNotes = MutableSharedFlow<Pair<Int, Int>>(extraBufferCapacity = 32)
        val incomingMidiNotes: SharedFlow<Pair<Int, Int>> = _incomingMidiNotes.asSharedFlow()
    }
}
