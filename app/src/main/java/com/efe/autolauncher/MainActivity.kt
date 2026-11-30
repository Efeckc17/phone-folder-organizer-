package com.efe.autolauncher

import android.content.Context
import android.content.Intent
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
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// Custom One UI Dark Palette (AMOLED black + soft squircle surfaces)
private val OneUiBg = Color(0xFF000000)
private val OneUiCard = Color(0xFF17171A)
private val OneUiCardElevated = Color(0xFF222227)
private val OneUiStroke = Color(0xFF2B2B31)
private val OneUiText = Color(0xFFF5F5F7)
private val OneUiSubtext = Color(0xFF8E8E93)
private val OneUiAccent = Color(0xFF3E8BFF)

val FOLDER_ORDER = listOf(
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
    val folder: String,
    val icon: ImageBitmap
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = OneUiBg
            ) {
                OneUiLauncherScreen()
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun OneUiLauncherScreen() {
    val context = LocalContext.current
    var query by remember { mutableStateOf("") }
    var reloadKey by remember { mutableIntStateOf(0) }
    var openedFolder by remember { mutableStateOf<String?>(null) }
    var actionTargetApp by remember { mutableStateOf<AppEntry?>(null) }
    var showMoveDialogFor by remember { mutableStateOf<AppEntry?>(null) }

    BackHandler(enabled = openedFolder != null || query.isNotEmpty() || actionTargetApp != null || showMoveDialogFor != null) {
        when {
            showMoveDialogFor != null -> showMoveDialogFor = null
            actionTargetApp != null -> actionTargetApp = null
            openedFolder != null -> openedFolder = null
            query.isNotEmpty() -> query = ""
        }
    }

    val apps = remember(reloadKey) { scanAndOrganizeApps(context) }

    val foldersMap = remember(apps) {
        val grouped = apps.groupBy { it.folder }
        FOLDER_ORDER.mapNotNull { name ->
            grouped[name]?.let { name to it }
        }
    }

    val dockApps = remember(apps) {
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
        picked
    }

    val searchResults = remember(apps, query) {
        if (query.isBlank()) emptyList()
        else apps.filter {
            it.label.contains(query, ignoreCase = true) ||
                it.folder.contains(query, ignoreCase = true)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(OneUiBg)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp)
        ) {
            // One UI Reachability Header (top viewing area)
            Spacer(modifier = Modifier.height(22.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Column {
                    val timeText = remember { SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date()) }
                    val dateText = remember { SimpleDateFormat("EEE, d MMM", Locale.ENGLISH).format(Date()) }
                    Text(
                        text = timeText,
                        color = OneUiText,
                        fontSize = 38.sp,
                        fontWeight = FontWeight.Light,
                        letterSpacing = (-1).sp
                    )
                    Text(
                        text = "$dateText  •  ${apps.size} apps",
                        color = OneUiSubtext,
                        fontSize = 13.sp
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(OneUiCard)
                        .border(1.dp, OneUiStroke, CircleShape)
                        .clickable { reloadKey++ }
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = "Refresh",
                        color = OneUiText,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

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
                            text = "Search apps or categories...",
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
                        text = "Clear",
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

            // Main Area: Either Search Grid or One UI 2-Column Folder Grid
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
                    items(foldersMap, key = { it.first }) { (folderName, folderApps) ->
                        OneUiFolderCard(
                            title = folderName,
                            apps = folderApps,
                            onOpenFolder = { openedFolder = folderName },
                            onQuickLaunch = { pkg -> openApp(context, pkg) }
                        )
                    }
                }
            }

            // One UI Bottom Dock (4 Favorite Apps)
            if (dockApps.isNotEmpty()) {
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
                    dockApps.forEach { app ->
                        Column(
                            modifier = Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .combinedClickable(
                                    onClick = { openApp(context, app.packageName) },
                                    onLongClick = { actionTargetApp = app }
                                )
                                .padding(horizontal = 8.dp, vertical = 2.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Image(
                                bitmap = app.icon,
                                contentDescription = app.label,
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(16.dp))
                            )
                        }
                    }
                }
            }
        }

        // Expanded One UI Full-Screen Folder Overlay
        val currentFolderApps = openedFolder?.let { name -> foldersMap.firstOrNull { it.first == name }?.second }
        AnimatedVisibility(
            visible = openedFolder != null && currentFolderApps != null,
            enter = fadeIn() + scaleIn(initialScale = 0.94f),
            exit = fadeOut() + scaleOut(targetScale = 0.94f)
        ) {
            if (openedFolder != null && currentFolderApps != null) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.88f))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { openedFolder = null }
                        .padding(horizontal = 20.dp, vertical = 36.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .fillMaxHeight(0.78f)
                            .clip(RoundedCornerShape(32.dp))
                            .background(OneUiCard)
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
                            Column {
                                Text(
                                    text = openedFolder!!,
                                    color = OneUiText,
                                    fontSize = 24.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "${currentFolderApps.size} apps  •  Hold icon to move",
                                    color = OneUiSubtext,
                                    fontSize = 12.sp
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(OneUiCardElevated)
                                    .clickable { openedFolder = null }
                                    .padding(horizontal = 14.dp, vertical = 7.dp)
                            ) {
                                Text(text = "Close", color = OneUiText, fontSize = 12.sp)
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
                                        openedFolder = null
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

        // Long-press App Action Sheet (Move Folder / App Info)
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
                            Text(text = "Current: ${target.folder}", color = OneUiSubtext, fontSize = 12.sp)
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    ActionRowButton(text = "Move to another folder") {
                        actionTargetApp = null
                        showMoveDialogFor = target
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    ActionRowButton(text = "App info & permissions") {
                        actionTargetApp = null
                        openAppDetails(context, target.packageName)
                    }
                }
            }
        }

        // Folder Picker Dialog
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
                        text = "Move \"${target.label}\" to",
                        color = OneUiText,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    LazyColumn(
                        modifier = Modifier.heightIn(max = 360.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(FOLDER_ORDER) { folderOption ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(if (folderOption == target.folder) OneUiAccent.copy(alpha = 0.2f) else OneUiCard)
                                    .clickable {
                                        saveCustomFolderOverride(context, target.packageName, folderOption)
                                        showMoveDialogFor = null
                                        reloadKey++
                                    }
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(text = folderOption, color = OneUiText, fontSize = 14.sp)
                                if (folderOption == target.folder) {
                                    Text(text = "Current", color = OneUiAccent, fontSize = 12.sp)
                                }
                            }
                        }
                    }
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

        // 3x2 Mini Icon Preview Grid inside Squircle Folder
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

private fun saveCustomFolderOverride(context: Context, packageName: String, folder: String) {
    context.getSharedPreferences("folder_overrides", Context.MODE_PRIVATE)
        .edit()
        .putString(packageName, folder)
        .apply()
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
    val overrides = getCustomFolderOverrides(context)
    val queryIntent = Intent(Intent.ACTION_MAIN, null).apply {
        addCategory(Intent.CATEGORY_LAUNCHER)
    }

    val activities = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        pm.queryIntentActivities(queryIntent, PackageManager.ResolveInfoFlags.of(0))
    } else {
        @Suppress("DEPRECATION")
        pm.queryIntentActivities(queryIntent, 0)
    }

    return activities
        .mapNotNull { info ->
            val pkg = info.activityInfo.packageName
            if (pkg == context.packageName) return@mapNotNull null

            val appInfo = info.activityInfo.applicationInfo
            val label = info.loadLabel(pm).toString()
            val icon = toImageBitmap(info.loadIcon(pm))
            val folder = overrides[pkg] ?: classifyApp(pkg, label, appInfo)

            AppEntry(
                label = label,
                packageName = pkg,
                folder = folder,
                icon = icon
            )
        }
        .distinctBy { it.packageName }
        .sortedBy { it.label.lowercase() }
}

private fun classifyApp(pkg: String, label: String, appInfo: ApplicationInfo): String {
    val p = pkg.lowercase()
    val l = label.lowercase()
    fun matches(vararg keys: String): Boolean = keys.any { p.contains(it) || l.contains(it) }

    // 1. AI Assistants & Models (Strict separation)
    if (matches("openai", "chatgpt", "anthropic", "claude", "deepseek", "gemini", "bard", "grok", "perplexity", "copilot", "polybuzz", "character.ai", "poe", "midjourney")) {
        return "AI"
    }

    // 2. Finance, Banking & Crypto (Checked BEFORE productivity fallback!)
    if (matches(
            "bank", "finans", "pay", "papara", "garanti", "akbank", "isbank", "iscep", "yapikredi",
            "ziraat", "enpara", "kuveyt", "iyzico", "exness", "metamask", "metatrader", "monero",
            "mukellef", "mükellef", "wallet", "crypto", "binance", "paribu", "btcturk", "midas", "tosla", "nays"
        )
    ) {
        return "Finance"
    }

    // 3. Browsers
    if (matches("chrome", "firefox", "torproject", "tor browser", "aloha", "brave", "opera", "edge", "vivaldi", "duckduckgo", "browser", "tarayici")) {
        return "Browsers"
    }

    // 4. Dev & Git
    if (matches("github", "gitnex", "labnex", "gitlab", "termux", "ssh", "code", "dev", "studio", "docker", "linux", "adb", "postman", "json", "apk", "fdroid", "f-droid")) {
        return "Dev & Git"
    }

    // 5. Government & Health
    if (matches("edevlet", "e-devlet", "enabiz", "e-nabız", "112", "acil", "saglik", "sağlık", "health", "mhrs", "kades", "uyap")) {
        return "Gov & Health"
    }

    // 6. Shopping & Travel
    if (matches("temu", "letgo", "enuygun", "trendyol", "hepsiburada", "amazon", "getir", "yemeksepeti", "sahibinden", "dolap", "n11", "migros", "shop", "store", "obilet", "thy", "pegasus", "uber", "bitaksi", "marti")) {
        return "Shopping & Travel"
    }

    // 7. Social & Communication (Including Turkish system Phone/SMS apps)
    if (matches(
            "whatsapp", "telegram", "discord", "instagram", "twitter", "x.com", "threads", "reddit",
            "messenger", "signal", "slack", "linkedin", "mail", "gmail", "outlook", "proton",
            "phone", "telefon", "contacts", "kişiler", "mms", "sms", "mesaj", "dialer", "meet", "zoom", "arayamaz"
        )
    ) {
        return "Social & Comm"
    }

    // 8. Media
    if (matches("youtube", "spotify", "netflix", "twitch", "kick", "vlc", "music", "müzik", "video", "gallery", "galeri", "camera", "kamera", "photo", "foto")) {
        return "Media"
    }

    // 9. Games
    if (appInfo.category == ApplicationInfo.CATEGORY_GAME || matches("game", "oyun", "snake", "smash", "minecraft", "pubg", "brawl", "clash")) {
        return "Games"
    }

    // 10. Android Category Fallback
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
