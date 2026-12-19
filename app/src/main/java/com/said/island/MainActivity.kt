```kotlin
package com.said.island

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import com.said.island.service.IslandOverlayService
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Prototipteki (said_island_v1.html) JSON ayarlarını doğrudan karşılayan veri sınıfı.
 * Varsayılan değerler Galaxy S25 Ultra (1440x3120 px) için hizalanmıştır.
 */
data class IslandConfig(
    val offsetX: Float = 0f,          // dp cinsinden yatay kaydırma
    val offsetY: Float = 14f,         // dp cinsinden üstten mesafe (kamera deliği)
    val blurPx: Float = 18f,          // Buz cam bulanıklık değeri
    val chargeStyle: String = "liquid",
    val edgeTheme: String = "aurora",
    val cardStyle: String = "obsidian",
    val bubblesEnabled: Boolean = true,
    val oledGuardOn: Boolean = false
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme()) {
                SaidIslandControlScreen()
            }
        }
    }
}

@Composable
fun SaidIslandControlScreen() {
    val context = LocalContext.current
    var config by remember { mutableStateOf(IslandConfig()) }
    var serviceRunning by remember { mutableStateOf(false) }

    // İzin durumlarını kontrol et
    val hasOverlayPermission = remember(context) {
        Settings.canDrawOverlays(context)
    }

    val scrollState = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF070B14), Color(0xFF0F172A))
                )
            )
            .padding(16.dp)
            .verticalScroll(scrollState),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Üst Başlık
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Said Island v1",
                    color = Color.White,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = "Galaxy S25 Ultra • MVP Kontrol Paneli",
                    color = Color(0xFF94A3B8),
                    fontSize = 12.sp
                )
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(Color(0xFF0EA5E9).copy(alpha = 0.2f))
                    .border(1.dp, Color(0xFF38BDF8).copy(alpha = 0.5f), RoundedCornerShape(50))
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    text = if (serviceRunning) "AKTİF" else "BEKLEMEDE",
                    color = if (serviceRunning) Color(0xFF34D399) else Color(0xFF38BDF8),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // İzinler Kartı
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B).copy(alpha = 0.7f)),
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Gerekli İzinler", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)

                PermissionRow(
                    title = "Diğer Uygulamaların Üstünde Göster",
                    granted = hasOverlayPermission,
                    onClick = { requestOverlayPermission(context) }
                )

                PermissionRow(
                    title = "Bildirim Erişimi (WhatsApp / Telegram / SMS)",
                    granted = isNotificationServiceEnabled(context),
                    onClick = { openNotificationAccessSettings(context) }
                )
            }
        }

        // Konum ve Hizalama Kartı (Prototipten alınan X/Y/Blur ayarları)
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B).copy(alpha = 0.7f)),
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("S25 Ultra Kamera Hizası", color = Color.White, fontWeight = FontWeight.Bold)
                    Text(
                        "X:${config.offsetX.toInt()}  Y:${config.offsetY.toInt()}",
                        color = Color(0xFF38BDF8),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Text("X Ofset: ${config.offsetX.toInt()} dp", color = Color(0xFFCBD5E1), fontSize = 12.sp)
                Slider(
                    value = config.offsetX,
                    onValueChange = { config = config.copy(offsetX = it) },
                    valueRange = -60f..60f
                )

                Text("Y Ofset: ${config.offsetY.toInt()} dp", color = Color(0xFFCBD5E1), fontSize = 12.sp)
                Slider(
                    value = config.offsetY,
                    onValueChange = { config = config.copy(offsetY = it) },
                    valueRange = 4f..50f
                )

                Text("Buz Cam Blur: ${config.blurPx.toInt()} px", color = Color(0xFFCBD5E1), fontSize = 12.sp)
                Slider(
                    value = config.blurPx,
                    onValueChange = { config = config.copy(blurPx = it) },
                    valueRange = 4f..30f
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Yan Mini Baloncuklar", color = Color(0xFFE2E8F0), fontSize = 13.sp)
                    Switch(
                        checked = config.bubblesEnabled,
                        onCheckedChange = { config = config.copy(bubblesEnabled = it) }
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("OLED Yanık Koruması (30 sn kaydırma)", color = Color(0xFFE2E8F0), fontSize = 13.sp)
                    Switch(
                        checked = config.oledGuardOn,
                        onCheckedChange = { config = config.copy(oledGuardOn = it) }
                    )
                }
            }
        }

        // Servis Başlat / Durdur Butonu
        Button(
            onClick = {
                serviceRunning = !serviceRunning
                val serviceIntent = Intent(context, IslandOverlayService::class.java).apply {
                    putExtra("offsetX", config.offsetX.toInt())
                    putExtra("offsetY", config.offsetY.toInt())
                }
                if (serviceRunning) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        context.startForegroundService(serviceIntent)
                    } else {
                        context.startService(serviceIntent)
                    }
                } else {
                    context.stopService(serviceIntent)
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = if (serviceRunning) Color(0xFFE11D48) else Color(0xFF0EA5E9)
            )
        ) {
            Text(
                text = if (serviceRunning) "Adayı Durdur" else "Adayı Ekranda Başlat",
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                color = Color.White
            )
        }
    }
}

@Composable
private fun PermissionRow(
    title: String,
    granted: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            color = Color(0xFFE2E8F0),
            fontSize = 13.sp,
            modifier = Modifier.weight(1f).padding(end = 8.dp)
        )
        OutlinedButton(
            onClick = onClick,
            shape = RoundedCornerShape(12.dp),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
        ) {
            Text(
                text = if (granted) "Verildi ✓" else "İzin Ver",
                color = if (granted) Color(0xFF34D399) else Color(0xFF38BDF8),
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

private fun requestOverlayPermission(context: Context) {
    if (!Settings.canDrawOverlays(context)) {
        val intent = Intent(
            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
            Uri.parse("package:${context.packageName}")
        )
        context.startActivity(intent)
    }
}

private fun openNotificationAccessSettings(context: Context) {
    val intent = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
    context.startActivity(intent)
}

private fun isNotificationServiceEnabled(context: Context): Boolean {
    val enabledListeners = Settings.Secure.getString(
        context.contentResolver,
        "enabled_notification_listeners"
    )
    return enabledListeners?.contains(context.packageName) == true
}
```
