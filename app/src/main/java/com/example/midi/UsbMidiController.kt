package com.example.midi

import android.content.Context
import android.content.pm.PackageManager
import android.media.midi.MidiDevice
import android.media.midi.MidiDeviceInfo
import android.media.midi.MidiInputPort
import android.media.midi.MidiManager
import android.media.midi.MidiOutputPort
import android.media.midi.MidiReceiver
import android.os.Build
import android.os.Handler
import android.os.Looper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.concurrent.Executors

data class MidiTargetDevice(
    val id: Int,
    val name: String,
    val manufacturer: String,
    val type: Int,
    val inputPortCount: Int,
    val outputPortCount: Int = 0,
    val isUsb: Boolean,
    val info: MidiDeviceInfo
) {
    val typeLabel: String
        get() = when (type) {
            MidiDeviceInfo.TYPE_USB -> "USB MIDI"
            MidiDeviceInfo.TYPE_BLUETOOTH -> "BLE MIDI"
            MidiDeviceInfo.TYPE_VIRTUAL -> "VIRTUAL MIDI"
            else -> "MIDI"
        }
}

data class MidiControllerState(
    val isMidiSupported: Boolean = false,
    val availableDevices: List<MidiTargetDevice> = emptyList(),
    val connectedDeviceId: Int? = null,
    val connectedDeviceName: String? = null,
    val isConnecting: Boolean = false,
    val lastTxSummary: String = "Ready",
    val txPulseCounter: Long = 0L,
    val connectionError: String? = null
)

class UsbMidiController(private val context: Context) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val mainHandler = Handler(Looper.getMainLooper())
    private val callbackExecutor = Executors.newSingleThreadExecutor()

    private val isMidiFeatureAvailable: Boolean =
        context.packageManager.hasSystemFeature(PackageManager.FEATURE_MIDI)

    private val midiManager: MidiManager? = if (isMidiFeatureAvailable) {
        context.getSystemService(Context.MIDI_SERVICE) as? MidiManager
    } else {
        null
    }

    private var openMidiDevice: MidiDevice? = null
    @Volatile
    private var openInputPort: MidiInputPort? = null
    @Volatile
    private var openOutputPort: MidiOutputPort? = null

    private val _incomingMidiNotes = MutableSharedFlow<Pair<Int, Int>>(extraBufferCapacity = 32)
    val incomingMidiNotes: SharedFlow<Pair<Int, Int>> = _incomingMidiNotes.asSharedFlow()

    private val incomingReceiver = object : MidiReceiver() {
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

    private val _state = MutableStateFlow(
        MidiControllerState(isMidiSupported = midiManager != null)
    )
    val state: StateFlow<MidiControllerState> = _state.asStateFlow()

    private val deviceCallback = object : MidiManager.DeviceCallback() {
        override fun onDeviceAdded(device: MidiDeviceInfo) {
            refreshDevices()
            val mapped = mapDevice(device)
            if (mapped != null && mapped.isUsb && _state.value.connectedDeviceId == null) {
                connectToDevice(mapped)
            }
        }

        override fun onDeviceRemoved(device: MidiDeviceInfo) {
            if (_state.value.connectedDeviceId == device.id) {
                disconnectCurrentDevice()
            }
            refreshDevices()
        }
    }

    init {
        registerCallbacks()
        refreshDevices()
        autoConnectFirstUsbIfPresent()
    }

    private fun registerCallbacks() {
        val manager = midiManager ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            manager.registerDeviceCallback(
                MidiManager.TRANSPORT_MIDI_BYTE_STREAM,
                callbackExecutor,
                deviceCallback
            )
        } else {
            @Suppress("DEPRECATION")
            manager.registerDeviceCallback(deviceCallback, mainHandler)
        }
    }

    fun refreshDevices() {
        val manager = midiManager ?: return
        val rawDevices: Collection<MidiDeviceInfo> =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                manager.getDevicesForTransport(MidiManager.TRANSPORT_MIDI_BYTE_STREAM)
            } else {
                @Suppress("DEPRECATION")
                manager.devices.toList()
            }

        val mapped = rawDevices.mapNotNull { mapDevice(it) }
            .sortedWith(compareByDescending<MidiTargetDevice> { it.isUsb }.thenBy { it.name })

        _state.value = _state.value.copy(
            isMidiSupported = true,
            availableDevices = mapped
        )
    }

    private fun mapDevice(info: MidiDeviceInfo): MidiTargetDevice? {
        if (info.inputPortCount <= 0 && info.outputPortCount <= 0) return null
        val props = info.properties
        val manufacturer = props.getString(MidiDeviceInfo.PROPERTY_MANUFACTURER).orEmpty().trim()
        val product = props.getString(MidiDeviceInfo.PROPERTY_PRODUCT).orEmpty().trim()
        val rawName = props.getString(MidiDeviceInfo.PROPERTY_NAME).orEmpty().trim()

        // Exclude our own virtual service to prevent MIDI feedback loop
        if (product == "SPD-20X Pro" && manufacturer == "Jeeva Audio") {
            return null
        }

        val displayName = when {
            rawName.isNotEmpty() -> rawName
            product.isNotEmpty() && manufacturer.isNotEmpty() -> "$manufacturer $product"
            product.isNotEmpty() -> product
            manufacturer.isNotEmpty() -> "$manufacturer MIDI"
            info.type == MidiDeviceInfo.TYPE_USB -> "USB MIDI Device #${info.id}"
            else -> "MIDI Device #${info.id}"
        }

        return MidiTargetDevice(
            id = info.id,
            name = displayName,
            manufacturer = manufacturer.ifEmpty { "External MIDI" },
            type = info.type,
            inputPortCount = info.inputPortCount,
            outputPortCount = info.outputPortCount,
            isUsb = info.type == MidiDeviceInfo.TYPE_USB,
            info = info
        )
    }

    private fun autoConnectFirstUsbIfPresent() {
        val firstUsb = _state.value.availableDevices.firstOrNull { it.isUsb }
        if (firstUsb != null) {
            connectToDevice(firstUsb)
        }
    }

    fun connectToDevice(target: MidiTargetDevice) {
        val manager = midiManager ?: return
        disconnectCurrentDevice()
        _state.value = _state.value.copy(
            isConnecting = true,
            connectionError = null
        )

        manager.openDevice(target.info, { device ->
            if (device == null) {
                _state.value = _state.value.copy(
                    isConnecting = false,
                    connectionError = "Could not open ${target.name}"
                )
                return@openDevice
            }

            // On Android MIDI, target device's InputPort receives MIDI sent by our controller,
            // and OutputPort sends MIDI notes from an external controller/keyboard into our app.
            val inPort = if (target.inputPortCount > 0) device.openInputPort(0) else null
            val outPort = if (target.outputPortCount > 0) {
                device.openOutputPort(0)?.also { it.connect(incomingReceiver) }
            } else null

            if (inPort == null && outPort == null) {
                runCatching { device.close() }
                _state.value = _state.value.copy(
                    isConnecting = false,
                    connectionError = "${target.name} MIDI ports busy"
                )
                return@openDevice
            }

            openMidiDevice = device
            openInputPort = inPort
            openOutputPort = outPort
            _state.value = _state.value.copy(
                connectedDeviceId = target.id,
                connectedDeviceName = target.name,
                isConnecting = false,
                connectionError = null,
                lastTxSummary = "Connected: ${target.name}"
            )
        }, mainHandler)
    }

    fun disconnectCurrentDevice() {
        runCatching { openOutputPort?.disconnect(incomingReceiver) }
        runCatching { openOutputPort?.close() }
        runCatching { openInputPort?.close() }
        runCatching { openMidiDevice?.close() }
        openOutputPort = null
        openInputPort = null
        openMidiDevice = null
        _state.value = _state.value.copy(
            connectedDeviceId = null,
            connectedDeviceName = null,
            isConnecting = false
        )
    }

    fun sendNoteOnAndScheduledOff(
        channel: Int,
        note: Int,
        velocity: Int,
        gateDurationMs: Long = 120L
    ) {
        val ch = (channel.coerceIn(1, 16) - 1) and 0x0F
        val n = note.coerceIn(0, 127)
        val vel = velocity.coerceIn(1, 127)

        val noteOn = byteArrayOf(
            (0x90 or ch).toByte(),
            n.toByte(),
            vel.toByte()
        )
        sendRawMidi(noteOn)

        _state.value = _state.value.copy(
            lastTxSummary = "CH $channel • Note $n (${midiNoteName(n)}) • Vel $vel",
            txPulseCounter = _state.value.txPulseCounter + 1L
        )

        scope.launch {
            delay(gateDurationMs)
            val noteOff = byteArrayOf(
                (0x80 or ch).toByte(),
                n.toByte(),
                0.toByte()
            )
            sendRawMidi(noteOff)
        }
    }

    fun sendProgramChange(channel: Int, program: Int) {
        val ch = (channel.coerceIn(1, 16) - 1) and 0x0F
        val prog = program.coerceIn(0, 127)
        val bytes = byteArrayOf((0xC0 or ch).toByte(), prog.toByte())
        sendRawMidi(bytes)
        _state.value = _state.value.copy(
            lastTxSummary = "CH $channel • Program ${prog + 1}",
            txPulseCounter = _state.value.txPulseCounter + 1L
        )
    }

    fun sendAllNotesOff(channel: Int) {
        val ch = (channel.coerceIn(1, 16) - 1) and 0x0F
        // CC 123: All Notes Off
        val cc123 = byteArrayOf((0xB0 or ch).toByte(), 123.toByte(), 0.toByte())
        sendRawMidi(cc123)
        _state.value = _state.value.copy(
            lastTxSummary = "CH $channel • All Notes Off",
            txPulseCounter = _state.value.txPulseCounter + 1L
        )
    }

    private fun sendRawMidi(bytes: ByteArray) {
        openInputPort?.let { port ->
            runCatching {
                port.send(bytes, 0, bytes.size)
            }
        }
        OctapadMidiDeviceService.activeService?.sendToOutputPort(bytes)
    }

    fun release() {
        val manager = midiManager
        if (manager != null) {
            runCatching {
                manager.unregisterDeviceCallback(deviceCallback)
            }
        }
        disconnectCurrentDevice()
        callbackExecutor.shutdownNow()
    }

    companion object {
        private val NOTE_NAMES = arrayOf(
            "C", "C#", "D", "D#", "E", "F", "F#", "G", "G#", "A", "A#", "B"
        )

        fun midiNoteName(note: Int): String {
            val n = note.coerceIn(0, 127)
            val octave = (n / 12) - 1
            val name = NOTE_NAMES[n % 12]
            return "$name$octave"
        }
    }
}
