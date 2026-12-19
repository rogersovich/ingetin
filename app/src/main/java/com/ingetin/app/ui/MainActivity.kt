package com.ingetin.app.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.ingetin.app.alarm.AlarmScheduler
import com.ingetin.app.data.Repo
import com.ingetin.app.ui.theme.IngetinTheme
import com.ingetin.app.widget.IngetinWidget

private const val HOME = -1L
private const val NEW = 0L
private const val HISTORY = -2L

class MainActivity : ComponentActivity() {

    private val perms = mutableStateOf(Perms())
    private val prefs by lazy { getSharedPreferences("ui", MODE_PRIVATE) }

    private val askNotif = registerForActivityResult(ActivityResultContracts.RequestPermission()) {
        perms.value = readPerms()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        Repo.init(this)

        setContent {
            IngetinTheme {
                val reminders by Repo.reminders.collectAsState()
                val stats by Repo.stats.collectAsState()
                val p by perms
                var route by rememberSaveable { mutableLongStateOf(HOME) }
                var tab by rememberSaveable { mutableStateOf(Tab.BILLS) }
                // Cards rise in only the first time they appear in this session.
                val seen = remember { mutableSetOf<Long>() }

                AnimatedContent(
                    targetState = route,
                    transitionSpec = {
                        if (targetState != HOME) {
                            (slideInVertically(tween(320)) { it / 8 } + fadeIn(tween(220))) togetherWith fadeOut(tween(160))
                        } else {
                            fadeIn(tween(220)) togetherWith (slideOutVertically(tween(260)) { it / 8 } + fadeOut(tween(200)))
                        }
                    },
                    label = "route",
                ) { r ->
                    if (r == HOME) {
                        AppShell(
                            tab = tab,
                            onTab = { tab = it },
                            money = { FinanceScreen() },
                            bills = {
                        HomeScreen(
                            reminders = reminders,
                            stats = stats,
                            perms = p,
                            seen = seen,
                            actions = HomeActions(
                                add = { route = NEW },
                                history = { route = HISTORY },
                                open = { route = it },
                                pay = { Repo.markPaid(it) },
                                askNotifications = ::requestNotifications,
                                openExact = ::openExactAlarmSettings,
                                openBattery = ::openBatterySettings,
                                dismissBattery = {
                                    prefs.edit().putBoolean("battery_dismissed", true).apply()
                                    perms.value = readPerms()
                                },
                            ),
                        )
                            },
                        )
                    } else if (r == HISTORY) {
                        val history by Repo.history.collectAsState()
                        HistoryScreen(
                            history = history,
                            canUndo = { Repo.canUndo(it) },
                            onUndo = { Repo.undoPayment(it) },
                            onBack = { route = HOME },
                        )
                    } else {
                        val existing = remember(r) { if (r == NEW) null else Repo.get(r) }
                        EditScreen(
                            existing = existing,
                            onSave = {
                                Repo.save(it)
                                route = HOME
                                if (!perms.value.notifications) requestNotifications()
                            },
                            onDelete = {
                                Repo.delete(it)
                                route = HOME
                            },
                            onBack = { route = HOME },
                        )
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        Repo.refresh()
        IngetinWidget.updateAll(this)
        perms.value = readPerms()
    }

    private fun readPerms() = Perms(
        notifications = Build.VERSION.SDK_INT < 33 ||
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED,
        exact = AlarmScheduler.canExact(this),
        battery = getSystemService(PowerManager::class.java).isIgnoringBatteryOptimizations(packageName),
        batteryDismissed = prefs.getBoolean("battery_dismissed", false),
    )

    private fun requestNotifications() {
        if (Build.VERSION.SDK_INT < 33) return
        if (shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS) || !prefs.getBoolean("asked_notif", false)) {
            prefs.edit().putBoolean("asked_notif", true).apply()
            askNotif.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            // Denied twice: Android no longer shows the dialog, so open the app's notification settings.
            startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, packageName))
        }
    }

    private fun openExactAlarmSettings() {
        if (Build.VERSION.SDK_INT < 31) return
        startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:$packageName")))
    }

    private fun openBatterySettings() {
        startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
    }
}
