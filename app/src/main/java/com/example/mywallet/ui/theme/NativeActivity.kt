package com.example.mywallet

import android.graphics.Color.TRANSPARENT
import android.os.Bundle
import android.os.SystemClock
import android.view.WindowManager.LayoutParams.FLAG_SECURE
import android.widget.Toast
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.mywallet.data.Store
import com.example.mywallet.ui.BarIcons
import com.example.mywallet.ui.BigButton
import com.example.mywallet.ui.ConfirmDialog
import com.example.mywallet.ui.FText
import com.example.mywallet.ui.GhostButton
import com.example.mywallet.ui.HomeScreen
import com.example.mywallet.ui.LockScreen
import com.example.mywallet.ui.MW
import com.example.mywallet.ui.MwShape
import com.example.mywallet.ui.MwStyle
import com.example.mywallet.ui.MwTheme
import com.example.mywallet.ui.MwTs
import com.example.mywallet.ui.SceneBackground
import com.example.mywallet.ui.Text
import com.example.mywallet.ui.glass
import kotlinx.coroutines.launch
import java.io.File

class NativeActivity : androidx.fragment.app.FragmentActivity() {
    private lateinit var store: Store
    private var locked by mutableStateOf(false)
    private var leftAt = 0L

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(SystemBarStyle.dark(TRANSPARENT), SystemBarStyle.dark(TRANSPARENT))
        // the keyboard slides over the screen instead of resizing it, so nothing jumps
        window.setSoftInputMode(android.view.WindowManager.LayoutParams.SOFT_INPUT_ADJUST_NOTHING)
        if (savedInstanceState == null) {
            LaunchBus.add = intent?.getStringExtra("add")
            // leftovers: a camera photo that was never attached, a CSV that was shared
            listOf("photos", "share").forEach { File(cacheDir, it).deleteRecursively() }
            deleteSharedPreferences("ipon")    // the first version's widget kept the balance here as plain text; nothing reads it now
        }
        store = Store(applicationContext)
        store.load()
        locked = store.lockOn()
        if (store.settingStr("secure") == "true") window.addFlags(FLAG_SECURE)
        store.state?.settings?.let {
            store.runRecurring()
            GentleReminders.ensure(applicationContext, store.settingStr("remind") == "true")
            MwTheme.apply(it.palette, it.pal); MwStyle.apply(it.uiTheme, it.catCoat)
        }
        setContent {
            val s = store.state
            BarIcons(MwStyle.light)
            LaunchedEffect(LaunchBus.lockNow) { if (LaunchBus.lockNow) { LaunchBus.lockNow = false; if (store.lockOn()) locked = true } }
            if (s == null) StartScreen(store)
            else if (locked && store.lockOn()) LockScreen(store) { locked = false }
            else HomeScreen(s, store)
        }
    }

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        LaunchBus.add = intent.getStringExtra("add")
    }

    override fun onStop() { super.onStop(); leftAt = SystemClock.elapsedRealtime(); store.flush() }

    // lock again when you come back after being away; taking a photo or picking a file may take longer
    override fun onStart() {
        super.onStart()
        val limit = if (LaunchBus.trip) 300_000 else 30_000
        LaunchBus.trip = false
        if (leftAt > 0 && store.state != null) {
            if (store.lockOn() && SystemClock.elapsedRealtime() - leftAt > limit) locked = true
            store.runRecurring()
            store.touch()    // a new day may have started
        }
    }
}

/** the first start, or a data file that cannot be opened */
@Composable
private fun StartScreen(store: Store) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var pw by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var sure by remember { mutableStateOf(false) }
    val broken = store.unreadable
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            busy = true
            val bytes = try { ctx.contentResolver.openInputStream(uri)?.use { it.readBytes() } } catch (e: Exception) { null }
            val err = if (bytes == null) "Could not open that file." else when (val e = store.importBackupBytes(bytes, pw)) {
                "NEED_PASSWORD" -> "This backup has a password. Type it in the box and choose the file again."
                "WRONG_PASSWORD" -> "That password is not right."
                else -> e
            }
            busy = false
            if (err != null) Toast.makeText(ctx, err, Toast.LENGTH_LONG).show()
        }
    }
    Box(Modifier.fillMaxSize().background(MW.Bg)) {
        SceneBackground({ 0f })
        Column(Modifier.fillMaxSize().imePadding().padding(28.dp), verticalArrangement = Arrangement.Center) {
            Column(Modifier.fillMaxWidth().glass(MwShape(28.dp)).padding(24.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text(if (broken) "Your data could not be opened" else "Welcome to MyWallet", style = MwTs(color = MW.Ink, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold))
                Text(
                    if (broken) "The data file on this phone is damaged, or the phone lost the key that unlocks it. Nothing has been deleted. Try again, or restore your last backup."
                    else "Everything stays on this phone: no account, no internet. Start with an empty wallet, or bring your records in from a backup.",
                    style = MwTs(color = MW.Dim, fontSize = 14.sp, lineHeight = 20.sp),
                )
                if (broken) BigButton("Try again") { store.load() }
                else BigButton("Start fresh") { store.startFresh() }
                FText("Backup password (only if you set one)", pw, { pw = it }, "Leave empty if none", secret = true)
                GhostButton(if (busy) "Working..." else "Restore a backup", Modifier.fillMaxWidth(), icon = "download") { if (!busy) pick.launch(arrayOf("*/*")) }
                if (broken) GhostButton("Start with an empty wallet", Modifier.fillMaxWidth(), MW.Rose) { sure = true }
            }
        }
    }
    if (sure) ConfirmDialog("Start empty?", "The damaged file is put aside on this phone, not deleted, but MyWallet will not show those records.", "Start empty", { sure = false; store.startFresh() }, { sure = false })
}
