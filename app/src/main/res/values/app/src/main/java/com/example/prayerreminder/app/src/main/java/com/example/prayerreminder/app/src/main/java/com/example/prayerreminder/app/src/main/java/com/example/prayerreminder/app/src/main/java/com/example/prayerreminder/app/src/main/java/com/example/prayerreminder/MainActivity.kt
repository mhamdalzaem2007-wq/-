package com.example.prayerreminder

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    PrayerScreen()
                }
            }
        }
    }
}

@Composable
fun PrayerScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var city by remember { mutableStateOf("Cairo") }
    var country by remember { mutableStateOf("Egypt") }
    var timings by remember { mutableStateOf<PrayerTimings?>(null) }
    var statusText by remember { mutableStateOf("اضغط «جلب المواقيت» لبدء الجدولة") }
    var isLoading by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        statusText = if (granted) {
            "تم منح صلاحية الإشعارات"
        } else {
            "يرجى تفعيل الإشعارات من إعدادات الهاتف لوصول التنبيه"
        }
    }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val hasPerm = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!hasPerm) {
                permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "مواقيت الصلاة والتنبيه",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = city,
                onValueChange = { city = it },
                label = { Text("المدينة") },
                modifier = Modifier.weight(1f),
                singleLine = true
            )
            OutlinedTextField(
                value = country,
                onValueChange = { country = it },
                label = { Text("الدولة") },
                modifier = Modifier.weight(1f),
                singleLine = true
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = {
                    isLoading = true
                    statusText = "جاري جلب المواقيت..."
                    scope.launch {
                        val result = PrayerApi.fetchTimings(city, country)
                        isLoading = false
                        result.onSuccess { fetched ->
                            timings = fetched
                            PrayerScheduler.scheduleAll(context, fetched)
                            statusText = "تم جلب المواقيت وجدولة التنبيهات بنجاح"
                        }.onFailure { err ->
                            statusText = "تعذر الجلب: ${err.localizedMessage ?: "خطأ غير معروف"}"
                        }
                    }
                },
                enabled = !isLoading,
                modifier = Modifier.weight(1f)
            ) {
                Text(if (isLoading) "جاري التحميل..." else "جلب المواقيت")
            }

            OutlinedButton(
                onClick = {
                    val current = timings
                    if (current != null) {
                        PrayerScheduler.scheduleAll(context, current)
                        statusText = "تمت إعادة جدولة جميع الصلوات"
                    } else {
                        statusText = "اجلب المواقيت أولاً"
                    }
                },
                modifier = Modifier.weight(1f)
            ) {
                Text("إعادة جدولة")
            }
        }

        Text(
            text = statusText,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.primary
        )

        val items = timings?.let { t ->
            listOf(
                PrayerItem("الفجر", "Fajr", t.Fajr),
                PrayerItem("الظهر", "Dhuhr", t.Dhuhr),
                PrayerItem("العصر", "Asr", t.Asr),
                PrayerItem("المغرب", "Maghrib", t.Maghrib),
                PrayerItem("العشاء", "Isha", t.Isha)
            )
        }.orEmpty()

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(items) { item ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = item.nameAr,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = item.time24,
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                }
            }
        }
    }
}
