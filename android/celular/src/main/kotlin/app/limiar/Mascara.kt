package app.limiar

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.*
import android.bluetooth.le.*
import android.content.Context
import android.content.pm.PackageManager
import android.os.*
import java.util.UUID

interface Luzes { fun acende(brilho: Int, pulsos: Int): Boolean; fun apaga(); fun fecha() }

/**
 * Conversa com a caixinha da máscara de luz por Bluetooth. Os limites de segurança ficam na placa (mask/LimiarLight/light.h):
 * o app só pede. Reconecta sozinho se ela sumir e voltar.
 */
@SuppressLint("MissingPermission")
class Mascara(private val ctx: Context, private val endereco: String) : BluetoothGattCallback(), Luzes {
    companion object {
        val SERVICO: UUID = UUID.fromString("6c696d69-6172-4c75-7a00-000000000001")
        val PEDIDO: UUID = UUID.fromString("6c696d69-6172-4c75-7a00-000000000002")
        val ESTADO: UUID = UUID.fromString("6c696d69-6172-4c75-7a00-000000000003")
        private val AVISO: UUID = UUID.fromString("00002902-0000-1000-8000-00805f9b34fb")
        /** Para as telas. */
        @Volatile var pronta = false
        @Volatile var bloqueada = false

        val permissoes = if (Build.VERSION.SDK_INT >= 31) arrayOf(Manifest.permission.BLUETOOTH_SCAN, Manifest.permission.BLUETOOTH_CONNECT) else arrayOf(Manifest.permission.ACCESS_FINE_LOCATION)
        fun liberada(c: Context) = permissoes.all { c.checkSelfPermission(it) == PackageManager.PERMISSION_GRANTED }
        private fun radio(c: Context) = c.getSystemService(BluetoothManager::class.java)?.adapter
        fun radioLigado(c: Context) = radio(c)?.isEnabled == true
        fun situacao() = if (!pronta) tr("Máscara: procurando.", "Mask: searching.") else if (bloqueada) tr("Máscara: apagada pelo botão da caixa. Toque nele de novo para liberar.", "Mask: turned off by the box button. Press it again to unlock.") else tr("Máscara conectada.", "Mask connected.")

        /** Procura por até 12 s. Devolve o endereço da máscara com sinal mais forte, ou null. */
        fun procura(c: Context, f: (String?) -> Unit) {
            val s = radio(c)?.bluetoothLeScanner ?: return f(null)
            var melhor: ScanResult? = null
            val cb = object : ScanCallback() { override fun onScanResult(t: Int, r: ScanResult) { if (r.rssi > (melhor?.rssi ?: -200)) melhor = r } }
            val so = listOf(ScanFilter.Builder().setServiceUuid(ParcelUuid(SERVICO)).build())
            if (runCatching { s.startScan(so, ScanSettings.Builder().setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY).build(), cb) }.isFailure) return f(null)
            val mao = Handler(Looper.getMainLooper()); var passos = 0
            fun olha() { if (++passos >= 12 || melhor != null && passos >= 3) { runCatching { s.stopScan(cb) }; f(melhor?.device?.address) } else mao.postDelayed(::olha, 1000) }
            mao.postDelayed(::olha, 1000)
        }
    }

    private val mao = Handler(Looper.getMainLooper())
    @Volatile private var gatt: BluetoothGatt? = null
    @Volatile private var fechada = false

    private var primeira = true
    private var esperas = 0

    init { pronta = false; bloqueada = false; conecta(); mao.postDelayed(::ronda, 60_000) }
    /** Desligar e ligar o Bluetooth pode perder a conexão sem aviso: depois de 2 min sem máscara, recomeça. */
    private fun ronda() {
        if (fechada) return
        esperas = if (pronta) 0 else esperas + 1
        if (esperas >= 2) { esperas = 0; val g = gatt; gatt = null; runCatching { g?.disconnect(); g?.close() }; mao.removeCallbacksAndMessages(null); conecta() }
        mao.postDelayed(::ronda, 60_000)
    }
    private fun conecta() {
        if (fechada) return
        val r = radio(ctx)
        // Bluetooth desligado: tenta de novo a cada 20 s.
        if (r == null || !r.isEnabled || !liberada(ctx)) { mao.postDelayed(::conecta, 20_000); return }
        gatt = runCatching { r.getRemoteDevice(endereco).connectGatt(ctx, !primeira, this, BluetoothDevice.TRANSPORT_LE) }.getOrNull()
        primeira = false // a primeira tentativa é rápida; as outras esperam a máscara aparecer
        if (gatt == null) mao.postDelayed(::conecta, 20_000)
    }
    override fun onConnectionStateChange(g: BluetoothGatt, s: Int, novo: Int) {
        if (novo == BluetoothProfile.STATE_CONNECTED && s == BluetoothGatt.GATT_SUCCESS) { g.discoverServices(); return }
        pronta = false
        if (novo != BluetoothProfile.STATE_DISCONNECTED) return
        mao.post { runCatching { g.close() }; if (gatt === g) gatt = null; if (!fechada) mao.postDelayed(::conecta, 3000) }
    }
    @Suppress("DEPRECATION")
    override fun onServicesDiscovered(g: BluetoothGatt, s: Int) {
        val v = g.getService(SERVICO); if (s != BluetoothGatt.GATT_SUCCESS || v?.getCharacteristic(PEDIDO) == null) { g.disconnect(); return }
        v.getCharacteristic(ESTADO)?.let { e -> g.setCharacteristicNotification(e, true); e.getDescriptor(AVISO)?.let { d -> if (Build.VERSION.SDK_INT >= 33) g.writeDescriptor(d, BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE) else { d.value = BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE; g.writeDescriptor(d) } } }
        pronta = true
    }
    override fun onDescriptorWrite(g: BluetoothGatt, d: BluetoothGattDescriptor, s: Int) { g.getService(SERVICO)?.getCharacteristic(ESTADO)?.let(g::readCharacteristic) }
    private fun estado(v: ByteArray?) { if (v != null && v.size >= 2) bloqueada = v[1].toInt() == 2 }
    @Deprecated("Android 12 e anteriores") @Suppress("DEPRECATION") override fun onCharacteristicChanged(g: BluetoothGatt, c: BluetoothGattCharacteristic) = estado(c.value)
    override fun onCharacteristicChanged(g: BluetoothGatt, c: BluetoothGattCharacteristic, v: ByteArray) = estado(v)
    @Deprecated("Android 12 e anteriores") @Suppress("DEPRECATION") override fun onCharacteristicRead(g: BluetoothGatt, c: BluetoothGattCharacteristic, s: Int) = estado(c.value)
    override fun onCharacteristicRead(g: BluetoothGatt, c: BluetoothGattCharacteristic, v: ByteArray, s: Int) = estado(v)

    @Suppress("DEPRECATION")
    private fun manda(vararg b: Int): Boolean {
        val g = gatt ?: return false; val c = g.getService(SERVICO)?.getCharacteristic(PEDIDO) ?: return false; val v = ByteArray(b.size) { b[it].toByte() }
        return if (Build.VERSION.SDK_INT >= 33) g.writeCharacteristic(c, v, BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT) == BluetoothStatusCodes.SUCCESS
        else { c.writeType = BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT; c.value = v; g.writeCharacteristic(c) }
    }
    override fun acende(brilho: Int, pulsos: Int) = pronta && !bloqueada && manda(1, brilho, pulsos)
    override fun apaga() { if (pronta) manda(0) }
    override fun fecha() {
        fechada = true; pronta = false; mao.removeCallbacksAndMessages(null); val g = gatt; gatt = null
        // Desligar a conexão também apaga a luz na placa.
        runCatching { g?.disconnect(); g?.close() }
    }
}
