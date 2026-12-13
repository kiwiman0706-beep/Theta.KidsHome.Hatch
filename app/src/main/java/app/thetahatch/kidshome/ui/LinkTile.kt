package app.thetahatch.kidshome.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.thetahatch.kidshome.data.Tile
import app.thetahatch.kidshome.data.TileType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID

/** ページ の なまえ と アイコン（og:image・apple-touch-icon・favicon） */
private class PageInfo(val title: String?, val icon: Bitmap?, val finalUrl: String)

private fun fetchPage(raw: String): PageInfo {
    fun open(u: String): HttpURLConnection = (URL(u).openConnection() as HttpURLConnection).apply {
        connectTimeout = 8000; readTimeout = 8000; instanceFollowRedirects = true
        setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 14) KidsHome")
    }
    val c = open(raw)
    val html = runCatching { c.inputStream.use { it.readBytes().decodeToString().take(300_000) } }.getOrDefault("")
    val final = c.url.toString()
    fun meta(attr: String, v: String) = Regex("""<meta[^>]+$attr=["']$v["'][^>]*>""", RegexOption.IGNORE_CASE).find(html)?.value
        ?.let { Regex("""content=["']([^"']+)["']""", RegexOption.IGNORE_CASE).find(it)?.groupValues?.get(1) }
    val title = meta("property", "og:title") ?: Regex("<title[^>]*>([^<]+)</title>", RegexOption.IGNORE_CASE).find(html)?.groupValues?.get(1)
    val links = Regex("""<link[^>]+rel=["']([^"']*icon[^"']*)["'][^>]*>""", RegexOption.IGNORE_CASE).findAll(html)
        .mapNotNull { m -> Regex("""href=["']([^"']+)["']""", RegexOption.IGNORE_CASE).find(m.value)?.groupValues?.get(1)?.let { m.groupValues[1].lowercase() to it } }
        .sortedBy { (rel, _) -> if ("apple" in rel) 0 else 1 }.map { it.second }.toList()
    val cands = links + listOfNotNull(meta("property", "og:image")) + "/favicon.ico"
    val icon = cands.asSequence().mapNotNull { h ->
        runCatching {
            val u = URL(URL(final), android.text.Html.fromHtml(h, 0).toString()).toString()
            open(u).inputStream.use { BitmapFactory.decodeStream(it) }
        }.getOrNull()?.takeIf { it.width >= 16 }
    }.firstOrNull()
    return PageInfo(title?.let { android.text.Html.fromHtml(it, 0).toString().trim() }, icon, final)
}

private fun saveIcon(context: Context, b: Bitmap): String {
    val dir = File(context.filesDir, "tileicons").apply { mkdirs() }
    val name = UUID.randomUUID().toString() + ".png"
    val side = minOf(b.width, b.height)
    val sq = Bitmap.createBitmap(b, (b.width - side) / 2, (b.height - side) / 2, side, side)
    File(dir, name).outputStream().use { Bitmap.createScaledBitmap(sq, 192, 192, true).compress(Bitmap.CompressFormat.PNG, 100, it) }
    return name
}

/**
 * 🔗 QR で よんだ ページ を ホーム の タイル に（おうち の ひと が たしかめて から）。
 * ページ の なまえ と アイコン を とって きて、なまえ・えもじ・ロック を えらぶ。
 */
@Composable
fun LinkTileDialog(raw: String, onDismiss: () -> Unit, onAdd: (Tile) -> Unit) {
    val context = LocalContext.current
    val isWeb = raw.startsWith("http://", true) || raw.startsWith("https://", true)
    var info by remember { mutableStateOf<PageInfo?>(null) }
    var loading by remember { mutableStateOf(isWeb) }
    var label by remember { mutableStateOf("") }
    var emoji by remember { mutableStateOf("🔗") }
    var useIcon by remember { mutableStateOf(true) }
    var lockable by remember { mutableStateOf(false) }
    LaunchedEffect(raw) {
        if (!isWeb) return@LaunchedEffect
        val p = withContext(Dispatchers.IO) { runCatching { fetchPage(raw) }.getOrNull() }
        info = p; loading = false
        if (label.isEmpty()) label = p?.title?.take(14).orEmpty()
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("🔗 リンク を ホーム に") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (!isWeb) {
                    Text("この QR は ページ の アドレス では ありません：\n$raw", fontSize = 14.sp)
                    return@Column
                }
                val host = android.net.Uri.parse(info?.finalUrl ?: raw).host.orEmpty()
                Text("ひらく ページ：$host", fontSize = 15.sp)
                Text(info?.finalUrl ?: raw, fontSize = 11.sp, color = Color.Gray, maxLines = 2)
                Text("あやしい ページ で ない か、いちど おうち の ひと が たしかめて ください。", fontSize = 12.sp, color = Color(0xFFB0004D))
                if (loading) Text("ページ を しらべて います…", fontSize = 13.sp)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    val ic = info?.icon
                    Box(Modifier.size(64.dp).clip(RoundedCornerShape(14.dp)).background(Color(0xFFF2EEF5)), contentAlignment = Alignment.Center) {
                        if (ic != null && useIcon) Image(ic.asImageBitmap(), null, Modifier.size(56.dp)) else Text(emoji, fontSize = 34.sp)
                    }
                    if (ic != null) Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = 8.dp)) {
                        Checkbox(useIcon, { useIcon = it }); Text("ページ の アイコン を つかう", fontSize = 13.sp)
                    }
                }
                OutlinedTextField(label, { label = it.take(20) }, label = { Text("なまえ") }, singleLine = true, modifier = Modifier.width(360.dp))
                Row {
                    listOf("🔗", "🎮", "🎀", "🐰", "⭐", "🎬", "📖", "🎵").forEach { e ->
                        FilterChip(selected = emoji == e, onClick = { emoji = e; useIcon = false }, label = { Text(e, fontSize = 18.sp) }, modifier = Modifier.padding(end = 4.dp))
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(lockable, { lockable = it })
                    Text("ゲーム・どうが として「どうがロック」中 は ひらけない よう に する", fontSize = 13.sp)
                }
            }
        },
        confirmButton = {
            if (isWeb) TextButton(enabled = !loading && label.isNotBlank(), onClick = {
                val iconName = info?.icon?.takeIf { useIcon }?.let { runCatching { saveIcon(context, it) }.getOrNull() }
                onAdd(Tile(type = TileType.LINK, label = label.trim(), url = info?.finalUrl ?: raw, emoji = emoji, isVideo = lockable, icon = iconName))
            }) { Text("ホーム に ふやす") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("やめる") } },
    )
}
