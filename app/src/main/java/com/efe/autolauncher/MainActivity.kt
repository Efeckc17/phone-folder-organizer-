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
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val BgBlack = Color(0xFF09090B)
private val SurfaceCard = Color(0xFF111114)
private val BorderHairline = Color(0xFF222227)
private val TextPrimary = Color(0xFFF4F4F5)
private val TextMuted = Color(0xFF71717A)
private val AccentSilver = Color(0xFFE4E4E7)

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
            BackHandler(enabled = true) {}
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = BgBlack
            ) {
                LauncherHome()
            }
        }
    }
}

@Composable
fun LauncherHome() {
    val context = LocalContext.current
    var query by remember { mutableStateOf("") }
    var reloadKey by remember { mutableIntStateOf(0) }

    val apps = remember(reloadKey) { scanAndOrganizeApps(context) }

    val visibleApps = remember(apps, query) {
        if (query.isBlank()) apps
        else apps.filter {
            it.label.contains(query, ignoreCase = true) ||
                it.folder.contains(query, ignoreCase = true)
        }
    }

    val folders = remember(visibleApps) {
        val priority = listOf(
            "Communication",
            "Dev & Tools",
            "Finance",
            "Media",
            "Shopping",
            "Navigation",
            "Games",
            "System & Other"
        )
        visibleApps
            .groupBy { it.folder }
            .toList()
            .sortedBy { (name, _) ->
                val idx = priority.indexOf(name)
                if (idx == -1) 99 else idx
            }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp)
    ) {
        Spacer(modifier = Modifier.height(14.dp))

        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = "APPS",
                    color = TextPrimary,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 1.5.sp,
                    fontFamily = FontFamily.Monospace
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "${apps.size} installed / ${folders.size} folders",
                    color = TextMuted,
                    fontSize = 12.sp,
                    fontFamily = FontFamily.Monospace
                )
            }

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(SurfaceCard)
                    .border(1.dp, BorderHairline, RoundedCornerShape(8.dp))
                    .clickable { reloadKey++ }
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Text(
                    text = "RESCAN",
                    color = AccentSilver,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    fontFamily = FontFamily.Monospace
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Search input
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(SurfaceCard)
                .border(1.dp, BorderHairline, RoundedCornerShape(10.dp))
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = ">",
                color = TextMuted,
                fontSize = 14.sp,
                fontFamily = FontFamily.Monospace
            )
            Spacer(modifier = Modifier.width(8.dp))
            Box(modifier = Modifier.weight(1f)) {
                if (query.isEmpty()) {
                    Text(
                        text = "Filter apps or folders...",
                        color = TextMuted,
                        fontSize = 14.sp
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = { query = it },
                    singleLine = true,
                    textStyle = TextStyle(
                        color = TextPrimary,
                        fontSize = 14.sp
                    ),
                    cursorBrush = SolidColor(AccentSilver),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (query.isNotEmpty()) {
                Text(
                    text = "CLEAR",
                    color = TextMuted,
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                    modifier = Modifier
                        .clickable { query = "" }
                        .padding(start = 8.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Folder list
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(bottom = 28.dp)
        ) {
            items(folders, key = { it.first }) { (folderName, itemsInFolder) ->
                FolderSection(
                    title = folderName,
                    apps = itemsInFolder,
                    forceOpen = query.isNotBlank(),
                    onLaunch = { pkg -> openApp(context, pkg) },
                    onAppInfo = { pkg -> openAppDetails(context, pkg) }
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FolderSection(
    title: String,
    apps: List<AppEntry>,
    forceOpen: Boolean,
    onLaunch: (String) -> Unit,
    onAppInfo: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(true) }
    val isOpen = if (forceOpen) true else expanded

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(SurfaceCard)
            .border(1.dp, BorderHairline, RoundedCornerShape(12.dp))
            .padding(12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { expanded = !expanded }
                .padding(bottom = if (isOpen) 12.dp else 0.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = title.uppercase(),
                    color = TextPrimary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 1.sp,
                    fontFamily = FontFamily.Monospace
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "[${apps.size}]",
                    color = TextMuted,
                    fontSize = 12.sp,
                    fontFamily = FontFamily.Monospace
                )
            }
            Text(
                text = if (isOpen) "-" else "+",
                color = TextMuted,
                fontSize = 16.sp,
                fontFamily = FontFamily.Monospace
            )
        }

        AnimatedVisibility(
            visible = isOpen,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                apps.chunked(4).forEach { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        row.forEach { app ->
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .combinedClickable(
                                        onClick = { onLaunch(app.packageName) },
                                        onLongClick = { onAppInfo(app.packageName) }
                                    )
                                    .padding(vertical = 4.dp, horizontal = 2.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Image(
                                    bitmap = app.icon,
                                    contentDescription = app.label,
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = app.label,
                                    color = AccentSilver,
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                        repeat(4 - row.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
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
            val folder = classifyApp(pkg, label, appInfo)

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

    when {
        listOf("bank", "finans", "pay", "papara", "garanti", "akbank", "isbank", "yapikredi", "ziraat", "enpara", "wallet", "crypto", "binance").any { p.contains(it) || l.contains(it) } ->
            return "Finance"
        listOf("termux", "git", "ssh", "code", "dev", "studio", "docker", "linux", "adb", "postman", "json", "calc", "authenticator", "2fa", "vpn", "cloudflare", "terminal").any { p.contains(it) || l.contains(it) } ->
            return "Dev & Tools"
        listOf("whatsapp", "telegram", "discord", "instagram", "twitter", "x.com", "reddit", "messenger", "signal", "slack", "mail", "gmail", "outlook", "phone", "contacts", "mms", "dialer").any { p.contains(it) || l.contains(it) } ->
            return "Communication"
        listOf("trendyol", "hepsiburada", "amazon", "getir", "yemeksepeti", "sahibinden", "dolap", "n11", "migros", "shop", "store").any { p.contains(it) || l.contains(it) } ->
            return "Shopping"
        listOf("youtube", "spotify", "netflix", "twitch", "kick", "vlc", "music", "video", "gallery", "camera", "photo").any { p.contains(it) || l.contains(it) } ->
            return "Media"
        listOf("maps", "uber", "bitaksi", "marti", "moovit", "navig", "waze").any { p.contains(it) || l.contains(it) } ->
            return "Navigation"
    }

    return when (appInfo.category) {
        ApplicationInfo.CATEGORY_GAME -> "Games"
        ApplicationInfo.CATEGORY_SOCIAL -> "Communication"
        ApplicationInfo.CATEGORY_AUDIO, ApplicationInfo.CATEGORY_VIDEO, ApplicationInfo.CATEGORY_IMAGE -> "Media"
        ApplicationInfo.CATEGORY_MAPS -> "Navigation"
        ApplicationInfo.CATEGORY_PRODUCTIVITY -> "Dev & Tools"
        else -> "System & Other"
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
