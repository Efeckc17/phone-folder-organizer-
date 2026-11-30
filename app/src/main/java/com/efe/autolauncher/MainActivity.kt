package com.efe.autolauncher

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.Display
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.PI
import kotlin.math.sin

// Custom One UI Dark Palette with translucent cards for the wave backdrop
private val OneUiBgDeep = Color(0xFF04060B)
private val OneUiCard = Color(0xCC141720)
private val OneUiCardElevated = Color(0xF01C202B)
private val OneUiStroke = Color(0xFF282E3D)
private val OneUiText = Color(0xFFF5F6FA)
private val OneUiSubtext = Color(0xFF9098AB)
private val OneUiAccent = Color(0xFF3E8BFF)

// Canonical folder keys (storage-stable)
val FOLDER_KEYS = listOf(
    "AI",
    "Social & Comm",
    "Browsers",
    "Finance",
    "Dev & Git",
    "Media",
    "Shopping & Travel",
    "Gov & Health",
    "Games",
    "System & Tools"
)

data class AppEntry(
    val label: String,
    val packageName: String,
    val folderKey: String,
    val icon: ImageBitmap
)

data class UiStrings(
    val isTurkish: Boolean,
    val appsCount: (Int) -> String,
    val searchHint: String,
    val clear: String,
    val holdToMoveHint: (Int) -> String,
    val close: String,
    val currentFolder: (String) -> String,
    val moveToAnotherFolder: String,
    val setInBottomDock: String,
    val appInfoAndPermissions: String,
    val moveTitle: (String) -> String,
    val currentBadge: String,
    val chooseDockSlotTitle: (String) -> String,
    val slotLabel: (Int) -> String,
    val emptySlot: String,
    val movedToast: (String, String) -> String,
    val dockUpdatedToast: (String, Int) -> String,
    val folderName: (String) -> String
)

private fun buildStrings(isTurkish: Boolean): UiStrings {
    val folderNamesTr = mapOf(
        "AI" to "Yapay Zeka",
        "Social & Comm" to "Sosyal & İletişim",
        "Browsers" to "Tarayıcılar",
        "Finance" to "Finans",
        "Dev & Git" to "Geliştirme & Git",
        "Media" to "Medya",
        "Shopping & Travel" to "Alışveriş & Seyahat",
        "Gov & Health" to "Devlet & Sağlık",
        "Games" to "Oyunlar",
        "System & Tools" to "Sistem & Araçlar"
    )
    return if (isTurkish) {
        UiStrings(
            isTurkish = true,
            appsCount = { "$it uygulama" },
            searchHint = "Uygulama veya kategori ara...",
            clear = "Temizle",
            holdToMoveHint = { "$it uygulama  •  Taşımak için basılı tut" },
            close = "Kapat",
            currentFolder = { "Mevcut klasör: $it" },
            moveToAnotherFolder = "Başka klasöre taşı",
            setInBottomDock = "Alt favori çubuğuna yerleştir",
            appInfoAndPermissions = "Uygulama bilgisi ve izinler",
            moveTitle = { "\"$it\" hangi klasöre taşınsın?" },
            currentBadge = "Mevcut",
            chooseDockSlotTitle = { "\"$it\" hangi alt slota yerleşsin?" },
            slotLabel = { "Slot ${it + 1}" },
            emptySlot = "Boş",
            movedToast = { app, folder -> "$app → $folder klasörüne kaydedildi" },
            dockUpdatedToast = { app, slot -> "$app → Alt favori Slot ${slot + 1} kaydedildi" },
            folderName = { key -> folderNamesTr[key] ?: key }
        )
    } else {
        UiStrings(
            isTurkish = false,
            appsCount = { "$it apps" },
            searchHint = "Search apps or categories...",
            clear = "Clear",
            holdToMoveHint = { "$it apps  •  Hold icon to move" },
            close = "Close",
            currentFolder = { "Current folder: $it" },
            moveToAnotherFolder = "Move to another folder",
            setInBottomDock = "Place in bottom favorites dock",
            appInfoAndPermissions = "App info & permissions",
            moveTitle = { "Move \"$it\" to" },
            currentBadge = "Current",
            chooseDockSlotTitle = { "Place \"$it\" in which dock slot?" },
            slotLabel = { "Slot ${it + 1}" },
            emptySlot = "Empty",
            movedToast = { app, folder -> "Saved $app → $folder" },
            dockUpdatedToast = { app, slot -> "$app saved to Dock Slot ${slot + 1}" },
            folderName = { key -> key }
        )
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableHighRefreshRate()
        enableEdgeToEdge()
        setContent {
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = OneUiBgDeep
            ) {
                ToxiLauncherScreen()
            }
        }
    }

    override fun onResume() {
        super.onResume()
        enableHighRefreshRate()
    }

    private fun enableHighRefreshRate() {
        val currentDisplay: Display? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            display
        } else {
            @Suppress("DEPRECATION")
            windowManager.defaultDisplay
        }
        val bestMode = currentDisplay?.supportedModes
            ?.maxByOrNull { it.refreshRate }
            ?: return
        val params = window.attributes
        if (params.preferredDisplayModeId != bestMode.modeId) {
            params.preferredDisplayModeId = bestMode.modeId
            window.attributes = params
        }
    }
}

/**
 * Native 120Hz/144Hz VSYNC-synced subtle dual-wave animated backdrop.
 * Uses withFrameNanos for butter-smooth display refresh alignment with zero heavy GPU shaders.
 */
@Composable
fun HighRefreshWaveBackground() {
    var phase by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(Unit) {
        var lastNanos = 0L
        while (true) {
            withFrameNanos { frameTimeNanos ->
                if (lastNanos != 0L) {
                    val deltaSec = ((frameTimeNanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                    phase = (phase + deltaSec * 0.72f) % (2f * PI.toFloat())
                }
                lastNanos = frameTimeNanos
            }
        }
    }

    val wavePath1 = remember { Path() }
    val wavePath2 = remember { Path() }

    Canvas(modifier = Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height

        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color(0xFF060913),
                    Color(0xFF04060B),
                    Color(0xFF070B16)
                )
            )
        )

        wavePath1.reset()
        val base1 = h * 0.48f
        val amp1 = h * 0.045f
        wavePath1.moveTo(0f, h)
        wavePath1.lineTo(0f, base1)
        var x = 0f
        val step = (w / 32f).coerceAtLeast(10f)
        while (x <= w + step) {
            val rad = (x / w) * 2.2f * PI.toFloat() + phase
            val y = base1 + sin(rad) * amp1
            wavePath1.lineTo(x, y)
            x += step
        }
        wavePath1.lineTo(w, h)
        wavePath1.close()

        drawPath(
            path = wavePath1,
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color(0xFF132240).copy(alpha = 0.34f),
                    Color(0xFF090E1C).copy(alpha = 0.12f)
                ),
                startY = base1 - amp1,
                endY = h
            )
        )

        wavePath2.reset()
        val base2 = h * 0.68f
        val amp2 = h * 0.038f
        wavePath2.moveTo(0f, h)
        wavePath2.lineTo(0f, base2)
        x = 0f
        while (x <= w + step) {
            val rad = (x / w) * 1.8f * PI.toFloat() - phase * 0.85f
            val y = base2 + sin(rad) * amp2
            wavePath2.lineTo(x, y)
            x += step
        }
        wavePath2.lineTo(w, h)
        wavePath2.close()

        drawPath(
            path = wavePath2,
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color(0xFF1D3566).copy(alpha = 0.26f),
                    Color(0xFF05070E).copy(alpha = 0.05f)
                ),
                startY = base2 - amp2,
                endY = h
            )
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ToxiLauncherScreen() {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val systemIsTurkish = remember {
        Locale.getDefault().language.equals("tr", ignoreCase = true)
    }
    var isTurkish by remember { mutableStateOf(loadLanguagePref(context, systemIsTurkish)) }
    val strings = remember(isTurkish) { buildStrings(isTurkish) }

    var query by remember { mutableStateOf("") }
    var reloadKey by remember { mutableIntStateOf(0) }
    var clockTick by remember { mutableIntStateOf(0) }
    var openedFolderKey by remember { mutableStateOf<String?>(null) }
    var actionTargetApp by remember { mutableStateOf<AppEntry?>(null) }
    var showMoveDialogFor by remember { mutableStateOf<AppEntry?>(null) }
    var showDockSlotPickerFor by remember { mutableStateOf<AppEntry?>(null) }
    var pickAppForSlotIndex by remember { mutableStateOf<Int?>(null) }
    var bannerMessage by remember { mutableStateOf<String?>(null) }

    // Live minute-synced clock ticker
    LaunchedEffect(Unit) {
        while (true) {
            delay(15_000L)
            clockTick++
        }
    }

    // Auto-refresh when returning to launcher (ON_RESUME)
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                clockTick++
                reloadKey++
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Auto-refresh instantly on package install / uninstall / update
    DisposableEffect(context) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                reloadKey++
            }
        }
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_REPLACED)
            addAction(Intent.ACTION_PACKAGE_CHANGED)
            addDataScheme("package")
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.registerReceiver(receiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            @Suppress("DEPRECATION")
            context.registerReceiver(receiver, filter)
        }
        onDispose {
            runCatching { context.unregisterReceiver(receiver) }
        }
    }

    LaunchedEffect(bannerMessage) {
        if (bannerMessage != null) {
            delay(2800L)
            bannerMessage = null
        }
    }

    BackHandler(
        enabled = openedFolderKey != null ||
            query.isNotEmpty() ||
            actionTargetApp != null ||
            showMoveDialogFor != null ||
            showDockSlotPickerFor != null ||
            pickAppForSlotIndex != null
    ) {
        when {
            pickAppForSlotIndex != null -> pickAppForSlotIndex = null
            showDockSlotPickerFor != null -> showDockSlotPickerFor = null
            showMoveDialogFor != null -> showMoveDialogFor = null
            actionTargetApp != null -> actionTargetApp = null
            openedFolderKey != null -> openedFolderKey = null
            query.isNotEmpty() -> query = ""
        }
    }

    val apps = remember(reloadKey) { scanAndOrganizeApps(context) }

    val foldersList = remember(apps) {
        val grouped = apps.groupBy { it.folderKey }
        FOLDER_KEYS.mapNotNull { key ->
            grouped[key]?.let { key to it }
        }
    }

    val dockApps = remember(apps, reloadKey) {
        resolveDockApps(context, apps)
    }

    val searchResults = remember(apps, query, strings) {
        if (query.isBlank()) emptyList()
        else apps.filter {
            it.label.contains(query, ignoreCase = true) ||
                strings.folderName(it.folderKey).contains(query, ignoreCase = true) ||
                it.folderKey.contains(query, ignoreCase = true)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(OneUiBgDeep)
    ) {
        HighRefreshWaveBackground()

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
        ) {
            // One UI Reachability Header (No Refresh button, no app title)
            Spacer(modifier = Modifier.height(20.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Column {
                    val activeLocale = if (isTurkish) Locale("tr", "TR") else Locale.ENGLISH
                    val timeText = remember(clockTick) { SimpleDateFormat("HH:mm", activeLocale).format(Date()) }
                    val dateText = remember(isTurkish, clockTick) {
                        SimpleDateFormat("EEE, d MMM", activeLocale).format(Date())
                    }
                    Text(
                        text = timeText,
                        color = OneUiText,
                        fontSize = 38.sp,
                        fontWeight = FontWeight.Light,
                        letterSpacing = (-1).sp
                    )
                    Text(
                        text = "$dateText  •  ${strings.appsCount(apps.size)}",
                        color = OneUiSubtext,
                        fontSize = 13.sp
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(OneUiCard)
                        .border(1.dp, OneUiStroke, CircleShape)
                        .clickable {
                            val next = !isTurkish
                            isTurkish = next
                            saveLanguagePref(context, next)
                        }
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = if (isTurkish) "TR" else "EN",
                        color = OneUiAccent,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // One UI Pill Search Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(OneUiCard)
                    .border(1.dp, OneUiStroke, RoundedCornerShape(24.dp))
                    .padding(horizontal = 18.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    if (query.isEmpty()) {
                        Text(
                            text = strings.searchHint,
                            color = OneUiSubtext,
                            fontSize = 15.sp
                        )
                    }
                    BasicTextField(
                        value = query,
                        onValueChange = { query = it },
                        singleLine = true,
                        textStyle = TextStyle(color = OneUiText, fontSize = 15.sp),
                        cursorBrush = SolidColor(OneUiAccent),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (query.isNotEmpty()) {
                    Text(
                        text = strings.clear,
                        color = OneUiAccent,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier
                            .clickable { query = "" }
                            .padding(start = 10.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Main Area: Search Results or 2-Column One UI Squircle Folders
            if (query.isNotBlank()) {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(4),
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 16.dp)
                ) {
                    items(searchResults, key = { it.packageName }) { app ->
                        AppIconTile(
                            app = app,
                            onClick = { openApp(context, app.packageName) },
                            onLongClick = { actionTargetApp = app }
                        )
                    }
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    contentPadding = PaddingValues(bottom = 14.dp)
                ) {
                    items(foldersList, key = { it.first }) { (folderKey, folderApps) ->
                        OneUiFolderCard(
                            title = strings.folderName(folderKey),
                            apps = folderApps,
                            onOpenFolder = { openedFolderKey = folderKey },
                            onQuickLaunch = { pkg -> openApp(context, pkg) }
                        )
                    }
                }
            }

            // Customizable 4-Slot Bottom Dock (Hold any slot to pick an app)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp)
                    .clip(RoundedCornerShape(28.dp))
                    .background(OneUiCard)
                    .border(1.dp, OneUiStroke, RoundedCornerShape(28.dp))
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceAround,
                verticalAlignment = Alignment.CenterVertically
            ) {
                for (slotIdx in 0 until 4) {
                    val slotApp = dockApps.getOrNull(slotIdx)
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(RoundedCornerShape(17.dp))
                            .background(if (slotApp == null) OneUiCardElevated else Color.Transparent)
                            .combinedClickable(
                                onClick = {
                                    if (slotApp != null) openApp(context, slotApp.packageName)
                                    else pickAppForSlotIndex = slotIdx
                                },
                                onLongClick = { pickAppForSlotIndex = slotIdx }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (slotApp != null) {
                            Image(
                                bitmap = slotApp.icon,
                                contentDescription = slotApp.label,
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(16.dp))
                            )
                        } else {
                            Text(text = "+", color = OneUiSubtext, fontSize = 22.sp)
                        }
                    }
                }
            }
        }

        // Expanded One UI Full-Screen Folder Overlay (120Hz spring physics)
        val currentFolderApps = openedFolderKey?.let { key -> foldersList.firstOrNull { it.first == key }?.second }
        AnimatedVisibility(
            visible = openedFolderKey != null && currentFolderApps != null,
            enter = fadeIn() + scaleIn(
                initialScale = 0.92f,
                animationSpec = spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow)
            ),
            exit = fadeOut() + scaleOut(targetScale = 0.94f)
        ) {
            if (openedFolderKey != null && currentFolderApps != null) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.86f))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { openedFolderKey = null }
                        .padding(horizontal = 20.dp, vertical = 36.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .fillMaxHeight(0.78f)
                            .clip(RoundedCornerShape(32.dp))
                            .background(OneUiCardElevated)
                            .border(1.dp, OneUiStroke, RoundedCornerShape(32.dp))
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) {}
                            .padding(22.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = strings.folderName(openedFolderKey!!),
                                    color = OneUiText,
                                    fontSize = 24.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = strings.holdToMoveHint(currentFolderApps.size),
                                    color = OneUiSubtext,
                                    fontSize = 12.sp
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(OneUiCard)
                                    .clickable { openedFolderKey = null }
                                    .padding(horizontal = 14.dp, vertical = 7.dp)
                            ) {
                                Text(text = strings.close, color = OneUiText, fontSize = 12.sp)
                            }
                        }

                        Spacer(modifier = Modifier.height(20.dp))

                        LazyVerticalGrid(
                            columns = GridCells.Fixed(4),
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(18.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(currentFolderApps, key = { it.packageName }) { app ->
                                AppIconTile(
                                    app = app,
                                    onClick = {
                                        openedFolderKey = null
                                        openApp(context, app.packageName)
                                    },
                                    onLongClick = { actionTargetApp = app }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Long-press App Action Sheet
        actionTargetApp?.let { target ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.78f))
                    .clickable { actionTargetApp = null },
                contentAlignment = Alignment.BottomCenter
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                        .clip(RoundedCornerShape(28.dp))
                        .background(OneUiCardElevated)
                        .border(1.dp, OneUiStroke, RoundedCornerShape(28.dp))
                        .padding(20.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Image(
                            bitmap = target.icon,
                            contentDescription = target.label,
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(14.dp))
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(text = target.label, color = OneUiText, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                            Text(
                                text = strings.currentFolder(strings.folderName(target.folderKey)),
                                color = OneUiSubtext,
                                fontSize = 12.sp
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    ActionRowButton(text = strings.moveToAnotherFolder) {
                        actionTargetApp = null
                        showMoveDialogFor = target
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    ActionRowButton(text = strings.setInBottomDock) {
                        actionTargetApp = null
                        showDockSlotPickerFor = target
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    ActionRowButton(text = strings.appInfoAndPermissions) {
                        actionTargetApp = null
                        openAppDetails(context, target.packageName)
                    }
                }
            }
        }

        // Folder Picker Dialog with Synchronous Persistent Storage
        showMoveDialogFor?.let { target ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.82f))
                    .clickable { showMoveDialogFor = null },
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp)
                        .clip(RoundedCornerShape(28.dp))
                        .background(OneUiCardElevated)
                        .border(1.dp, OneUiStroke, RoundedCornerShape(28.dp))
                        .padding(20.dp)
                ) {
                    Text(
                        text = strings.moveTitle(target.label),
                        color = OneUiText,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    LazyColumn(
                        modifier = Modifier.heightIn(max = 380.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(FOLDER_KEYS) { folderKeyOption ->
                            val isCurrent = folderKeyOption == target.folderKey
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(if (isCurrent) OneUiAccent.copy(alpha = 0.22f) else OneUiCard)
                                    .clickable {
                                        saveCustomFolderOverride(context, target.packageName, folderKeyOption)
                                        showMoveDialogFor = null
                                        reloadKey++
                                        bannerMessage = strings.movedToast(
                                            target.label,
                                            strings.folderName(folderKeyOption)
                                        )
                                    }
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(text = strings.folderName(folderKeyOption), color = OneUiText, fontSize = 14.sp)
                                if (isCurrent) {
                                    Text(text = strings.currentBadge, color = OneUiAccent, fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Dock Slot Picker (from App Action Sheet)
        showDockSlotPickerFor?.let { target ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.82f))
                    .clickable { showDockSlotPickerFor = null },
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp)
                        .clip(RoundedCornerShape(28.dp))
                        .background(OneUiCardElevated)
                        .border(1.dp, OneUiStroke, RoundedCornerShape(28.dp))
                        .padding(20.dp)
                ) {
                    Text(
                        text = strings.chooseDockSlotTitle(target.label),
                        color = OneUiText,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        for (slotIdx in 0 until 4) {
                            val existing = dockApps.getOrNull(slotIdx)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(OneUiCard)
                                    .clickable {
                                        saveDockSlotApp(context, slotIdx, target.packageName)
                                        showDockSlotPickerFor = null
                                        reloadKey++
                                        bannerMessage = strings.dockUpdatedToast(target.label, slotIdx)
                                    }
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(text = strings.slotLabel(slotIdx), color = OneUiText, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                                Text(
                                    text = existing?.label ?: strings.emptySlot,
                                    color = OneUiSubtext,
                                    fontSize = 13.sp
                                )
                            }
                        }
                    }
                }
            }
        }

        // App Picker for a specific Dock Slot
        pickAppForSlotIndex?.let { slotIdx ->
            var slotFilter by remember { mutableStateOf("") }
            val filtered = remember(apps, slotFilter) {
                if (slotFilter.isBlank()) apps
                else apps.filter { it.label.contains(slotFilter, ignoreCase = true) }
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.85f))
                    .clickable { pickAppForSlotIndex = null },
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .fillMaxHeight(0.75f)
                        .padding(20.dp)
                        .clip(RoundedCornerShape(28.dp))
                        .background(OneUiCardElevated)
                        .border(1.dp, OneUiStroke, RoundedCornerShape(28.dp))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {}
                        .padding(20.dp)
                ) {
                    Text(
                        text = strings.slotLabel(slotIdx),
                        color = OneUiText,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(42.dp)
                            .clip(RoundedCornerShape(21.dp))
                            .background(OneUiCard)
                            .padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(modifier = Modifier.weight(1f)) {
                            if (slotFilter.isEmpty()) {
                                Text(text = strings.searchHint, color = OneUiSubtext, fontSize = 13.sp)
                            }
                            BasicTextField(
                                value = slotFilter,
                                onValueChange = { slotFilter = it },
                                singleLine = true,
                                textStyle = TextStyle(color = OneUiText, fontSize = 13.sp),
                                cursorBrush = SolidColor(OneUiAccent),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(filtered, key = { it.packageName }) { candidate ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(OneUiCard)
                                    .clickable {
                                        saveDockSlotApp(context, slotIdx, candidate.packageName)
                                        pickAppForSlotIndex = null
                                        reloadKey++
                                        bannerMessage = strings.dockUpdatedToast(candidate.label, slotIdx)
                                    }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Image(
                                    bitmap = candidate.icon,
                                    contentDescription = candidate.label,
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = candidate.label,
                                    color = OneUiText,
                                    fontSize = 14.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        // Confirmation Toast Banner at Bottom
        AnimatedVisibility(
            visible = bannerMessage != null,
            enter = fadeIn() + slideInVertically { it / 2 },
            exit = fadeOut() + slideOutVertically { it / 2 },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 86.dp)
        ) {
            bannerMessage?.let { msg ->
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color(0xFF1E293B))
                        .border(1.dp, OneUiAccent, CircleShape)
                        .padding(horizontal = 18.dp, vertical = 11.dp)
                ) {
                    Text(
                        text = msg,
                        color = OneUiText,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
private fun ActionRowButton(text: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(OneUiCard)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        Text(text = text, color = OneUiText, fontSize = 14.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
fun OneUiFolderCard(
    title: String,
    apps: List<AppEntry>,
    onOpenFolder: () -> Unit,
    onQuickLaunch: (String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(26.dp))
            .background(OneUiCard)
            .border(1.dp, OneUiStroke, RoundedCornerShape(26.dp))
            .clickable(onClick = onOpenFolder)
            .padding(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                color = OneUiText,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = "${apps.size}",
                color = OneUiSubtext,
                fontSize = 12.sp,
                modifier = Modifier.padding(start = 6.dp)
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        val previewApps = apps.take(6)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            for (rowIndex in 0 until 2) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    for (colIndex in 0 until 3) {
                        val idx = rowIndex * 3 + colIndex
                        if (idx < previewApps.size) {
                            val app = previewApps[idx]
                            Image(
                                bitmap = app.icon,
                                contentDescription = app.label,
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onQuickLaunch(app.packageName) }
                            )
                        } else {
                            Spacer(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1f)
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AppIconTile(
    app: AppEntry,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .padding(vertical = 4.dp, horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Image(
            bitmap = app.icon,
            contentDescription = app.label,
            modifier = Modifier
                .size(52.dp)
                .clip(RoundedCornerShape(17.dp))
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = app.label,
            color = OneUiText,
            fontSize = 11.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

private fun saveLanguagePref(context: Context, isTurkish: Boolean) {
    context.getSharedPreferences("toxi_prefs", Context.MODE_PRIVATE)
        .edit()
        .putBoolean("is_tr", isTurkish)
        .commit()
}

private fun loadLanguagePref(context: Context, defaultValue: Boolean): Boolean {
    return context.getSharedPreferences("toxi_prefs", Context.MODE_PRIVATE)
        .getBoolean("is_tr", defaultValue)
}

private fun saveDockSlotApp(context: Context, slotIndex: Int, packageName: String) {
    context.getSharedPreferences("toxi_dock", Context.MODE_PRIVATE)
        .edit()
        .putString("slot_$slotIndex", packageName)
        .commit()
}

private fun resolveDockApps(context: Context, apps: List<AppEntry>): List<AppEntry?> {
    val prefs = context.getSharedPreferences("toxi_dock", Context.MODE_PRIVATE)
    val byPkg = apps.associateBy { it.packageName }
    val hasAnySaved = (0 until 4).any { prefs.contains("slot_$it") }

    if (hasAnySaved) {
        return (0 until 4).map { idx ->
            prefs.getString("slot_$idx", null)?.let { byPkg[it] }
        }
    }

    val preferredKeywords = listOf("dialer", "phone", "telefon", "whatsapp", "chrome", "camera", "kamera")
    val picked = mutableListOf<AppEntry>()
    for (kw in preferredKeywords) {
        if (picked.size >= 4) break
        val match = apps.firstOrNull { app ->
            app !in picked && (app.packageName.lowercase().contains(kw) || app.label.lowercase() == kw)
        }
        if (match != null) picked.add(match)
    }
    if (picked.size < 4) {
        apps.filter { it !in picked }.take(4 - picked.size).forEach { picked.add(it) }
    }
    // Persist initial dock layout synchronously so it never drifts
    val editor = prefs.edit()
    for (idx in 0 until 4) {
        picked.getOrNull(idx)?.let { editor.putString("slot_$idx", it.packageName) }
    }
    editor.commit()
    return (0 until 4).map { idx -> picked.getOrNull(idx) }
}

private fun saveCustomFolderOverride(context: Context, packageName: String, folderKey: String) {
    context.getSharedPreferences("folder_overrides", Context.MODE_PRIVATE)
        .edit()
        .putString(packageName, folderKey)
        .commit()
}

private fun getCustomFolderOverrides(context: Context): Map<String, String> {
    val prefs = context.getSharedPreferences("folder_overrides", Context.MODE_PRIVATE)
    return prefs.all.mapNotNull { (k, v) -> (v as? String)?.let { k to it } }.toMap()
}

private fun openApp(context: Context, packageName: String) {
    val intent = context.packageManager.getLaunchIntentForPackage(packageName) ?: return
    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    context.startActivity(intent)
}

private fun openAppDetails(context: Context, packageName: String) {
    val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
        data = Uri.fromParts("package", packageName, null)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    context.startActivity(intent)
}

private fun scanAndOrganizeApps(context: Context): List<AppEntry> {
    val pm = context.packageManager
    val prefs = context.getSharedPreferences("folder_overrides", Context.MODE_PRIVATE)
    val overrides = getCustomFolderOverrides(context)
    val editor = prefs.edit()
    var hasNewAssignments = false

    val queryIntent = Intent(Intent.ACTION_MAIN, null).apply {
        addCategory(Intent.CATEGORY_LAUNCHER)
    }

    val activities = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        pm.queryIntentActivities(queryIntent, PackageManager.ResolveInfoFlags.of(0))
    } else {
        @Suppress("DEPRECATION")
        pm.queryIntentActivities(queryIntent, 0)
    }

    val result = activities
        .mapNotNull { info ->
            val pkg = info.activityInfo.packageName
            if (pkg == context.packageName) return@mapNotNull null

            val appInfo = info.activityInfo.applicationInfo
            val label = info.loadLabel(pm).toString()
            val icon = toImageBitmap(info.loadIcon(pm))
            val savedKey = overrides[pkg]
            val folderKey = if (savedKey != null && savedKey in FOLDER_KEYS) {
                savedKey
            } else {
                val computed = classifyApp(pkg, label, appInfo)
                editor.putString(pkg, computed)
                hasNewAssignments = true
                computed
            }

            AppEntry(
                label = label,
                packageName = pkg,
                folderKey = folderKey,
                icon = icon
            )
        }
        .distinctBy { it.packageName }
        .sortedBy { it.label.lowercase() }

    if (hasNewAssignments) {
        editor.commit()
    }

    return result
}

private fun classifyApp(pkg: String, label: String, appInfo: ApplicationInfo): String {
    val p = pkg.lowercase()
    val l = label.lowercase()
    fun matches(vararg keys: String): Boolean = keys.any { p.contains(it) || l.contains(it) }

    if (matches("openai", "chatgpt", "anthropic", "claude", "deepseek", "gemini", "bard", "grok", "perplexity", "copilot", "polybuzz", "character.ai", "poe", "midjourney")) {
        return "AI"
    }

    if (matches(
            "bank", "finans", "pay", "papara", "garanti", "akbank", "isbank", "iscep", "yapikredi",
            "ziraat", "enpara", "kuveyt", "iyzico", "exness", "metamask", "metatrader", "monero",
            "mukellef", "mükellef", "wallet", "crypto", "binance", "paribu", "btcturk", "midas", "tosla", "nays"
        )
    ) {
        return "Finance"
    }

    if (matches("chrome", "firefox", "torproject", "tor browser", "aloha", "brave", "opera", "edge", "vivaldi", "duckduckgo", "browser", "tarayici")) {
        return "Browsers"
    }

    if (matches("github", "gitnex", "labnex", "gitlab", "termux", "ssh", "code", "dev", "studio", "docker", "linux", "adb", "postman", "json", "apk", "fdroid", "f-droid")) {
        return "Dev & Git"
    }

    if (matches("edevlet", "e-devlet", "enabiz", "e-nabız", "112", "acil", "saglik", "sağlık", "health", "mhrs", "kades", "uyap")) {
        return "Gov & Health"
    }

    if (matches("temu", "letgo", "enuygun", "trendyol", "hepsiburada", "amazon", "getir", "yemeksepeti", "sahibinden", "dolap", "n11", "migros", "shop", "store", "obilet", "thy", "pegasus", "uber", "bitaksi", "marti")) {
        return "Shopping & Travel"
    }

    if (matches(
            "whatsapp", "telegram", "discord", "instagram", "twitter", "x.com", "threads", "reddit",
            "messenger", "signal", "slack", "linkedin", "mail", "gmail", "outlook", "proton",
            "phone", "telefon", "contacts", "kişiler", "mms", "sms", "mesaj", "dialer", "meet", "zoom", "arayamaz"
        )
    ) {
        return "Social & Comm"
    }

    if (matches("youtube", "spotify", "netflix", "twitch", "kick", "vlc", "music", "müzik", "video", "gallery", "galeri", "camera", "kamera", "photo", "foto")) {
        return "Media"
    }

    if (appInfo.category == ApplicationInfo.CATEGORY_GAME || matches("game", "oyun", "snake", "smash", "minecraft", "pubg", "brawl", "clash")) {
        return "Games"
    }

    return when (appInfo.category) {
        ApplicationInfo.CATEGORY_SOCIAL -> "Social & Comm"
        ApplicationInfo.CATEGORY_AUDIO, ApplicationInfo.CATEGORY_VIDEO, ApplicationInfo.CATEGORY_IMAGE -> "Media"
        ApplicationInfo.CATEGORY_MAPS -> "Shopping & Travel"
        else -> "System & Tools"
    }
}

private fun toImageBitmap(drawable: Drawable): ImageBitmap {
    if (drawable is BitmapDrawable && drawable.bitmap != null) {
        return drawable.bitmap.asImageBitmap()
    }
    val w = drawable.intrinsicWidth.takeIf { it > 0 } ?: 96
    val h = drawable.intrinsicHeight.takeIf { it > 0 } ?: 96
    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    drawable.setBounds(0, 0, canvas.width, canvas.height)
    drawable.draw(canvas)
    return bmp.asImageBitmap()
}
