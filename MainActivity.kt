package com.nexus.systemconsole

import android.Manifest
import android.content.Context
import android.app.Activity
import android.provider.Settings
import android.net.wifi.WifiManager
import android.net.TrafficStats
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import android.util.Base64
import com.google.android.gms.mlkit.codescanner.GmsBarcodeScanning
import android.content.Intent
import android.bluetooth.BluetoothManager
import android.os.Build
import android.net.Uri
import android.graphics.Bitmap
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter
import android.content.pm.PackageManager
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.LinkProperties
import android.net.LinkAddress
import java.net.Inet4Address
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Socket
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import android.os.BatteryManager
import android.os.Bundle
import android.os.StatFs
import androidx.activity.ComponentActivity
import androidx.fragment.app.FragmentActivity
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import java.util.concurrent.Executor
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.setContent
import androidx.compose.foundation.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import androidx.core.content.ContextCompat
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning

private val Bg = Color(0xFF080910)
private val Panel = Color(0xFF121522)
private val Violet = Color(0xFFAA70FF)
private val Ruby = Color(0xFFFF3D70)
private val Cyan = Color(0xFF55E7F2)
private val Muted = Color(0xFF8990A8)

class MainActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { NexusApp(this) }
    }
}

@Composable
private fun NexusApp(context: Context) {
    var page by remember { mutableStateOf("CORE") }
    val hudPrefs = remember { context.getSharedPreferences("nexus_hud", Context.MODE_PRIVATE) }
    var accentColor by remember { mutableStateOf(when (hudPrefs.getString("accent", "VIOLET")) { "RUBY" -> Ruby; "CYAN" -> Cyan; else -> Violet }) }
    var tick by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var booting by remember { mutableStateOf(true) }
    LaunchedEffect(Unit) { delay(2200); booting = false; while (true) { tick = System.currentTimeMillis(); delay(1000) } }
    MaterialTheme(colorScheme = darkColorScheme(background = Bg, surface = Panel, primary = accentColor)) {
        Column(Modifier.fillMaxSize().background(Bg).statusBarsPadding().navigationBarsPadding().padding(horizontal = 18.dp)) {
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text("NEXUS", color = Color.White, fontSize = 27.sp, fontWeight = FontWeight.Black, letterSpacing = 4.sp)
                    Text("SYSTEM CONSOLE  //  ${if (page == "CORE") "ONLINE" else page}", color = Cyan, fontSize = 9.sp, letterSpacing = 2.sp)
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date(tick)), color = Color.White, fontFamily = FontFamily.Monospace, fontSize = 18.sp)
                    Text(SimpleDateFormat("EEE, dd MMM", Locale.getDefault()).format(Date(tick)).uppercase(), color = Muted, fontSize = 9.sp)
                }
            }
            Spacer(Modifier.height(18.dp))
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("CORE", "RECON", "TOOLS", "EXTRAS", "SYSTEMS", "VAULT", "TERMINAL", "CONFIG").forEach { tab ->
                    val selected = page == tab
                    Box(Modifier.border(1.dp, if (selected) accentColor else Color(0xFF292D3D), RoundedCornerShape(8.dp)).background(if (selected) Violet.copy(.16f) else Panel, RoundedCornerShape(8.dp)).clickable { page = tab }.padding(horizontal = 15.dp, vertical = 10.dp)) {
                        Text(tab, color = if (selected) accentColor else Muted, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
                    }
                }
            }
            Spacer(Modifier.height(18.dp))
            when (page) {
                "CORE" -> CoreScreen(context, tick)
                "RECON" -> ReconScreen(context)
                "TOOLS" -> ToolsScreen(context)
                "EXTRAS" -> ExtrasScreen(context)
                "SYSTEMS" -> SystemsScreen(context, tick)
                "VAULT" -> VaultScreen(context)
                "TERMINAL" -> TerminalScreen()
                else -> ConfigScreen { accentColor = it }
            }
            Spacer(Modifier.height(12.dp))
            Text("NEXUS OS // LOCAL DEVICE INTERFACE // v1.3.0", color = Color(0xFF555B70), fontSize = 8.sp, letterSpacing = 1.sp, modifier = Modifier.padding(bottom = 8.dp))
        }
        if (booting) BootOverlay()
    }
}

@Composable
private fun BootOverlay() {
    Box(Modifier.fillMaxSize().background(Color(0xFF05050B)), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("NEXUS", color = Color.White, fontSize = 34.sp, fontWeight = FontWeight.Black, letterSpacing = 8.sp)
            Text("SYSTEM INITIALIZATION", color = Cyan, fontSize = 10.sp, letterSpacing = 3.sp)
            LinearProgressIndicator(modifier = Modifier.width(220.dp), color = Violet, trackColor = Panel)
            Text("LOADING LOCAL MODULES // 1.3.0", color = Muted, fontSize = 8.sp, fontFamily = FontFamily.Monospace)
        }
    }
}

@Composable
private fun CoreScreen(context: Context, tick: Long) {
    val battery = remember(tick / 15000) {
        val intent = context.registerReceiver(null, android.content.IntentFilter(android.content.Intent.ACTION_BATTERY_CHANGED))
        val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        if (level >= 0) level * 100 / scale.coerceAtLeast(1) else -1
    }
    val stat = remember { StatFs(android.os.Environment.getDataDirectory().path) }
    val total = stat.totalBytes / (1024.0 * 1024 * 1024)
    val free = stat.availableBytes / (1024.0 * 1024 * 1024)
    val conn = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
    val caps = conn.getNetworkCapabilities(conn.activeNetwork)
    val network = when { caps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true -> "WI-FI"; caps?.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) == true -> "CELLULAR"; else -> "OFFLINE / UNKNOWN" }
    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(bottom = 12.dp)) {
        item { PanelCard("SYSTEM OVERVIEW", "DEVICE STATUS") {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column { Text("ALL SYSTEMS", color = Muted, fontSize = 10.sp, letterSpacing = 2.sp); Text("NOMINAL", color = Cyan, fontSize = 25.sp, fontWeight = FontWeight.Bold) }
                Text("◈", color = Violet, fontSize = 48.sp)
            }
            Text("Local diagnostics active. No root access required.", color = Muted, fontSize = 11.sp)
        } }
        item { Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            MetricCard("POWER", if (battery >= 0) "$battery%" else "N/A", "BATTERY LEVEL", Violet, Modifier.weight(1f))
            MetricCard("NETWORK", network, "ACTIVE LINK", Cyan, Modifier.weight(1f))
        } }
        item { PanelCard("STORAGE MATRIX", "INTERNAL SHARED STORAGE") {
            val used = (total - free).coerceAtLeast(0.0)
            Text("${"%.1f".format(Locale.US, used)} GB  /  ${"%.1f".format(Locale.US, total)} GB", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            LinearProgressIndicator(progress = { if (total > 0) (used / total).toFloat().coerceIn(0f, 1f) else 0f }, modifier = Modifier.fillMaxWidth().height(7.dp), color = Ruby, trackColor = Color(0xFF292D3D))
            Text("${"%.1f".format(Locale.US, free)} GB AVAILABLE", color = Muted, fontSize = 10.sp)
        } }
        item { PanelCard("QUICK READOUT", "RUNTIME") {
            InfoLine("ANDROID RELEASE", android.os.Build.VERSION.RELEASE ?: "Unknown")
            InfoLine("API LEVEL", android.os.Build.VERSION.SDK_INT.toString())
            InfoLine("MANUFACTURER", android.os.Build.MANUFACTURER.uppercase())
            InfoLine("MODEL", android.os.Build.MODEL)
        } }
    }
}


@Composable
private fun ReconScreen(context: Context) {
    val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
    val link = remember { cm.getLinkProperties(cm.activeNetwork) }
    val ipv4 = link?.linkAddresses?.mapNotNull { it.address as? Inet4Address }?.firstOrNull()
    val localIp = ipv4?.hostAddress ?: "Unavailable"
    val prefix = link?.linkAddresses?.firstOrNull { it.address is Inet4Address }?.prefixLength
    val gateway = link?.routes?.firstOrNull { it.isDefaultRoute }?.gateway?.hostAddress ?: "Unavailable"
    val dns = link?.dnsServers?.joinToString { it.hostAddress ?: "?" } ?: "Unavailable"
    var running by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf<List<String>>(emptyList()) }
    var status by remember { mutableStateOf("READY // SCAN ONLY YOUR OWN OR AUTHORIZED WI-FI") }
    var host by remember { mutableStateOf("") }
    var lookup by remember { mutableStateOf("") }
    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(bottom = 12.dp)) {
        item { PanelCard("LOCAL NETWORK RECON", "PASSIVE LINK DETAILS") {
            InfoLine("LOCAL IPv4", localIp)
            InfoLine("GATEWAY", gateway)
            InfoLine("SUBNET PREFIX", prefix?.toString() ?: "Unavailable")
            InfoLine("DNS RESOLVERS", dns)
            Text("Android may limit network details depending on OS version and permissions.", color = Muted, fontSize = 10.sp)
        } }
        item { PanelCard("LAN DEVICE DISCOVERY", "LIMITED CONNECTIVITY CHECK") {
            Text("Checks common service ports on your current private /24 network. This does not exploit, log in to, or modify devices. Only scan networks you own or have permission to assess.", color = Muted, fontSize = 11.sp, lineHeight = 17.sp)
            Button(enabled = !running && ipv4 != null && prefix != null, onClick = {
                running = true; result = emptyList(); status = "SCANNING PRIVATE LAN…"
            }, colors = ButtonDefaults.buttonColors(containerColor = Violet)) { Text(if (running) "SCANNING…" else "START AUTHORIZED SCAN") }
            LaunchedEffect(running) {
                if (running) {
                    val found = withContext(Dispatchers.IO) {
                        val out = mutableListOf<String>()
                        val bytes = ipv4!!.address
                        if (prefix != 24) { out.add("Safety limit: automatic discovery supports IPv4 /24 networks only.") }
                        else {
                            val base = bytes.copyOf(); val ports = listOf(80, 443, 554, 8080)
                            for (i in 1..254) {
                                val addr = InetAddress.getByAddress(byteArrayOf(base[0], base[1], base[2], i.toByte()))
                                if (addr.hostAddress == localIp || addr.hostAddress == gateway) continue
                                val open = ports.filter { port ->
                                    try { Socket().use { it.connect(InetSocketAddress(addr, port), 120); true } } catch (_: Exception) { false }
                                }
                                if (open.isNotEmpty()) out.add("${addr.hostAddress}  // RESPONDS: ${open.joinToString()}")
                            }
                        }
                        out
                    }
                    result = found; status = "SCAN COMPLETE // ${found.size} RESPONDING ENTRIES"; running = false
                }
            }
            Text(status, color = Cyan, fontSize = 10.sp)
            result.forEach { Text(it, color = Color.White, fontSize = 10.sp, fontFamily = FontFamily.Monospace) }
            if (result.isEmpty() && !running) Text("No scan results yet. Devices that block these checks may not appear.", color = Muted, fontSize = 10.sp)
        } }
        item { PanelCard("DNS LOOKUP", "RESOLVE A HOSTNAME") {
            BasicTextField(value = host, onValueChange = { host = it }, singleLine = true, textStyle = androidx.compose.ui.text.TextStyle(color = Color.White, fontSize = 14.sp, fontFamily = FontFamily.Monospace), modifier = Modifier.fillMaxWidth().background(Bg, RoundedCornerShape(8.dp)).padding(12.dp), decorationBox = { inner -> if (host.isEmpty()) Text("example.com", color = Muted); inner() })
            Button(onClick = { lookup = "Resolving…"; /* lookup runs on IO below */ }, enabled = host.isNotBlank()) { Text("RESOLVE") }
            LaunchedEffect(lookup) {
                if (lookup == "Resolving…") lookup = withContext(Dispatchers.IO) { try { InetAddress.getAllByName(host.trim()).joinToString("\n") { it.hostAddress ?: "Unknown" } } catch (e: Exception) { "Lookup failed: ${e.message ?: "unknown host"}" } }
            }
            if (lookup.isNotBlank()) Text(lookup, color = Cyan, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
        } }
    }
}

@Composable
private fun ToolsScreen(context: Context) {
    var torch by remember { mutableStateOf(false) }
    var seconds by remember { mutableIntStateOf(30) }
    var running by remember { mutableStateOf(false) }
    var remaining by remember { mutableIntStateOf(30) }
    var amount by remember { mutableStateOf("1") }
    var unit by remember { mutableStateOf("KM → MI") }
    val cameraManager = remember { context.getSystemService(Context.CAMERA_SERVICE) as CameraManager }
    val cameraId = remember { cameraManager.cameraIdList.firstOrNull { cameraManager.getCameraCharacteristics(it).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true } }
    var cameraPermission by remember { mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { cameraPermission = it }
    LaunchedEffect(running) { while (running && remaining > 0) { delay(1000); remaining-- }; if (remaining == 0) running = false }
    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(bottom = 12.dp)) {
        item { PanelCard("FIELD TOOLS", "HARDWARE / UTILITIES") {
            Text("FLASHLIGHT", color = Muted, fontSize = 10.sp, letterSpacing = 1.sp)
            Button(onClick = {
                if (!cameraPermission) permission.launch(Manifest.permission.CAMERA)
                else try { cameraId?.let { cameraManager.setTorchMode(it, !torch); torch = !torch } } catch (_: Exception) { }
            }, colors = ButtonDefaults.buttonColors(containerColor = if (torch) Ruby else Violet)) { Text(if (torch) "DISABLE TORCH" else "ENABLE TORCH") }
            Text(if (cameraId == null) "No flash hardware detected" else "Camera permission required for torch control", color = Muted, fontSize = 10.sp)
        } }
        item { PanelCard("COUNTDOWN", "LOCAL TIMER") {
            Text("$remaining SEC", color = Cyan, fontSize = 32.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
            Slider(value = seconds.toFloat(), onValueChange = { seconds = it.toInt(); if (!running) remaining = seconds }, valueRange = 5f..300f)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { if (running) running = false else { if (remaining == 0) remaining = seconds; running = true } }) { Text(if (running) "PAUSE" else "START") }
                OutlinedButton(onClick = { running = false; remaining = seconds }) { Text("RESET") }
            }
        } }
        item { PanelCard("UNIT CONVERTER", "QUICK CALCULATION") {
            BasicTextField(value = amount, onValueChange = { amount = it }, singleLine = true, textStyle = androidx.compose.ui.text.TextStyle(color = Color.White, fontSize = 20.sp, fontFamily = FontFamily.Monospace), modifier = Modifier.fillMaxWidth().background(Bg, RoundedCornerShape(8.dp)).padding(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("KM → MI", "MI → KM", "°C → °F", "°F → °C", "KG → LB", "LB → KG").forEach { v ->
                    Box(Modifier.border(1.dp, if (unit == v) Violet else Muted, RoundedCornerShape(6.dp)).clickable { unit = v }.padding(7.dp)) { Text(v, color = if (unit == v) Violet else Muted, fontSize = 9.sp) }
                }
            }
            val n = amount.toDoubleOrNull()
            val result = if (n == null) "Enter a number" else when (unit) { "KM → MI" -> n * .621371; "MI → KM" -> n * 1.60934; "°C → °F" -> n * 9 / 5 + 32; "°F → °C" -> (n - 32) * 5 / 9; "KG → LB" -> n * 2.20462; else -> n / 2.20462 }
            Text("RESULT  //  ${if (result is Double) "%.4f".format(Locale.US, result) else result}", color = Cyan, fontSize = 14.sp, fontWeight = FontWeight.Bold)
        } }
    }
}

@Composable
private fun ExtrasScreen(context: Context) {
    var qrText by remember { mutableStateOf("https://openai.com") }
    var qrBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var selectedFile by remember { mutableStateOf("No file selected") }
    var speedStatus by remember { mutableStateOf("READY // RUN A USER-INITIATED TEST") }
    var testing by remember { mutableStateOf(false) }
    var speedResult by remember { mutableStateOf("—") }
    var bluetoothStatus by remember { mutableStateOf("Tap refresh to inspect paired devices") }
    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            selectedFile = uri.lastPathSegment ?: uri.toString()
            try { context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) } catch (_: Exception) { }
        }
    }
    val btPermission = if (Build.VERSION.SDK_INT >= 31) Manifest.permission.BLUETOOTH_CONNECT else Manifest.permission.ACCESS_FINE_LOCATION
    var btGranted by remember { mutableStateOf(Build.VERSION.SDK_INT < 31 || ContextCompat.checkSelfPermission(context, btPermission) == PackageManager.PERMISSION_GRANTED) }
    val btLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { btGranted = it }
    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(bottom = 12.dp)) {
        item { PanelCard("QR FORGE", "GENERATE A QR CODE ON DEVICE") {
            BasicTextField(value = qrText, onValueChange = { qrText = it }, singleLine = false, textStyle = androidx.compose.ui.text.TextStyle(color = Color.White, fontSize = 13.sp, fontFamily = FontFamily.Monospace), modifier = Modifier.fillMaxWidth().background(Bg, RoundedCornerShape(8.dp)).padding(12.dp), decorationBox = { inner -> if (qrText.isEmpty()) Text("Enter text or a URL", color = Muted); inner() })
            Button(enabled = qrText.isNotBlank(), onClick = { qrBitmap = try { val matrix = QRCodeWriter().encode(qrText, BarcodeFormat.QR_CODE, 640, 640); Bitmap.createBitmap(640, 640, Bitmap.Config.ARGB_8888).also { bmp -> for (x in 0 until 640) for (y in 0 until 640) bmp.setPixel(x, y, if (matrix[x, y]) android.graphics.Color.BLACK else android.graphics.Color.WHITE) } } catch (_: Exception) { null } }) { Text("GENERATE QR") }
            qrBitmap?.let { Image(bitmap = it.asImageBitmap(), contentDescription = "Generated QR code", modifier = Modifier.size(210.dp).align(Alignment.CenterHorizontally)) }
            Text("Generated locally. Screenshot to save or share.", color = Muted, fontSize = 10.sp)
        } }
        item { PanelCard("FILE PORTAL", "ANDROID DOCUMENT PICKER") {
            Text("Open a file using Android's system picker. NEXUS only receives access to the item you select.", color = Muted, fontSize = 11.sp)
            Button(onClick = { filePicker.launch(arrayOf("*/*")) }) { Text("SELECT FILE") }
            Text(selectedFile, color = Cyan, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
        } }
        item { PanelCard("LINK THROUGHPUT", "OPTIONAL PUBLIC TEST ENDPOINT") {
            Text("Downloads a 1 MB test payload from Cloudflare to estimate download throughput. This uses mobile data if Wi-Fi is unavailable.", color = Muted, fontSize = 11.sp, lineHeight = 17.sp)
            Button(enabled = !testing, onClick = { testing = true; speedStatus = "TEST RUNNING…"; speedResult = "—" }) { Text(if (testing) "TESTING…" else "RUN SPEED TEST") }
            LaunchedEffect(testing) { if (testing) { val mbps = withContext(Dispatchers.IO) { try { val start = System.nanoTime(); val url = java.net.URL("https://speed.cloudflare.com/__down?bytes=1000000"); val conn = url.openConnection() as java.net.HttpURLConnection; conn.connectTimeout = 8000; conn.readTimeout = 15000; conn.setRequestProperty("Cache-Control", "no-cache"); val count = conn.inputStream.use { input -> val buffer = ByteArray(8192); var total = 0L; while (true) { val n = input.read(buffer); if (n < 0) break; total += n }; total }; conn.disconnect(); val sec = ((System.nanoTime() - start) / 1e9).coerceAtLeast(.001); count * 8.0 / sec / 1_000_000.0 } catch (_: Exception) { -1.0 } }; speedResult = if (mbps >= 0) "%.2f Mbps".format(Locale.US, mbps) else "Test failed // check connection"; speedStatus = "TEST COMPLETE"; testing = false } }
            Text(speedStatus, color = Cyan, fontSize = 10.sp)
            Text(speedResult, color = Color.White, fontSize = 23.sp, fontWeight = FontWeight.Bold)
        } }
        item { PanelCard("BLUETOOTH INVENTORY", "PAIRED DEVICES ONLY") {
            Text("Lists devices already paired with this phone. It does not scan nearby devices or initiate connections.", color = Muted, fontSize = 11.sp)
            Button(onClick = { if (!btGranted) btLauncher.launch(btPermission) else { bluetoothStatus = try { val manager = context.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager; val adapter = manager.adapter; if (adapter == null) "Bluetooth unavailable" else { val devices = adapter.bondedDevices; if (devices.isEmpty()) "No paired devices" else devices.joinToString("\\n") { d -> "${d.name ?: "Unnamed"} // ${d.address}" } } } catch (e: SecurityException) { "Permission required" } } }) { Text("REFRESH PAIRED DEVICES") }
            Text(bluetoothStatus, color = Cyan, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
        } }
    }
}

@Composable
private fun SystemsScreen(context: Context, tick: Long) {
    val wifi = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
    val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
    val caps = cm.getNetworkCapabilities(cm.activeNetwork)
    val wifiConnected = caps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true
    val info = try { wifi.connectionInfo } catch (_: Exception) { null }
    val rx = TrafficStats.getTotalRxBytes(); val tx = TrafficStats.getTotalTxBytes()
    var prevRx by remember { mutableLongStateOf(rx) }; var prevTx by remember { mutableLongStateOf(tx) }
    var down by remember { mutableLongStateOf(0L) }; var up by remember { mutableLongStateOf(0L) }
    LaunchedEffect(Unit) { while (true) { delay(1000); val r = TrafficStats.getTotalRxBytes(); val t = TrafficStats.getTotalTxBytes(); down = if (r >= prevRx) r-prevRx else 0; up = if (t >= prevTx) t-prevTx else 0; prevRx=r; prevTx=t } }
    var scanResult by remember { mutableStateOf("No scan yet") }
    val activity = context as? Activity
    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(bottom = 12.dp)) {
        item { PanelCard("WI-FI ANALYZER", "CURRENT CONNECTION DIAGNOSTICS") {
            InfoLine("LINK", if (wifiConnected) "CONNECTED" else "NOT ON WI-FI")
            InfoLine("SIGNAL", if (wifiConnected && info != null) "${info.rssi} dBm" else "Unavailable")
            InfoLine("LINK SPEED", if (wifiConnected && info != null) "${info.linkSpeed} Mbps" else "Unavailable")
            InfoLine("FREQUENCY", if (wifiConnected && info != null && info.frequency > 0) "${info.frequency} MHz" else "Unavailable")
            Text("Android may redact SSID/BSSID and restrict scan results. This panel reads the current connection only; it does not enumerate nearby networks.", color = Muted, fontSize = 10.sp, lineHeight = 16.sp)
        } }
        item { PanelCard("LIVE TRAFFIC MONITOR", "DEVICE-WIDE NETWORK COUNTERS") {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricCard("DOWNLOAD", if (down == 0L) "0" else String.format(Locale.US, "%.1f", down/1024.0), "KB / SEC", Cyan, Modifier.weight(1f))
                MetricCard("UPLOAD", if (up == 0L) "0" else String.format(Locale.US, "%.1f", up/1024.0), "KB / SEC", Ruby, Modifier.weight(1f))
            }
            Text("RX TOTAL  ${TrafficStats.getTotalRxBytes().coerceAtLeast(0)/1024/1024} MB    //    TX TOTAL  ${TrafficStats.getTotalTxBytes().coerceAtLeast(0)/1024/1024} MB", color = Muted, fontSize = 9.sp, fontFamily = FontFamily.Monospace)
            Text("Rates are sampled once per second and include all apps. Android may return unavailable counters on some devices.", color = Muted, fontSize = 10.sp)
        } }
        item { PanelCard("QR SCANNER", "GOOGLE PLAY SERVICES CODE SCANNER") {
            Button(onClick = {
                if (activity == null) scanResult = "Scanner unavailable in this context"
                else try { GmsBarcodeScanning.getClient(activity).startScan().addOnSuccessListener { scanResult = it.rawValue ?: "QR decoded (no text payload)" }.addOnCanceledListener { scanResult = "Scan cancelled" }.addOnFailureListener { scanResult = "Scanner unavailable: ${it.localizedMessage ?: "check Google Play services"}" } } catch (e: Exception) { scanResult = "Scanner unavailable: ${e.localizedMessage}" }
            }) { Text("LAUNCH QR SCANNER") }
            Text(scanResult, color = Cyan, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
            Text("Uses Google's scanner UI; no continuous camera feed is stored by NEXUS.", color = Muted, fontSize = 10.sp)
        } }
        item { PanelCard("NOTIFICATION CENTER", "OPTIONAL SYSTEM LISTENER") {
            val enabled = Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners")?.contains(context.packageName) == true
            InfoLine("LISTENER STATUS", if (enabled) "ACCESS GRANTED" else "NOT ENABLED")
            var noticeItems by remember { mutableStateOf(emptyList<String>()) }
            Button(onClick = { context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) }) { Text("MANAGE NOTIFICATION ACCESS") }
            OutlinedButton(onClick = { noticeItems = context.getSharedPreferences("nexus_notifications", Context.MODE_PRIVATE).getString("items", "").orEmpty().lines().filter { it.isNotBlank() } }) { Text("REFRESH INBOX") }
            if (noticeItems.isEmpty()) Text("No cached notifications. Enable access and refresh.", color = Muted, fontSize = 10.sp)
            noticeItems.forEach { line -> Text(line.substringAfter('|').replace('|', ' ').take(140), color = Color.White, fontSize = 10.sp) }
            Text("NEXUS stores up to 30 recent notification summaries locally. Grant access only if you want this; notification contents can be sensitive. Clear app data to erase the local cache.", color = Muted, fontSize = 10.sp)
        } }
    }
}

private fun vaultKey(): SecretKey {
    val ks = java.security.KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
    val alias = "NEXUS_VAULT_AES"
    (ks.getKey(alias, null) as? SecretKey)?.let { return it }
    val gen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
    gen.init(KeyGenParameterSpec.Builder(alias, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT).setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).setRandomizedEncryptionRequired(true).build())
    return gen.generateKey()
}
private fun encryptVault(value: String): String {
    val cipher = Cipher.getInstance("AES/GCM/NoPadding"); cipher.init(Cipher.ENCRYPT_MODE, vaultKey())
    val bytes = cipher.doFinal(value.toByteArray(Charsets.UTF_8))
    return Base64.encodeToString(cipher.iv, Base64.NO_WRAP) + ":" + Base64.encodeToString(bytes, Base64.NO_WRAP)
}
private fun decryptVault(value: String): String {
    val parts = value.split(":", limit = 2); require(parts.size == 2)
    val cipher = Cipher.getInstance("AES/GCM/NoPadding"); cipher.init(Cipher.DECRYPT_MODE, vaultKey(), GCMParameterSpec(128, Base64.decode(parts[0], Base64.NO_WRAP)))
    return String(cipher.doFinal(Base64.decode(parts[1], Base64.NO_WRAP)), Charsets.UTF_8)
}

@Composable
private fun VaultScreen(context: Context) {
    val prefs = remember { context.getSharedPreferences("nexus_vault", Context.MODE_PRIVATE) }
    var title by remember { mutableStateOf("") }; var secret by remember { mutableStateOf("") }
    var entries by remember { mutableStateOf(listOf<Pair<String,String>>()) }
    var unlocked by remember { mutableStateOf(false) }; var status by remember { mutableStateOf("VAULT LOCKED // UNLOCK TO VIEW SAVED ENTRIES") }
    LaunchedEffect(unlocked) { if (unlocked) { entries = prefs.all.mapNotNull { (k,v) -> (v as? String)?.let { try { k to decryptVault(it) } catch (_: Exception) { null } } } } }
    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(bottom = 12.dp)) {
        item { PanelCard("ENCRYPTED VAULT", "ANDROID KEYSTORE // AES-256 GCM") {
            Text("Entries are encrypted at rest with a non-exportable Android Keystore key. Opening the vault requires your device biometric or screen-lock credential. This is a local secure-notes vault, not a replacement for a professionally audited password manager. Uninstalling or clearing app data can make entries unrecoverable.", color = Muted, fontSize = 11.sp, lineHeight = 17.sp)
            Button(onClick = {
                val activity = context as? FragmentActivity
                if (activity == null) status = "AUTHENTICATION UNAVAILABLE"
                else {
                    val executor = androidx.core.content.ContextCompat.getMainExecutor(activity)
                    val prompt = BiometricPrompt(activity, executor, object : BiometricPrompt.AuthenticationCallback() {
                        override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) { unlocked = true; status = "VAULT OPEN // DEVICE AUTHENTICATED" }
                        override fun onAuthenticationError(errorCode: Int, errString: CharSequence) { status = "AUTH FAILED // $errString" }
                    })
                    val promptInfo = BiometricPrompt.PromptInfo.Builder().setTitle("NEXUS VAULT").setSubtitle("Authenticate to open encrypted local entries").setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_STRONG or BiometricManager.Authenticators.DEVICE_CREDENTIAL).build()
                    prompt.authenticate(promptInfo)
                }
            }) { Text(if (unlocked) "VAULT UNLOCKED" else "AUTHENTICATE & OPEN") }
            Text(status, color = Cyan, fontSize = 10.sp)
        } }
        if (unlocked) {
            item { PanelCard("NEW SECURE ENTRY", "ENCRYPT BEFORE LOCAL STORAGE") {
                BasicTextField(value = title, onValueChange = { title = it }, singleLine = true, textStyle = androidx.compose.ui.text.TextStyle(color = Color.White, fontSize = 13.sp), modifier = Modifier.fillMaxWidth().background(Bg, RoundedCornerShape(8.dp)).padding(10.dp), decorationBox = { inner -> if (title.isEmpty()) Text("Entry title", color = Muted); inner() })
                BasicTextField(value = secret, onValueChange = { secret = it }, textStyle = androidx.compose.ui.text.TextStyle(color = Color.White, fontSize = 13.sp), modifier = Modifier.fillMaxWidth().heightIn(min=90.dp).background(Bg, RoundedCornerShape(8.dp)).padding(10.dp), decorationBox = { inner -> if (secret.isEmpty()) Text("Private note / secret", color = Muted); inner() })
                Button(enabled = title.isNotBlank() && secret.isNotBlank(), onClick = { try { val key = title.trim(); prefs.edit().putString(key, encryptVault(secret)).apply(); entries = prefs.all.mapNotNull { (k,v) -> (v as? String)?.let { try { k to decryptVault(it) } catch (_: Exception) { null } } }; title=""; secret=""; status="ENTRY ENCRYPTED AND SAVED" } catch (e: Exception) { status="SAVE FAILED: ${e.localizedMessage}" } }) { Text("ENCRYPT & SAVE") }
            } }
            items(entries, key = { it.first }) { item -> var reveal by remember { mutableStateOf(false) }
                PanelCard(item.first, "ENCRYPTED LOCAL ENTRY") {
                    Text(if (reveal) item.second else "••••••••••••••••", color = Cyan, fontSize = 12.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { reveal = !reveal }) { Text(if (reveal) "HIDE" else "REVEAL") }
                        OutlinedButton(onClick = { prefs.edit().remove(item.first).apply(); entries = entries.filterNot { it.first == item.first } }) { Text("DELETE") }
                    }
                }
            }
            item { OutlinedButton(onClick = { unlocked = false; entries = emptyList(); status = "VAULT LOCKED" }) { Text("LOCK VAULT") } }
        }
    }
}

@Composable
private fun TerminalScreen() {
    val history = remember { mutableStateListOf("NEXUS SECURE SHELL [SIMULATED]", "Type HELP to list available commands.") }
    var command by remember { mutableStateOf("") }
    Column(Modifier.fillMaxSize().background(Color(0xFF05070C), RoundedCornerShape(12.dp)).border(1.dp, Color(0xFF34304F), RoundedCornerShape(12.dp)).padding(14.dp)) {
        Text("LOCAL TERMINAL  //  SANDBOX", color = Violet, fontSize = 10.sp, letterSpacing = 1.5.sp)
        Spacer(Modifier.height(12.dp))
        LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(history) { line -> Text(line, color = if (line.startsWith(">")) Cyan else Color(0xFFB8C3D8), fontSize = 12.sp, fontFamily = FontFamily.Monospace) }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("nexus$", color = Ruby, fontFamily = FontFamily.Monospace)
            BasicTextField(value = command, onValueChange = { command = it }, singleLine = true, textStyle = androidx.compose.ui.text.TextStyle(color = Color.White, fontFamily = FontFamily.Monospace, fontSize = 12.sp), modifier = Modifier.weight(1f).padding(start = 8.dp))
            Text(" RUN ", color = Violet, modifier = Modifier.clickable {
                val c = command.trim(); if (c.isNotEmpty()) {
                    history.add("> $c")
                    history.add(when (c.lowercase()) {
                        "help" -> "HELP  STATUS  TIME  WHOAMI  CLEAR  ABOUT"
                        "status" -> "CORE: ONLINE | SHELL: SANDBOXED | PRIVILEGE: USER"
                        "time" -> SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date())
                        "whoami" -> "GUEST // LOCAL SESSION"
                        "about" -> "NEXUS 1.3.0 // SIMULATED COMMAND ENVIRONMENT"
                        "clear" -> { history.clear(); "Terminal buffer cleared." }
                        else -> "Unknown command. Type HELP. No system command was executed."
                    }); command = ""
                }
            })
        }
    }
}

@Composable
private fun ConfigScreen(onAccentChange: (Color) -> Unit) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val prefs = remember { ctx.getSharedPreferences("nexus_hud", Context.MODE_PRIVATE) }
    var animations by remember { mutableStateOf(prefs.getBoolean("animations", true)) }
    var alerts by remember { mutableStateOf(prefs.getBoolean("alerts", true)) }
    var accent by remember { mutableStateOf(prefs.getString("accent", "VIOLET") ?: "VIOLET") }
    val accents = listOf("VIOLET", "RUBY", "CYAN")
    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { PanelCard("HUD CUSTOMIZER", "PERSISTENT INTERFACE SETTINGS") {
            SettingRow("HUD ANIMATIONS", animations) { animations = it; prefs.edit().putBoolean("animations", it).apply() }
            SettingRow("STATUS ALERTS", alerts) { alerts = it; prefs.edit().putBoolean("alerts", it).apply() }
            Text("ACCENT PROFILE", color = Muted, fontSize = 10.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { accents.forEach { a ->
                Box(Modifier.border(1.dp, if (accent == a) Violet else Muted, RoundedCornerShape(7.dp)).background(if (accent == a) Violet.copy(.18f) else Bg, RoundedCornerShape(7.dp)).clickable { accent = a; prefs.edit().putString("accent", a).apply(); onAccentChange(when (a) { "RUBY" -> Ruby; "CYAN" -> Cyan; else -> Violet }) }.padding(10.dp)) { Text(a, color = when(a) { "RUBY" -> Ruby; "CYAN" -> Cyan; else -> Violet }, fontSize = 10.sp) }
            } }
            InfoLine("ACTIVE PROFILE", accent)
            InfoLine("BUILD", "NEXUS 1.3.0")
        } }
        item { PanelCard("NOTIFICATION CENTER", "ANDROID ACCESS CONTROL") {
            Text("Android requires you to explicitly grant notification-listener access. NEXUS never enables this itself. Notification contents can be sensitive.", color = Muted, fontSize = 11.sp, lineHeight = 17.sp)
            Button(onClick = { ctx.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) }) { Text("OPEN NOTIFICATION ACCESS SETTINGS") }
        } }
        item { PanelCard("SECURITY & PRIVACY", "LOCAL-FIRST DESIGN") {
            Text("The vault encrypts entries with an Android Keystore AES-GCM key. Wi-Fi readings and traffic counters are device-local. QR scanning uses Google Play services Code Scanner. Notification access is optional and requires a manual Android settings grant. LAN discovery is limited to a small private-network connectivity check.", color = Muted, fontSize = 11.sp, lineHeight = 18.sp)
        } }
    }
}

@Composable
private fun PanelCard(title: String, subtitle: String, content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(12.dp)).border(1.dp, Color(0xFF272B3B), RoundedCornerShape(12.dp)).padding(15.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(title, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
            Text("◆", color = Violet, fontSize = 10.sp)
        }
        Text(subtitle, color = Muted, fontSize = 8.sp, letterSpacing = 1.5.sp)
        content()
    }
}

@Composable
private fun MetricCard(title: String, value: String, caption: String, accent: Color, modifier: Modifier = Modifier) {
    Column(modifier.background(Panel, RoundedCornerShape(12.dp)).border(1.dp, Color(0xFF272B3B), RoundedCornerShape(12.dp)).padding(13.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(title, color = Muted, fontSize = 9.sp, letterSpacing = 1.sp)
        Text(value, color = accent, fontSize = if (value.length > 10) 13.sp else 25.sp, fontWeight = FontWeight.Bold)
        Text(caption, color = Muted, fontSize = 8.sp)
    }
}

@Composable private fun InfoLine(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { Text(label, color = Muted, fontSize = 10.sp); Text(value, color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Medium) }
}
@Composable private fun SettingRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) { Text(label, color = Color.White, fontSize = 11.sp); Switch(checked = checked, onCheckedChange = onChange) }
}
