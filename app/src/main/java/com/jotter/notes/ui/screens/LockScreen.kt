package com.jotter.notes.ui.screens

import com.jotter.notes.ui.components.JotterHeader
import com.jotter.notes.ui.components.ReliefIconButton
import com.jotter.notes.ui.theme.LocalRelief
import com.jotter.notes.ui.theme.zRaised
import com.jotter.notes.ui.theme.instantPress
import com.jotter.notes.ui.theme.rememberPressState
import android.content.Context
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.edit
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.withResumed
import androidx.lifecycle.viewmodel.compose.viewModel
import com.jotter.notes.auth.AuthManager
import com.jotter.notes.viewmodel.SettingsViewModel
import kotlinx.coroutines.launch

enum class LockMode { SETUP, VERIFY }

private const val MAX_PIN_ATTEMPTS = 5
private const val PIN_COOLDOWN_MS = 30_000L
private const val MS_PER_SECOND = 1_000L

/** Jeda setelah PIN salah berulang. Disimpan supaya menutup paksa app tidak mengulang hitungan. */
private class PinThrottle(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("lock_throttle", Context.MODE_PRIVATE)

    fun waitSeconds(): Long {
        val left = prefs.getLong("until", 0L) - System.currentTimeMillis()
        return if (left <= 0L) 0L else (left.coerceAtMost(PIN_COOLDOWN_MS) + MS_PER_SECOND - 1) / MS_PER_SECOND
    }

    fun recordFailure() {
        val failures = prefs.getInt("failures", 0) + 1
        prefs.edit {
            if (failures >= MAX_PIN_ATTEMPTS) {
                putInt("failures", 0)
                putLong("until", System.currentTimeMillis() + PIN_COOLDOWN_MS)
            } else {
                putInt("failures", failures)
            }
        }
    }

    fun reset() = prefs.edit { clear() }
}

// Tombol papan PIN: dibuat sekali, tiap tombol punya key tetap.
private val PinKeys = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "biometric", "0", "⌫")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LockScreen(
    mode: LockMode,
    settingsViewModel: SettingsViewModel = viewModel(),
    onResult: (Boolean) -> Unit
) {
    val context = LocalContext.current
    val auth = remember { AuthManager(context) }
    val throttle = remember { PinThrottle(context) }
    // Bukan `context as`: di dalam jendela kunci, context dibungkus sehingga cast langsung selalu gagal.
    val activity = LocalActivity.current as? FragmentActivity
    val scope = rememberCoroutineScope()

    var pin by remember { mutableStateOf("") }
    var confirmPin by remember { mutableStateOf("") }
    var isConfirming by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(mode) {
        if (mode == LockMode.VERIFY) {
            val enabled = auth.isBiometricPreferenceEnabled()
            val available = auth.canUseBiometrics()
            if (enabled && available && activity != null) {
                // Prompt biometrik hanya bisa tampil setelah layar benar-benar aktif.
                activity.lifecycle.withResumed { }
                if (auth.authenticateBiometric(activity)) onResult(true)
            }
        }
    }

    fun onDigit(d: String) {
        error = null
        if (mode == LockMode.SETUP) {
            if (!isConfirming) {
                if (pin.length < 4) pin += d
                if (pin.length == 4) isConfirming = true
            } else {
                if (confirmPin.length < 4) confirmPin += d
                if (confirmPin.length == 4) {
                    if (pin == confirmPin) {
                        auth.setPin(pin)
                        settingsViewModel.refresh()
                        onResult(true)
                    } else {
                        error = "PIN tidak cocok, coba lagi"
                        pin = ""; confirmPin = ""; isConfirming = false
                    }
                }
            }
        } else {
            val wait = throttle.waitSeconds()
            if (wait > 0) {
                error = "Terlalu banyak percobaan. Coba lagi dalam $wait detik"
                pin = ""
                return
            }
            if (pin.length < 4) pin += d
            if (pin.length == 4) {
                if (auth.verifyPin(pin)) {
                    throttle.reset()
                    onResult(true)
                } else {
                    throttle.recordFailure()
                    error = "PIN salah"
                    pin = ""
                }
            }
        }
    }

    // Hapus bekerja pada kolom yang sedang diisi (termasuk saat konfirmasi PIN).
    fun onDelete() {
        if (mode == LockMode.SETUP && isConfirming) confirmPin = confirmPin.dropLast(1) else pin = pin.dropLast(1)
    }

    val activePin = if (mode == LockMode.SETUP && isConfirming) confirmPin else pin
    val title = if (mode == LockMode.SETUP) (if (isConfirming) "Konfirmasi PIN" else "Buat PIN Baru") else "Masukkan PIN"

    Scaffold(topBar = { JotterHeader(title = title) }) { padding ->
        Column(
            Modifier.padding(padding).fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Row {
                repeat(4) { i ->
                    Box(
                        Modifier.padding(8.dp).size(16.dp).clip(CircleShape)
                            .background(if (i < activePin.length) MaterialTheme.colorScheme.primary else Color.DarkGray)
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            error?.let { Text(it, color = Color.Red) }
            Spacer(Modifier.height(24.dp))

            val relief = LocalRelief.current
            val canRetryBiometric = mode == LockMode.VERIFY && auth.isBiometricPreferenceEnabled() && auth.canUseBiometrics()
            LazyVerticalGrid(columns = GridCells.Fixed(3), modifier = Modifier.width(260.dp)) {
                items(PinKeys, key = { it }) { k ->
                    if (k == "biometric") {
                        Box(Modifier.size(64.dp), contentAlignment = Alignment.Center) {
                            if (canRetryBiometric) {
                                ReliefIconButton(
                                    modifier = Modifier.size(64.dp),
                                    onClick = {
                                        scope.launch {
                                            if (activity != null && auth.authenticateBiometric(activity)) onResult(true)
                                        }
                                    }
                                ) {
                                    Icon(
                                        Icons.Default.Fingerprint,
                                        contentDescription = "Coba sidik jari lagi",
                                        modifier = Modifier.size(32.dp)
                                    )
                                }
                            }
                        }
                    } else {
                        val press = rememberPressState()
                        Box(
                            Modifier
                                .padding(4.dp)
                                .size(68.dp)
                                .instantPress(press)
                                .zRaised(relief, CircleShape, depth = 4.dp, pressed = { press.value })
                                .clickable(interactionSource = null, indication = null) {
                                    if (k == "⌫") onDelete() else onDigit(k)
                                },
                            contentAlignment = Alignment.Center
                        ) { Text(k, style = MaterialTheme.typography.headlineLarge) }
                    }
                }
            }
        }
    }
}
