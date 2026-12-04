package com.mamadi.reminder

import android.Manifest
import android.app.NotificationManager
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private var tick by mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        Notifier.ensureChannels(this)
        setContent {
            MamadiTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    AppScreen(tick)
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        tick++
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppScreen(tick: Int) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var list by remember { mutableStateOf(Store.all(ctx)) }
    var refresh by remember { mutableIntStateOf(0) }
    LaunchedEffect(tick) { list = Store.all(ctx); refresh++ }

    var editing by remember { mutableStateOf<Reminder?>(null) }
    var showEditor by remember { mutableStateOf(false) }
    val snackbar = remember { SnackbarHostState() }

    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        refresh++
    }
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) permLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
    }

    val nm = remember { ctx.getSystemService(NotificationManager::class.java) }
    val notifOk = remember(tick, refresh) { nm.areNotificationsEnabled() }
    val fsOk = remember(tick, refresh) { Build.VERSION.SDK_INT < 34 || nm.canUseFullScreenIntent() }

    fun reload() { list = Store.all(ctx) }

    fun toggle(r: Reminder, on: Boolean) {
        if (!on) {
            Scheduler.cancel(ctx, r.id)
            Store.upsert(ctx, r.copy(enabled = false))
        } else {
            var t = r.time
            if (t <= System.currentTimeMillis()) {
                if (r.repeat == Repeat.NONE) {
                    scope.launch { snackbar.showSnackbar("زمان این یادآور گذشته؛ آن را ویرایش کنید") }
                    return
                }
                t = Scheduler.nextTime(r)
            }
            val n = r.copy(time = t, enabled = true)
            Store.upsert(ctx, n)
            Scheduler.schedule(ctx, n)
        }
        reload()
    }

    fun delete(r: Reminder) {
        Scheduler.cancel(ctx, r.id)
        Store.delete(ctx, r.id)
        reload()
        scope.launch {
            val res = snackbar.showSnackbar("یادآور حذف شد", actionLabel = "بازگردانی", duration = SnackbarDuration.Short)
            if (res == SnackbarResult.ActionPerformed) {
                Store.upsert(ctx, r)
                if (r.enabled) Scheduler.schedule(ctx, r)
                reload()
            }
        }
    }

    val active = list.filter { it.enabled }.sortedBy { it.time }
    val inactive = list.filter { !it.enabled }.sortedByDescending { it.time }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("ممدی ریماندر", fontWeight = FontWeight.Bold) },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { editing = null; showEditor = true },
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text("یادآور جدید") }
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
        containerColor = MaterialTheme.colorScheme.background
    ) { pad ->
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                top = pad.calculateTopPadding() + 8.dp,
                end = 16.dp,
                bottom = pad.calculateBottomPadding() + 96.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (!notifOk) item {
                WarnCard("اعلان‌ها برای این برنامه خاموش است و یادآوری‌ها نمایش داده نمی‌شوند.", "روشن کردن") {
                    runCatching {
                        ctx.startActivity(
                            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                                .putExtra(Settings.EXTRA_APP_PACKAGE, ctx.packageName)
                        )
                    }
                }
            }
            if (!fsOk) item {
                WarnCard("برای نمایش آلارم تمام‌صفحه روی قفل‌صفحه، اجازهٔ «اعلان تمام‌صفحه» لازم است.", "اجازه دادن") {
                    runCatching {
                        ctx.startActivity(
                            Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT, Uri.parse("package:${ctx.packageName}"))
                        )
                    }
                }
            }
            if (list.isEmpty()) item {
                Column(
                    Modifier.fillMaxWidth().padding(top = 96.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("🗓️", style = MaterialTheme.typography.displayMedium)
                    Spacer(Modifier.height(12.dp))
                    Text("هنوز یادآوری‌ای نساخته‌اید", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "با دکمهٔ «یادآور جدید» اولین کارتان را اضافه کنید.",
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (active.isNotEmpty()) {
                item { SectionTitle("فعال") }
                items(active, key = { it.id }) { r ->
                    ReminderCard(r, onToggle = { toggle(r, it) }, onClick = { editing = r; showEditor = true }, onDelete = { delete(r) })
                }
            }
            if (inactive.isNotEmpty()) {
                item { SectionTitle("غیرفعال / انجام‌شده") }
                items(inactive, key = { it.id }) { r ->
                    ReminderCard(r, onToggle = { toggle(r, it) }, onClick = { editing = r; showEditor = true }, onDelete = { delete(r) })
                }
            }
        }
    }

    if (showEditor) {
        EditorSheet(
            initial = editing,
            onDismiss = { showEditor = false },
            onSave = { r0 ->
                val r = if (r0.time <= System.currentTimeMillis() && r0.repeat != Repeat.NONE)
                    r0.copy(time = Scheduler.nextTime(r0)) else r0
                Store.upsert(ctx, r)
                Scheduler.schedule(ctx, r)
                reload()
                showEditor = false
                scope.launch { snackbar.showSnackbar("تنظیم شد: " + Fa.format(r.time)) }
            }
        )
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(top = 8.dp, start = 4.dp)
    )
}

@Composable
private fun WarnCard(message: String, button: String, onClick: () -> Unit) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(message, color = MaterialTheme.colorScheme.onErrorContainer, style = MaterialTheme.typography.bodyMedium)
            TextButton(onClick = onClick) { Text(button) }
        }
    }
}

@Composable
private fun ReminderCard(r: Reminder, onToggle: (Boolean) -> Unit, onClick: () -> Unit, onDelete: () -> Unit) {
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (r.enabled) MaterialTheme.colorScheme.surfaceContainerHigh
            else MaterialTheme.colorScheme.surfaceContainerLow
        ),
        modifier = Modifier.fillMaxWidth().alpha(if (r.enabled) 1f else 0.7f)
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(r.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                if (r.note.isNotBlank()) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        r.note,
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 2,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    Fa.format(r.time),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Medium
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    r.kind.label() + "  ·  " + r.repeat.label(),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Switch(checked = r.enabled, onCheckedChange = onToggle)
                IconButton(onClick = onDelete) {
                    Icon(Icons.Default.Delete, contentDescription = "حذف", tint = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}
