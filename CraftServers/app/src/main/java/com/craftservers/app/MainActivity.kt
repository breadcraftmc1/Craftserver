package com.craftservers.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.DataInputStream
import java.io.DataOutputStream
import java.net.InetSocketAddress
import java.net.InetAddress
import java.net.HttpURLConnection
import java.net.URL
import java.net.Socket
import android.graphics.BitmapFactory
import android.util.Base64
import org.json.JSONArray
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState

private val Bg = Color(0xFF07130F)
private val Panel = Color(0xD91B3029)
private val Green = Color(0xFF8DF5A2)
private val Muted = Color(0xFFB8CBC0)
private val GlassTop = Color(0x663B6654)
private val GlassBottom = Color(0x33243F35)

data class McServer(
    val id: Long,
    val name: String,
    val host: String,
    val port: Int = 25565,
    val online: Boolean = false,
    val players: Int = 0,
    val maxPlayers: Int = 0,
    val sample: List<String> = emptyList(),
    val motd: String = "",
    val checked: Boolean = false,
    val favicon: String? = null,
    val country: String? = null,
    val region: String? = null,
    val countryCode: String? = null
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val prefs = getSharedPreferences("craftservers", MODE_PRIVATE)
        setContent {
            var servers by remember {
                mutableStateOf(loadServers(prefs.getString("servers", "[]") ?: "[]"))
            }
            var showAdd by remember { mutableStateOf(false) }
            var selected by remember { mutableStateOf<McServer?>(null) }
            var busy by remember { mutableStateOf(false) }
            val scope = rememberCoroutineScope()
            val hazeState = rememberHazeState(blurEnabled = true)
            val serverListState = rememberLazyListState()

            fun save(list: List<McServer>) {
                servers = list
                prefs.edit().putString("servers", encodeServers(list)).apply()
            }
            fun refreshAll() {
                if (busy || servers.isEmpty()) return
                busy = true
                scope.launch {
                    val updated = withContext(Dispatchers.IO) {
                        servers.map { pingServer(it) }
                    }
                    save(updated)
                    busy = false
                }
            }

            LaunchedEffect(Unit) { refreshAll() }

            MaterialTheme(colorScheme = darkColorScheme(
                primary = Green, background = Bg, surface = Panel,
                onBackground = Color.White, onSurface = Color.White
            )) {
                Surface(Modifier.fillMaxSize(), color = Bg) {
                    Box(Modifier.fillMaxSize()) {
                        // This layer is the real backdrop source sampled by each glass surface.
                        Box(
                            Modifier.fillMaxSize()
                                .background(Brush.verticalGradient(listOf(Color(0xFF17382D), Color(0xFF07130F), Color(0xFF050B09))))
                                .hazeSource(hazeState)
                        ) {
                            Box(Modifier.align(Alignment.TopStart).offset(x = (-90).dp, y = 55.dp).size(280.dp)
                                .background(Brush.radialGradient(listOf(Color(0xAA45D889), Color(0x0045D889)), radius = 420f), RoundedCornerShape(180.dp)))
                            Box(Modifier.align(Alignment.BottomEnd).offset(x = 100.dp, y = (-80).dp).size(300.dp)
                                .background(Brush.radialGradient(listOf(Color(0x995B8BFF), Color(0x005B8BFF)), radius = 460f), RoundedCornerShape(180.dp)))
                            Box(Modifier.align(Alignment.CenterEnd).offset(x = 125.dp, y = (-100).dp).size(190.dp)
                                .background(Brush.radialGradient(listOf(Color(0x887CE8D2), Color(0x007CE8D2)), radius = 300f), RoundedCornerShape(120.dp)))
                        }
                        Column(Modifier.fillMaxSize().padding(horizontal = 18.dp)) {
                        Spacer(Modifier.height(22.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text("DREAM CITY", color = Green, fontSize = 13.sp, fontWeight = FontWeight.Bold, letterSpacing = 3.sp)
                                Text("Servers", color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.ExtraBold)
                            }
                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .hazeEffect(
                                    state = hazeState,
                                    style = HazeStyle(
                                        backgroundColor = Color(0x332D5145),
                                        tint = HazeTint(Color(0x22FFFFFF)),
                                        blurRadius = 18.dp,
                                        noiseFactor = 0.10f
                                    )
                                ).border(1.dp, Color(0x55FFFFFF), RoundedCornerShape(50)),
                                color = Color(0x332D5145),
                                shape = RoundedCornerShape(50)
                            ) {
                                TextButton(onClick = { refreshAll() }, enabled = !busy) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        GlassIconBadge(Icons.Filled.Refresh, "Refresh", Color.White, 34)
                                        Spacer(Modifier.width(6.dp))
                                        Text(if (busy) "Checking…" else "Refresh", color = Color.White)
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(18.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("YOUR SERVERS", color = Muted, fontSize = 12.sp, letterSpacing = 1.5.sp, modifier = Modifier.weight(1f))
                            Text("${servers.size} ADDED", color = Muted, fontSize = 11.sp)
                        }
                        Spacer(Modifier.height(10.dp))
                        if (servers.isEmpty()) {
                            Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    GlassIconBadge(Icons.Filled.Add, "Add server", Green, 64)
                                    Spacer(Modifier.height(8.dp))
                                    Text("No servers yet", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                                    Text("Add a Minecraft Java server to get started.", color = Muted, fontSize = 13.sp)
                                }
                            }
                        } else {
                            LazyColumn(state = serverListState, modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                itemsIndexed(servers, key = { _, server -> server.id }) { index, server ->
                                    ServerCard(
                                        server,
                                        hazeState = hazeState,
                                        onClick = {
                                            selected = server
                                            scope.launch {
                                                val geo = withContext(Dispatchers.IO) { lookupServerLocation(server.host) }
                                                val current = servers.firstOrNull { it.id == server.id } ?: server
                                                val updated = current.copy(country = geo?.first, region = geo?.second, countryCode = geo?.third)
                                                save(servers.map { if (it.id == server.id) updated else it })
                                                selected = updated
                                            }
                                        },
                                        onMoveUp = {
                                            if (index > 0) save(servers.toMutableList().apply {
                                                val item = removeAt(index)
                                                add(index - 1, item)
                                            })
                                        },
                                        onMoveDown = {
                                            if (index < servers.lastIndex) save(servers.toMutableList().apply {
                                                val item = removeAt(index)
                                                add(index + 1, item)
                                            })
                                        }
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        // Floating Telegram-inspired liquid-glass action dock.
                        Box(
                            Modifier.fillMaxWidth().padding(bottom = 10.dp)
                                .clip(RoundedCornerShape(28.dp))
                                .hazeEffect(
                                    state = hazeState,
                                    style = HazeStyle(
                                        backgroundColor = Color(0x5520342D),
                                        tint = HazeTint(Color(0x33FFFFFF)),
                                        blurRadius = 48.dp,
                                        noiseFactor = 0.20f
                                    )
                                )
                                .background(
                                    Brush.verticalGradient(
                                        listOf(Color(0x66FFFFFF), Color(0x332D5145), Color(0x5520342D))
                                    ),
                                    RoundedCornerShape(28.dp)
                                )
                                .border(
                                    1.dp,
                                    Brush.verticalGradient(listOf(Color(0xAAFFFFFF), Color(0x335D8B76))),
                                    RoundedCornerShape(28.dp)
                                )
                                .padding(8.dp)
                        ) {
                            Row(
                                Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    modifier = Modifier.weight(1f).clickable {
                                        scope.launch { serverListState.animateScrollToItem(0) }
                                    }.border(1.dp, Color(0x66FFFFFF), RoundedCornerShape(20.dp)),
                                    color = Color(0x22FFFFFF),
                                    shape = RoundedCornerShape(20.dp)
                                ) {
                                    Row(
                                        Modifier.padding(vertical = 13.dp),
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        GlassIconBadge(Icons.Filled.List, "My servers", Color.White, 32)
                                        Spacer(Modifier.width(8.dp))
                                        Text("MY SERVERS", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                    }
                                }
                                Surface(
                                    modifier = Modifier.weight(1.15f)
                                        .clickable { showAdd = true }
                                        .border(1.dp, Color(0x66FFFFFF), RoundedCornerShape(20.dp)),
                                    color = Color(0x6675D99A),
                                    shape = RoundedCornerShape(20.dp)
                                ) {
                                    Row(
                                        Modifier.padding(vertical = 13.dp),
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        GlassIconBadge(Icons.Filled.Add, "Add server", Color.White, 34)
                                        Spacer(Modifier.width(7.dp))
                                        Text("ADD SERVER", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        }
                    }
                }
            }

            if (showAdd) {
                AddServerDialog(
                    onDismiss = { showAdd = false },
                    onAdd = { name, host, port ->
                        val cleanHost = host.trim()
                        if (cleanHost.isNotEmpty()) {
                            val newServer = McServer(System.currentTimeMillis(), name.trim().ifBlank { cleanHost }, cleanHost, port)
                            save(servers + newServer)
                            showAdd = false
                            scope.launch {
                                val result = withContext(Dispatchers.IO) { pingServer(newServer) }
                                save(servers.map { if (it.id == result.id) result else it })
                            }
                        }
                    }
                )
            }

            BackHandler(selected != null) { selected = null }
            AnimatedVisibility(
                visible = selected != null,
                modifier = Modifier.fillMaxSize(),
                enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { it }) + fadeOut()
            ) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
                    Box(Modifier.fillMaxSize().background(Color(0x88000000)).clickable { selected = null })
                    selected?.let { server ->
                        ServerDetailsSheet(
                            server = servers.firstOrNull { it.id == server.id } ?: server,
                            hazeState = hazeState,
                            onDismiss = { selected = null },
                            onRefresh = {
                                scope.launch {
                                    val result = withContext(Dispatchers.IO) { pingServer(server) }
                                    save(servers.map { if (it.id == result.id) result else it })
                                    selected = result
                                }
                            },
                            onDelete = {
                                save(servers.filterNot { it.id == server.id })
                                selected = null
                            }
                        )
                    }
                }
            }
        }
    }
}


@Composable
private fun GlassIconBadge(
    imageVector: ImageVector,
    contentDescription: String,
    tint: Color,
    size: Int
) {
    Box(
        modifier = Modifier
            .size(size.dp)
            .clip(RoundedCornerShape(50))
            .background(
                Brush.linearGradient(
                    listOf(Color(0x66FFFFFF), Color(0x332D6650), Color(0x5530473D))
                )
            )
            .border(
                1.dp,
                Brush.linearGradient(listOf(Color(0xCCFFFFFF), Color(0x558FFFC2))),
                RoundedCornerShape(50)
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = imageVector,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size((size * 0.52f).dp)
        )
    }
}

@Composable
private fun ServerCard(server: McServer, hazeState: HazeState, onClick: () -> Unit, onMoveUp: () -> Unit, onMoveDown: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .hazeEffect(
                state = hazeState,
                style = HazeStyle(
                    backgroundColor = Color(0x55243F35),
                    tint = HazeTint(Color(0x55FFFFFF)),
                    blurRadius = 42.dp,
                    noiseFactor = 0.20f
                )
            )
            .background(Brush.linearGradient(listOf(Color(0x66FFFFFF), Color(0x332D6650), Color(0x6630473D))), RoundedCornerShape(24.dp))
            .border(1.4.dp, Brush.linearGradient(listOf(Color(0xDDFFFFFF), Color(0x668FFFC2), Color(0x447FB9FF))), RoundedCornerShape(24.dp))
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        shape = RoundedCornerShape(20.dp)
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ServerIcon(server.favicon, Modifier.size(52.dp))
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(server.name, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Text("${server.host}:${server.port}", color = Muted, fontSize = 12.sp)
                }
                StatusPill(server.online, server.checked)
            }
            Spacer(Modifier.height(15.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("PLAYERS", color = Muted, fontSize = 10.sp, letterSpacing = 1.sp)
                Spacer(Modifier.width(8.dp))
                Text(if (server.online) "${server.players}/${server.maxPlayers}" else "—", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.weight(1f))
                Text(if (server.online) "View details  →" else "Tap to view", color = Green, fontSize = 12.sp)
            }
            if (server.sample.isNotEmpty()) {
                Spacer(Modifier.height(9.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    server.sample.take(4).forEachIndexed { index, player ->
                        if (index > 0) Text(" • ", color = Muted, fontSize = 11.sp)
                        MinecraftNameText(player, 11)
                    }
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = onMoveUp, contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) { GlassIconBadge(Icons.Filled.ArrowUpward, "Move up", Muted, 30); Spacer(Modifier.width(4.dp)); Text("Move up", color = Muted, fontSize = 11.sp) }
                }
                TextButton(onClick = onMoveDown, contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) { GlassIconBadge(Icons.Filled.ArrowDownward, "Move down", Muted, 30); Spacer(Modifier.width(4.dp)); Text("Move down", color = Muted, fontSize = 11.sp) }
                }
            }
        }
    }
}

@Composable
private fun ServerIcon(dataUri: String?, modifier: Modifier = Modifier) {
    val bitmap: ImageBitmap? = remember(dataUri) {
        try {
            val encoded = dataUri?.substringAfter("base64,", "")?.takeIf { it.isNotBlank() }
            encoded?.let {
                val bytes = Base64.decode(it, Base64.DEFAULT)
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
            }
        } catch (_: Exception) { null }
    }
    Box(
        modifier.clip(RoundedCornerShape(14.dp)).background(Color(0xFF2C4932)),
        contentAlignment = Alignment.Center
    ) {
        if (bitmap != null) {
            Image(bitmap = bitmap, contentDescription = "Server icon", modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(14.dp)), contentScale = ContentScale.Crop)
        } else {
            Text("▦", color = Green, fontSize = 23.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun StatusPill(online: Boolean, checked: Boolean) {
    val color = if (online) Green else Muted
    Surface(color = color.copy(alpha = 0.13f), shape = RoundedCornerShape(50)) {
        Text(
            when { online -> "● ONLINE"; checked -> "● OFFLINE"; else -> "● NOT CHECKED" },
            color = color, fontSize = 9.sp, fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp)
        )
    }
}

@Composable
private fun AddServerDialog(onDismiss: () -> Unit, onAdd: (String, String, Int) -> Unit) {
    var name by remember { mutableStateOf("") }
    var host by remember { mutableStateOf("") }
    var port by remember { mutableStateOf("25565") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Panel,
        title = { Text("Add server", color = Color.White, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name, onValueChange = { name = it },
                    label = { Text("Server name (optional)", color = Color(0xFFD5E2D6)) },
                    singleLine = true, textStyle = androidx.compose.ui.text.TextStyle(color = Color.White),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White, unfocusedTextColor = Color.White,
                        focusedBorderColor = Green, unfocusedBorderColor = Color(0xFF91A394),
                        focusedLabelColor = Green, unfocusedLabelColor = Color(0xFFD5E2D6),
                        cursorColor = Green, focusedPlaceholderColor = Muted,
                        unfocusedPlaceholderColor = Muted
                    )
                )
                OutlinedTextField(
                    value = host, onValueChange = { host = it },
                    label = { Text("Server address / IP", color = Color(0xFFD5E2D6)) },
                    singleLine = true, placeholder = { Text("play.example.com", color = Muted) },
                    textStyle = androidx.compose.ui.text.TextStyle(color = Color.White),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White, unfocusedTextColor = Color.White,
                        focusedBorderColor = Green, unfocusedBorderColor = Color(0xFF91A394),
                        focusedLabelColor = Green, unfocusedLabelColor = Color(0xFFD5E2D6),
                        cursorColor = Green, focusedPlaceholderColor = Muted,
                        unfocusedPlaceholderColor = Muted
                    )
                )
                OutlinedTextField(
                    value = port, onValueChange = { port = it.filter(Char::isDigit).take(5) },
                    label = { Text("Port", color = Color(0xFFD5E2D6)) },
                    singleLine = true, textStyle = androidx.compose.ui.text.TextStyle(color = Color.White),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White, unfocusedTextColor = Color.White,
                        focusedBorderColor = Green, unfocusedBorderColor = Color(0xFF91A394),
                        focusedLabelColor = Green, unfocusedLabelColor = Color(0xFFD5E2D6),
                        cursorColor = Green
                    )
                )
                Text("For Minecraft Java Edition. Default port: 25565.", color = Muted, fontSize = 11.sp)
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val p = port.toIntOrNull() ?: 25565
                if (host.isNotBlank() && p in 1..65535) onAdd(name, host, p)
            }) { Text("ADD", color = Green, fontWeight = FontWeight.Bold) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("CANCEL", color = Muted) } }
    )
}

@Composable
private fun ServerDetailsSheet(
    server: McServer, hazeState: HazeState, onDismiss: () -> Unit, onRefresh: () -> Unit, onDelete: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth().fillMaxHeight(0.76f)
            .clip(RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp))
            .hazeEffect(
                state = hazeState,
                style = HazeStyle(
                    backgroundColor = Color(0x5520342D),
                    tint = HazeTint(Color(0x44FFFFFF)),
                    blurRadius = 52.dp,
                    noiseFactor = 0.22f
                )
            ),
        color = Color(0xB91B3029),
        shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, Brush.verticalGradient(listOf(Color(0xEEFFFFFF), Color(0x558FFFC2), Color(0x2230473D))))
    ) {
        Column(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0x44FFFFFF), Color(0x221D493A), Color(0x5530473D)))).padding(horizontal = 22.dp, vertical = 16.dp)) {
            Box(Modifier.width(42.dp).height(5.dp).align(Alignment.CenterHorizontally).background(Color(0xCCFFFFFF), RoundedCornerShape(50)))
            Spacer(Modifier.height(5.dp))
            Box(Modifier.fillMaxWidth().height(1.dp).background(Brush.horizontalGradient(listOf(Color.Transparent, Color(0x99FFFFFF), Color(0x55A4FFD0), Color.Transparent))))
            Spacer(Modifier.height(20.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                ServerIcon(server.favicon, Modifier.size(42.dp))
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(server.name, color = Color.White, fontWeight = FontWeight.Bold)
                    Text("${server.host}:${server.port}", color = Muted, fontSize = 12.sp)
                }
                StatusPill(server.online, server.checked)
            }
            Spacer(Modifier.height(18.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(server.countryCode?.takeIf { it.isNotBlank() }?.let { countryFlagEmoji(it) } ?: "🌐", fontSize = 28.sp)
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(server.country ?: "Country lookup pending…", color = Color.White, fontWeight = FontWeight.SemiBold)
                    Text(server.region ?: "Region not available yet", color = Muted, fontSize = 12.sp)
                }
            }
            Spacer(Modifier.height(16.dp))
            HorizontalDivider(color = Color(0x44FFFFFF))
            Spacer(Modifier.height(12.dp))
            Text(if (server.online) "${server.players} players online / ${server.maxPlayers} slots" else if (server.checked) "Server is offline or did not respond." else "Server has not been checked yet.", color = Color.White, fontSize = 14.sp)
            Spacer(Modifier.height(12.dp))
            Text("PLAYER SAMPLE", color = Muted, fontSize = 10.sp, letterSpacing = 1.3.sp)
            if (server.sample.isEmpty()) Text("No player names were provided by this server.", color = Muted, fontSize = 12.sp)
            else server.sample.take(12).forEach { player ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("●", color = Green, fontSize = 9.sp)
                    Spacer(Modifier.width(8.dp))
                    MinecraftNameText(player, 13)
                }
            }
            if (server.motd.isNotBlank()) MinecraftMotd(server.motd)
            Spacer(Modifier.weight(1f))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                TextButton(onClick = onDelete) { GlassIconBadge(Icons.Filled.Delete, "Delete", Color(0xFFFF7777), 30); Spacer(Modifier.width(4.dp)); Text("DELETE", color = Color(0xFFFF7777)) }
                Row {
                    TextButton(onClick = onRefresh) { GlassIconBadge(Icons.Filled.Refresh, "Refresh", Green, 30); Spacer(Modifier.width(5.dp)); Text("REFRESH", color = Green) }
                    TextButton(onClick = onDismiss) { GlassIconBadge(Icons.Filled.Close, "Close", Muted, 30); Spacer(Modifier.width(4.dp)); Text("CLOSE", color = Muted) }
                }
            }
        }
    }
}

private fun countryFlagEmoji(code: String): String =
    code.uppercase().take(2).map { char ->
        String(Character.toChars(0x1F1E6 + (char.code - 'A'.code)))
    }.joinToString("")

private fun lookupServerLocation(host: String): Triple<String, String, String>? {
    return try {
        val ip = InetAddress.getByName(host).hostAddress ?: return null
        val connection = (URL("https://ipwho.is/$ip").openConnection() as HttpURLConnection).apply {
            connectTimeout = 5000
            readTimeout = 5000
            requestMethod = "GET"
        }
        val json = connection.inputStream.bufferedReader().use { JSONObject(it.readText()) }
        connection.disconnect()
        if (!json.optBoolean("success", false)) null else Triple(
            json.optString("country").takeIf { it.isNotBlank() } ?: "Unknown country",
            json.optString("region").takeIf { it.isNotBlank() } ?: "",
            json.optString("country_code").takeIf { it.isNotBlank() } ?: ""
        )
    } catch (_: Exception) { null }
}

@Composable
private fun MinecraftMotd(raw: String) {
    val annotated = remember(raw) { parseMinecraftMotd(raw) }
    Surface(
        color = Color(0xCC263D32),
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = annotated,
            modifier = Modifier.padding(10.dp),
            fontSize = 12.sp,
            lineHeight = 18.sp,
            color = Color(0xFFE8F0E9)
        )
    }
}

@Composable
private fun MinecraftNameText(raw: String, size: Int) {
    Text(
        text = remember(raw) { parseMinecraftMotd(raw) },
        color = Color.White,
        fontSize = size.sp,
        maxLines = 1
    )
}

private data class MotdStyle(
    val color: Color = Color(0xFFE8F0E9),
    val bold: Boolean = false,
    val italic: Boolean = false,
    val underline: Boolean = false,
    val strike: Boolean = false
)

private fun parseMinecraftMotd(raw: String) = buildAnnotatedString {
    fun mcColor(name: String?): Color? {
        if (name == null) return null
        val named = mapOf(
            "black" to 0xFF000000, "dark_blue" to 0xFF0000AA,
            "dark_green" to 0xFF00AA00, "dark_aqua" to 0xFF00AAAA,
            "dark_red" to 0xFFAA0000, "dark_purple" to 0xFFAA00AA,
            "gold" to 0xFFFFAA00, "gray" to 0xFFAAAAAA,
            "dark_gray" to 0xFF555555, "blue" to 0xFF5555FF,
            "green" to 0xFF55FF55, "aqua" to 0xFF55FFFF,
            "red" to 0xFFFF5555, "light_purple" to 0xFFFF55FF,
            "yellow" to 0xFFFFFF55, "white" to 0xFFFFFFFF
        )
        named[name.lowercase()]?.let { return Color(it) }
        return try {
            val hex = name.removePrefix("#")
            if (hex.length == 6) Color(android.graphics.Color.parseColor("#$hex")) else null
        } catch (_: Exception) { null }
    }

    fun appendStyled(value: String, style: MotdStyle) {
        val decoration = when {
            style.underline && style.strike -> TextDecoration.combine(listOf(TextDecoration.Underline, TextDecoration.LineThrough))
            style.underline -> TextDecoration.Underline
            style.strike -> TextDecoration.LineThrough
            else -> null
        }
        withStyle(SpanStyle(
            color = style.color,
            fontWeight = if (style.bold) FontWeight.Bold else FontWeight.Normal,
            fontStyle = if (style.italic) androidx.compose.ui.text.font.FontStyle.Italic else androidx.compose.ui.text.font.FontStyle.Normal,
            textDecoration = decoration
        )) { append(value) }
    }

    fun walk(value: Any?, inherited: MotdStyle = MotdStyle()) {
        when (value) {
            null, JSONObject.NULL -> Unit
            is JSONObject -> {
                val style = inherited.copy(
                    color = mcColor(value.optString("color").takeIf { it.isNotBlank() }) ?: inherited.color,
                    bold = if (value.has("bold")) value.optBoolean("bold") else inherited.bold,
                    italic = if (value.has("italic")) value.optBoolean("italic") else inherited.italic,
                    underline = if (value.has("underlined")) value.optBoolean("underlined") else inherited.underline,
                    strike = if (value.has("strikethrough")) value.optBoolean("strikethrough") else inherited.strike
                )
                if (value.has("text")) appendStyled(value.optString("text"), style)
                val extra = value.optJSONArray("extra")
                if (extra != null) for (i in 0 until extra.length()) walk(extra.opt(i), style)
            }
            is JSONArray -> for (i in 0 until value.length()) walk(value.opt(i), inherited)
            else -> appendStyled(value.toString(), inherited)
        }
    }

    try {
        val trimmed = raw.trim()
        if (trimmed.startsWith("{") || trimmed.startsWith("[")) {
            val parsed: Any = if (trimmed.startsWith("{")) JSONObject(trimmed) else JSONArray(trimmed)
            walk(parsed)
        } else {
            // Also support legacy section-sign formatting in plain MOTD strings.
            val legacy = Regex("§([0-9a-fk-or])", RegexOption.IGNORE_CASE)
            var current = MotdStyle()
            var cursor = 0
            for (match in legacy.findAll(raw)) {
                if (match.range.first > cursor) appendStyled(raw.substring(cursor, match.range.first), current)
                val code = match.groupValues[1].lowercase()
                val colors = listOf("0" to "black", "1" to "dark_blue", "2" to "dark_green", "3" to "dark_aqua", "4" to "dark_red", "5" to "dark_purple", "6" to "gold", "7" to "gray", "8" to "dark_gray", "9" to "blue", "a" to "green", "b" to "aqua", "c" to "red", "d" to "light_purple", "e" to "yellow", "f" to "white")
                val colorName = colors.firstOrNull { it.first == code }?.second
                current = when {
                    colorName != null -> MotdStyle(color = mcColor(colorName) ?: Color.White)
                    code == "l" -> current.copy(bold = true)
                    code == "o" -> current.copy(italic = true)
                    code == "n" -> current.copy(underline = true)
                    code == "m" -> current.copy(strike = true)
                    code == "r" -> MotdStyle()
                    else -> current
                }
                cursor = match.range.last + 1
            }
            if (cursor < raw.length) appendStyled(raw.substring(cursor), current)
        }
    } catch (_: Exception) {
        append(raw)
    }
}

private fun pingServer(server: McServer): McServer {
    return try {
        val socket = Socket()
        socket.connect(InetSocketAddress(server.host, server.port), 3500)
        socket.soTimeout = 3500
        val out = DataOutputStream(socket.getOutputStream())
        val input = DataInputStream(socket.getInputStream())

        val hostBytes = server.host.toByteArray(Charsets.UTF_8)
        val handshake = java.io.ByteArrayOutputStream().apply {
            writeVarInt(0)
            writeVarInt(-1)
            writeVarInt(hostBytes.size)
            write(hostBytes)
            write((server.port shr 8) and 0xFF)
            write(server.port and 0xFF)
            writeVarInt(1)
        }.toByteArray()
        out.writeVarInt(handshake.size)
        out.write(handshake)
        out.writeVarInt(1)
        out.writeByte(0)
        out.flush()

        input.readVarInt() // packet length
        input.readVarInt() // packet id
        val jsonLength = input.readVarInt()
        if (jsonLength < 1 || jsonLength > 2_000_000) throw IllegalStateException("Invalid status response")
        val bytes = ByteArray(jsonLength)
        input.readFully(bytes)
        socket.close()

        val root = JSONObject(String(bytes, Charsets.UTF_8))
        val players = root.optJSONObject("players") ?: JSONObject()
        val sampleJson = players.optJSONArray("sample") ?: JSONArray()
        val names = mutableListOf<String>()
        for (i in 0 until sampleJson.length()) {
            val name = sampleJson.optJSONObject(i)?.optString("name").orEmpty()
            if (name.isNotBlank()) names.add(name)
        }
        // Keep the complete chat component tree: Minecraft MOTDs can contain
        // nested extra components and per-component colors/styles.
        val motd = root.opt("description")?.let { desc ->
            if (desc is JSONObject || desc is JSONArray) desc.toString() else desc.toString()
        }.orEmpty()
        server.copy(
            online = true,
            players = players.optInt("online", 0),
            maxPlayers = players.optInt("max", 0),
            sample = names,
            motd = motd,
            checked = true,
            favicon = root.optString("favicon").takeIf { it.startsWith("data:image") }
        )
    } catch (_: Exception) {
        server.copy(online = false, checked = true, players = 0, maxPlayers = 0, sample = emptyList())
    }
}

private fun DataOutputStream.writeVarInt(value: Int) {
    var v = value
    while (true) {
        if ((v and -128) == 0) { writeByte(v); return }
        writeByte((v and 127) or 128)
        v = v ushr 7
    }
}
private fun java.io.ByteArrayOutputStream.writeVarInt(value: Int) {
    var v = value
    while (true) {
        if ((v and -128) == 0) { write(v); return }
        write((v and 127) or 128)
        v = v ushr 7
    }
}
private fun DataInputStream.readVarInt(): Int {
    var result = 0
    var count = 0
    while (true) {
        val read = readUnsignedByte()
        result = result or ((read and 0x7F) shl (7 * count))
        count++
        if (count > 5) throw IllegalStateException("VarInt too big")
        if ((read and 0x80) == 0) return result
    }
}

private fun encodeServers(list: List<McServer>): String {
    val array = JSONArray()
    list.forEach {
        array.put(JSONObject().put("id", it.id).put("name", it.name).put("host", it.host).put("port", it.port).put("favicon", it.favicon ?: JSONObject.NULL).put("country", it.country ?: JSONObject.NULL).put("region", it.region ?: JSONObject.NULL).put("countryCode", it.countryCode ?: JSONObject.NULL))
    }
    return array.toString()
}
private fun loadServers(raw: String): List<McServer> {
    return try {
        val array = JSONArray(raw)
        (0 until array.length()).mapNotNull { i ->
            val obj = array.optJSONObject(i) ?: return@mapNotNull null
            McServer(
                id = obj.optLong("id", i.toLong()),
                name = obj.optString("name"),
                host = obj.optString("host"),
                port = obj.optInt("port", 25565),
                favicon = if (obj.isNull("favicon")) null else obj.optString("favicon").takeIf { it.startsWith("data:image") },
                country = if (obj.isNull("country")) null else obj.optString("country"),
                region = if (obj.isNull("region")) null else obj.optString("region"),
                countryCode = if (obj.isNull("countryCode")) null else obj.optString("countryCode")
            )
        }
    } catch (_: Exception) { emptyList() }
}
