package com.lucksoy.assistant

import android.Manifest
import android.app.role.RoleManager
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.os.Build
import android.provider.Settings
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.ClickableText
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import kotlinx.coroutines.launch
import java.util.Locale

private val Ink = Color(0xFF080A16)
private val Panel = Color(0xFF151A30)
private val PanelLight = Color(0xFF202642)
private val Purple = Color(0xFF9B78FF)
private val Blue = Color(0xFF55C7FF)
private val TextMain = Color(0xFFF4F2FF)
private val TextMuted = Color(0xFFA6AAC4)
private val Green = Color(0xFF83E6C0)

class MainActivity : ComponentActivity() {
    private var launchVoiceOnOpen by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.statusBarColor = android.graphics.Color.TRANSPARENT
        window.navigationBarColor = android.graphics.Color.TRANSPARENT
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = false
            isAppearanceLightNavigationBars = false
        }
        launchVoiceOnOpen = intent.getBooleanExtra(EXTRA_START_VOICE, false)
        setContent {
            LucksoyApp(
                launchVoiceOnOpen = launchVoiceOnOpen,
                onVoiceStartConsumed = { launchVoiceOnOpen = false }
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        launchVoiceOnOpen = intent.getBooleanExtra(EXTRA_START_VOICE, false)
    }

    companion object {
        const val EXTRA_START_VOICE = "com.lucksoy.assistant.START_VOICE"
    }
}

@Composable
private fun LucksoyApp(launchVoiceOnOpen: Boolean, onVoiceStartConsumed: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val keyStore = remember(context) { SecureKeyStore(context) }
    val ttsReference = remember { arrayOfNulls<TextToSpeech>(1) }
    DisposableEffect(context) {
        val engine = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                ttsReference[0]?.language = Locale("pt", "BR")
            }
        }
        ttsReference[0] = engine
        onDispose {
            engine.stop()
            engine.shutdown()
            ttsReference[0] = null
        }
    }
    val preferences = remember(context) {
        context.getSharedPreferences("lucksoy_preferences", android.content.Context.MODE_PRIVATE)
    }
    var selectedTab by remember { mutableIntStateOf(0) }
    var input by remember { mutableStateOf("") }
    var modelName by remember { mutableStateOf(preferences.getString("model", AiGateway.DEFAULT_MODEL) ?: AiGateway.DEFAULT_MODEL) }
    var webSearchEnabled by remember { mutableStateOf(preferences.getBoolean("web_search", false)) }
    var hasApiKey by remember { mutableStateOf(keyStore.readApiKey().isNotBlank()) }
    var assistantIsDefault by remember { mutableStateOf(isLucksoyDefaultAssistant(context)) }
    var isSending by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    var apiKeyDraft by remember { mutableStateOf("") }
    var modelDraft by remember { mutableStateOf(modelName) }
    var webSearchDraft by remember { mutableStateOf(webSearchEnabled) }
    var revealKey by remember { mutableStateOf(false) }
    var modelMenuExpanded by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()

    val messages = remember(context) {
        mutableStateListOf<ChatMessage>().apply {
            addAll(ChatHistoryStore.load(context))
            if (isEmpty()) add(ChatMessage("Oi! Eu sou a Lucksoy.\nSua assistente pessoal está pronta. Como posso ajudar?", false))
        }
    }

    fun persistRecentMessages() {
        while (messages.size > 80) messages.removeAt(0)
        ChatHistoryStore.save(context, messages.toList())
    }

    fun addAssistantMessage(text: String, speak: Boolean = false) {
        messages.add(ChatMessage(text, false))
        persistRecentMessages()
        if (speak) ttsReference[0]?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "lucksoy-auto-response")
    }

    fun submitText(raw: String, speakAnswer: Boolean = false) {
        val value = raw.trim()
        if (value.isBlank() || isSending) return
        messages.add(ChatMessage(value, true))
        persistRecentMessages()
        input = ""

        val memoryResponse = UserMemoryStore.handleCommand(context, value)
        if (memoryResponse != null) {
            addAssistantMessage(memoryResponse, speak = speakAnswer)
            return
        }

        when (val action = AndroidActionRouter.handle(context, value)) {
            is LocalActionResult.Done -> {
                addAssistantMessage(action.message, speak = speakAnswer)
                return
            }
            is LocalActionResult.NeedsSetup -> {
                addAssistantMessage(action.message, speak = speakAnswer)
                return
            }
            is LocalActionResult.Failed -> {
                addAssistantMessage(action.message, speak = speakAnswer)
                return
            }
            LocalActionResult.NotHandled -> Unit
        }

        val apiKey = keyStore.readApiKey()
        if (apiKey.isBlank()) {
            addAssistantMessage("Para conversar com a IA de verdade, adicione sua chave de API em Configurações. A chave fica criptografada no armazenamento seguro do Android.", speak = speakAnswer)
            return
        }

        isSending = true
        val agent = AgentCatalog.choose(value)
        scope.launch {
            try {
                val answer = AiGateway().reply(
                    apiKey = apiKey,
                    model = modelName,
                    agent = agent,
                    history = messages.toList(),
                    webSearchEnabled = webSearchEnabled,
                    memoryNotes = UserMemoryStore.notes(context)
                )
                addAssistantMessage(answer, speak = speakAnswer)
            } catch (error: Exception) {
                addAssistantMessage(error.message ?: "Não consegui completar a resposta. Tente novamente.", speak = speakAnswer)
            } finally {
                isSending = false
            }
        }
    }

    val voiceLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val spoken = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
        if (!spoken.isNullOrBlank()) submitText(spoken, speakAnswer = true)
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) launchVoice(context) { voiceLauncher.launch(it) }
        else Toast.makeText(context, "Permissão de microfone negada.", Toast.LENGTH_SHORT).show()
    }

    val assistantRoleLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        assistantIsDefault = isLucksoyDefaultAssistant(context)
        Toast.makeText(
            context,
            if (assistantIsDefault) "Lucksoy definida como assistente digital." else "A Lucksoy não foi selecionada como assistente.",
            Toast.LENGTH_LONG
        ).show()
    }

    fun requestAssistantRole() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val roleManager = context.getSystemService(RoleManager::class.java)
            if (roleManager != null && roleManager.isRoleAvailable(RoleManager.ROLE_ASSISTANT)) {
                if (roleManager.isRoleHeld(RoleManager.ROLE_ASSISTANT)) {
                    assistantIsDefault = true
                    Toast.makeText(context, "A Lucksoy já é sua assistente padrão.", Toast.LENGTH_SHORT).show()
                } else {
                    assistantRoleLauncher.launch(roleManager.createRequestRoleIntent(RoleManager.ROLE_ASSISTANT))
                }
            } else openVoiceInputSettings(context)
        } else openVoiceInputSettings(context)
    }

    LaunchedEffect(launchVoiceOnOpen) {
        if (launchVoiceOnOpen) {
            onVoiceStartConsumed()
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
                launchVoice(context) { voiceLauncher.launch(it) }
            } else permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    LaunchedEffect(messages.size, isSending) {
        val lastIndex = messages.lastIndex + if (isSending) 1 else 0
        if (lastIndex >= 0) listState.animateScrollToItem(lastIndex)
    }

    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Purple,
            secondary = Blue,
            background = Ink,
            surface = Panel,
            onBackground = TextMain,
            onSurface = TextMain
        )
    ) {
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(listOf(Color(0xFF17112F), Ink, Color(0xFF070B16)))
            )
        ) {
            Column(
                Modifier.fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .imePadding()
                    .padding(horizontal = 16.dp)
            ) {
                Spacer(Modifier.height(18.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    val logoGlow = rememberInfiniteTransition(label = "lucksoyLogoGlow")
                    val haloAlpha by logoGlow.animateFloat(
                        initialValue = 0.16f,
                        targetValue = 0.46f,
                        animationSpec = infiniteRepeatable(
                            animation = tween(1_700, easing = FastOutSlowInEasing),
                            repeatMode = RepeatMode.Reverse
                        ),
                        label = "logoHalo"
                    )
                    Box(Modifier.size(52.dp), contentAlignment = Alignment.Center) {
                        Box(
                            Modifier.size(52.dp).background(
                                Brush.radialGradient(
                                    listOf(Purple.copy(alpha = haloAlpha), Blue.copy(alpha = haloAlpha * 0.35f), Color.Transparent)
                                ),
                                CircleShape
                            )
                        )
                        Image(
                            painter = painterResource(R.drawable.lucksoy_mascot),
                            contentDescription = "Mascote oficial da Lucksoy",
                            modifier = Modifier.size(46.dp).clip(CircleShape)
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("lucksoy", color = TextMain, fontSize = 25.sp, fontWeight = FontWeight.Bold)
                        Text("SUA ASSISTENTE PESSOAL", color = TextMuted, fontSize = 9.sp, letterSpacing = 1.8.sp)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(if (hasApiKey) "● CHAVE SALVA" else "○ CONFIGURAR IA", color = if (hasApiKey) Green else TextMuted, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                        TextButton(onClick = {
                            apiKeyDraft = ""
                            modelDraft = modelName
                            webSearchDraft = webSearchEnabled
                            showSettings = true
                        }, contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp)) {
                            Text("Configurações  ⚙", color = Purple, fontSize = 11.sp)
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
                Row(
                    Modifier.fillMaxWidth().background(Color(0x55151A30), RoundedCornerShape(30.dp)).padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    NavPill("Conversa", selectedTab == 0, Modifier.weight(1f)) { selectedTab = 0 }
                    NavPill("Agentes", selectedTab == 1, Modifier.weight(1f)) { selectedTab = 1 }
                    NavPill("Ajustes", selectedTab == 2, Modifier.weight(1f)) {
                        selectedTab = 2
                        modelDraft = modelName
                        webSearchDraft = webSearchEnabled
                    }
                }
                Spacer(Modifier.height(14.dp))

                when (selectedTab) {
                    0 -> {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text("Seu espaço", color = TextMain, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                                Text("Privado neste aparelho · histórico local", color = TextMuted, fontSize = 11.sp)
                            }
                            TextButton(onClick = {
                                messages.clear()
                                messages.add(ChatMessage("Conversa limpa. Vamos começar de novo?", false))
                                ChatHistoryStore.clear(context)
                                persistRecentMessages()
                            }) { Text("Limpar", color = Purple) }
                        }
                        LazyColumn(
                            state = listState,
                            modifier = Modifier.weight(1f).fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            contentPadding = PaddingValues(top = 8.dp, bottom = 14.dp)
                        ) {
                            items(messages) { message ->
                                MessageBubble(message) {
                                    val engine = ttsReference[0]
                                    if (engine != null) {
                                        engine.speak(message.text, TextToSpeech.QUEUE_FLUSH, null, "lucksoy-message")
                                    } else {
                                        Toast.makeText(context, "Voz ainda não está pronta.", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            }
                            if (isSending) {
                                item {
                                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(8.dp)) {
                                        CircularProgressIndicator(Modifier.size(16.dp), color = Blue, strokeWidth = 2.dp)
                                        Spacer(Modifier.width(10.dp))
                                        Text("A Lucksoy está pensando…", color = TextMuted, fontSize = 12.sp)
                                    }
                                }
                            }
                        }
                        Row(
                            Modifier.fillMaxWidth().padding(bottom = 12.dp)
                                .background(Panel, RoundedCornerShape(24.dp)).padding(7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = input,
                                onValueChange = { input = it },
                                modifier = Modifier.weight(1f),
                                placeholder = { Text("Fale com a Lucksoy…", color = TextMuted, fontSize = 13.sp) },
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = Color.Transparent,
                                    unfocusedBorderColor = Color.Transparent,
                                    focusedTextColor = TextMain,
                                    unfocusedTextColor = TextMain,
                                    cursorColor = Purple
                                ),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                                maxLines = 4
                            )
                            IconButton(
                                enabled = !isSending,
                                onClick = {
                                    if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
                                        launchVoice(context) { voiceLauncher.launch(it) }
                                    } else permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                }
                            ) { MicGlyph() }
                            IconButton(
                                enabled = input.isNotBlank() && !isSending,
                                onClick = { submitText(input) },
                                modifier = Modifier.background(
                                    Brush.linearGradient(listOf(Purple, Blue)), CircleShape
                                )
                            ) {
                                SendGlyph()
                            }
                        }
                    }
                    1 -> AgentScreen()
                    else -> SettingsScreen(
                        hasApiKey = hasApiKey,
                        modelName = modelName,
                        webSearchEnabled = webSearchEnabled,
                        isDefaultAssistant = assistantIsDefault,
                        onSetAssistant = { requestAssistantRole() },
                        onOpenSettings = {
                            apiKeyDraft = ""
                            modelDraft = modelName
                            webSearchDraft = webSearchEnabled
                            showSettings = true
                        },
                        onOpenApiKeys = {
                            try {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://platform.openai.com/api-keys")))
                            } catch (_: Exception) {
                                Toast.makeText(context, "Não foi possível abrir o navegador.", Toast.LENGTH_SHORT).show()
                            }
                        }
                    )
                }
            }
        }

        if (showSettings) {
            AlertDialog(
                onDismissRequest = { showSettings = false },
                containerColor = Panel,
                title = { Text("Configurar inteligência", color = TextMain, fontWeight = FontWeight.Bold) },
                text = {
                    Column(
                        Modifier.heightIn(max = 380.dp).verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            "A Lucksoy usa a API da OpenAI para responder. Essa API é cobrada separadamente do ChatGPT.",
                            color = TextMuted,
                            fontSize = 12.sp
                        )
                        OutlinedTextField(
                            value = apiKeyDraft,
                            onValueChange = { apiKeyDraft = it },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("Chave de API") },
                            placeholder = { Text(if (hasApiKey) "Chave salva · digite para substituir" else "sk-…") },
                            singleLine = true,
                            visualTransformation = if (revealKey) VisualTransformation.None else PasswordVisualTransformation(),
                            trailingIcon = {
                                TextButton(onClick = { revealKey = !revealKey }) {
                                    Text(if (revealKey) "Ocultar" else "Mostrar", color = Purple)
                                }
                            }
                        )
                        Text("Modelo de inteligência", color = TextMuted, fontSize = 11.sp)
                        Box {
                            OutlinedButton(
                                onClick = { modelMenuExpanded = true },
                                modifier = Modifier.fillMaxWidth(),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = TextMain)
                            ) {
                                Text(modelDisplayName(modelDraft), modifier = Modifier.weight(1f))
                                Text("⌄", color = Blue, fontSize = 18.sp)
                            }
                            DropdownMenu(
                                expanded = modelMenuExpanded,
                                onDismissRequest = { modelMenuExpanded = false },
                                modifier = Modifier.background(Panel)
                            ) {
                                DropdownMenuItem(
                                    text = {
                                        Column {
                                            Text("GPT-6.2 Sol", color = TextMain, fontWeight = FontWeight.SemiBold)
                                            Text("Equilíbrio recomendado", color = TextMuted, fontSize = 10.sp)
                                        }
                                    },
                                    onClick = { modelDraft = "gpt-6.2-sol"; modelMenuExpanded = false }
                                )
                                DropdownMenuItem(
                                    text = {
                                        Column {
                                            Text("GPT-6.3 Astra", color = TextMain, fontWeight = FontWeight.SemiBold)
                                            Text("Maior capacidade e custo", color = TextMuted, fontSize = 10.sp)
                                        }
                                    },
                                    onClick = { modelDraft = "gpt-6.3-astra"; modelMenuExpanded = false }
                                )
                                DropdownMenuItem(
                                    text = {
                                        Column {
                                            Text("GPT-6 Luna", color = TextMain, fontWeight = FontWeight.SemiBold)
                                            Text("Mais econômico", color = TextMuted, fontSize = 10.sp)
                                        }
                                    },
                                    onClick = { modelDraft = "gpt-6-luna"; modelMenuExpanded = false }
                                )
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text("Pesquisa na internet", color = TextMain, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                Text("Permite consultar informações atuais e mostrar fontes. Pode gerar custos adicionais da API.", color = TextMuted, fontSize = 10.sp, lineHeight = 15.sp)
                            }
                            Switch(checked = webSearchDraft, onCheckedChange = { webSearchDraft = it })
                        }
                        Text("A chave é criptografada com o Android Keystore e não é enviada para o repositório. O consumo da API é cobrado separadamente.", color = TextMuted, fontSize = 11.sp)
                    }
                },
                confirmButton = {
                    TextButton(onClick = {
                        if (apiKeyDraft.isNotBlank()) keyStore.saveApiKey(apiKeyDraft.trim())
                        modelName = modelDraft.trim().ifBlank { AiGateway.DEFAULT_MODEL }
                        preferences.edit()
                            .putString("model", modelName)
                            .putBoolean("web_search", webSearchDraft)
                            .apply()
                        webSearchEnabled = webSearchDraft
                        hasApiKey = keyStore.readApiKey().isNotBlank()
                        showSettings = false
                        Toast.makeText(context, "Configurações salvas.", Toast.LENGTH_SHORT).show()
                    }) { Text("Salvar", color = Purple, fontWeight = FontWeight.Bold) }
                },
                dismissButton = {
                    Row {
                        if (hasApiKey) {
                            TextButton(onClick = {
                                keyStore.saveApiKey("")
                                hasApiKey = false
                                apiKeyDraft = ""
                                Toast.makeText(context, "Chave removida deste aparelho.", Toast.LENGTH_SHORT).show()
                            }) { Text("Remover chave", color = Color(0xFFFF9AAB), fontSize = 11.sp) }
                        }
                        TextButton(onClick = { showSettings = false }) { Text("Fechar", color = TextMuted) }
                    }
                }
            )
        }
    }
}

@Composable
private fun AgentScreen() {
    val groupedAgents = AgentCatalog.all.groupBy { it.group }
    Column {
        Text("20 agentes especialistas", color = TextMain, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Text("Quatro equipes com cinco especialidades cada.", color = TextMuted, fontSize = 12.sp)
        Spacer(Modifier.height(10.dp))
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(bottom = 14.dp)
        ) {
            groupedAgents.forEach { (groupName, groupAgents) ->
                item(key = "heading_$groupName") {
                    Text(
                        groupName.uppercase(),
                        color = Blue,
                        fontSize = 10.sp,
                        letterSpacing = 1.5.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(top = 12.dp, bottom = 2.dp)
                    )
                }
                items(groupAgents, key = { it.name }) { agent ->
                    Row(
                        Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(16.dp)).padding(13.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            Modifier.size(38.dp).background(Color(0xFF292348), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(agent.name.take(1), color = Purple, fontWeight = FontWeight.Bold)
                        }
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text("${agent.name}  ·  ${agent.role}", color = TextMain, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                            Text(agent.description, color = TextMuted, fontSize = 11.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsScreen(
    hasApiKey: Boolean,
    modelName: String,
    webSearchEnabled: Boolean,
    isDefaultAssistant: Boolean,
    onSetAssistant: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenApiKeys: () -> Unit
) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Configurações", color = TextMain, fontSize = 21.sp, fontWeight = FontWeight.Bold)
        Column(Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(18.dp)).padding(16.dp)) {
            Text("Inteligência artificial", color = TextMain, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(6.dp))
            Text(if (hasApiKey) "Chave configurada neste aparelho." else "Configure sua chave de API para ativar as respostas inteligentes.", color = TextMuted, fontSize = 12.sp)
            Spacer(Modifier.height(8.dp))
            Text("Modelo: $modelName", color = Blue, fontSize = 12.sp)
            Text(if (webSearchEnabled) "Pesquisa na internet: ativada" else "Pesquisa na internet: desativada", color = TextMuted, fontSize = 11.sp)
            Spacer(Modifier.height(10.dp))
            Button(onClick = onOpenSettings, colors = ButtonDefaults.buttonColors(containerColor = Purple)) {
                Text(if (hasApiKey) "Gerenciar conexão" else "Configurar IA", color = Color.White)
            }
            TextButton(onClick = onOpenApiKeys) { Text("Criar/gerenciar chave de API ↗", color = Blue) }
        }
        Column(Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(18.dp)).padding(16.dp)) {
            Text("Assistente digital do Android", color = TextMain, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(6.dp))
            Text(
                if (isDefaultAssistant) "A Lucksoy está selecionada como assistente digital." else "Peça ao Android para usar a Lucksoy como assistente. O gesto disponível depende das opções do aparelho.",
                color = TextMuted,
                fontSize = 12.sp,
                lineHeight = 18.sp
            )
            Spacer(Modifier.height(9.dp))
            Button(onClick = onSetAssistant, colors = ButtonDefaults.buttonColors(containerColor = PanelLight)) {
                Text(if (isDefaultAssistant) "Ver assistente padrão" else "Definir como assistente padrão", color = TextMain)
            }
        }
        Column(Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(18.dp)).padding(16.dp)) {
            Text("Privacidade e aparelho", color = TextMain, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(6.dp))
            Text("O histórico fica salvo localmente no app. As memórias que você pedir para guardar e a chave de API são criptografadas com o Android Keystore. Diga “lembre que gosto de respostas curtas” para salvar, “o que você lembra?” para consultar e “apague minhas memórias” para limpar. Ao usar a IA, o histórico recente e as memórias salvas são enviados à OpenAI para gerar a resposta.", color = TextMuted, fontSize = 12.sp, lineHeight = 18.sp)
        }
        Column(Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(18.dp)).padding(16.dp)) {
            Text("Ações disponíveis", color = TextMain, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(6.dp))
            Text("A Lucksoy pode abrir apps e telas do Android, ajustar o volume de mídia, preparar SMS, abrir o discador para você confirmar a ligação e abrir o Relógio para alarmes e temporizadores. Comandos: “volume no máximo”, “definir alarme para 07:30”, “temporizador de 10 minutos” e “enviar mensagem para 14999990000 dizendo Olá”.", color = TextMuted, fontSize = 12.sp, lineHeight = 18.sp)
        }
        Text("lucksoy · versão 1.3.0 · Android 8.0+", color = TextMuted, fontSize = 11.sp)
    }
}

@Composable
private fun NavPill(label: String, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val backgroundColor by animateColorAsState(
        targetValue = if (selected) Color(0xFF3A2A69) else Color.Transparent,
        animationSpec = tween(220),
        label = "tabBackground"
    )
    val labelColor by animateColorAsState(
        targetValue = if (selected) Color.White else TextMuted,
        animationSpec = tween(220),
        label = "tabText"
    )
    Box(
        modifier.background(backgroundColor, RoundedCornerShape(24.dp))
            .clickable(onClick = onClick).padding(vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(label, color = labelColor, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun MessageBubble(message: ChatMessage, onSpeak: () -> Unit) {
    val uriHandler = LocalUriHandler.current
    val linkedText = remember(message.text) {
        buildAnnotatedString {
            val urlPattern = Regex("https?://[^\\s]+")
            var cursor = 0
            urlPattern.findAll(message.text).forEach { match ->
                append(message.text.substring(cursor, match.range.first))
                val original = match.value
                val cleanUrl = original.trimEnd('.', ',', ';', ')', ']', '>')
                val trailing = original.removePrefix(cleanUrl)
                pushStringAnnotation(tag = "URL", annotation = cleanUrl)
                withStyle(SpanStyle(color = Blue, textDecoration = TextDecoration.Underline)) {
                    append(cleanUrl)
                }
                pop()
                append(trailing)
                cursor = match.range.last + 1
            }
            append(message.text.substring(cursor))
        }
    }
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = if (message.fromUser) Arrangement.End else Arrangement.Start
    ) {
        Column(
            Modifier.widthIn(max = 310.dp).background(
                if (message.fromUser) Brush.linearGradient(listOf(Color(0xFF49328A), Color(0xFF244C75)))
                else Brush.linearGradient(listOf(Panel, Color(0xFF1B2038))),
                RoundedCornerShape(18.dp)
            ).padding(14.dp)
        ) {
            if (!message.fromUser) {
                Text("LUCKSOY", color = Blue, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
                Spacer(Modifier.height(3.dp))
            }
            ClickableText(
                text = linkedText,
                style = TextStyle(color = TextMain, fontSize = 14.sp, lineHeight = 20.sp),
                onClick = { offset ->
                    linkedText.getStringAnnotations(tag = "URL", start = offset, end = offset)
                        .firstOrNull()?.let { annotation ->
                            try { uriHandler.openUri(annotation.item) } catch (_: Exception) { }
                        }
                }
            )
            if (!message.fromUser) {
                TextButton(onClick = onSpeak, contentPadding = PaddingValues(horizontal = 0.dp, vertical = 0.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        SpeakerGlyph()
                        Spacer(Modifier.width(5.dp))
                        Text("Ouvir resposta", color = Blue, fontSize = 10.sp)
                    }
                }
            }
        }
    }
}


private fun modelDisplayName(modelId: String): String {
    return when (modelId) {
        "gpt-6.2-sol" -> "GPT-6.2 Sol · Equilibrado"
        "gpt-6.3-astra" -> "GPT-6.3 Astra · Mais avançado"
        "gpt-6-luna" -> "GPT-6 Luna · Econômico"
        else -> modelId
    }
}

private fun isLucksoyDefaultAssistant(context: android.content.Context): Boolean {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return false
    return try {
        val roleManager = context.getSystemService(RoleManager::class.java)
        roleManager != null &&
            roleManager.isRoleAvailable(RoleManager.ROLE_ASSISTANT) &&
            roleManager.isRoleHeld(RoleManager.ROLE_ASSISTANT)
    } catch (_: Exception) {
        false
    }
}

private fun openVoiceInputSettings(context: android.content.Context) {
    try {
        context.startActivity(Intent(Settings.ACTION_VOICE_INPUT_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (_: Exception) {
        Toast.makeText(context, "Abra Configurações > Aplicativos > Apps padrão > Assistente digital.", Toast.LENGTH_LONG).show()
    }
}

private fun launchVoice(context: android.content.Context, launch: (Intent) -> Unit) {
    if (!SpeechRecognizer.isRecognitionAvailable(context)) {
        Toast.makeText(context, "Reconhecimento de voz indisponível neste aparelho.", Toast.LENGTH_SHORT).show()
        return
    }
    val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
        putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
        putExtra(RecognizerIntent.EXTRA_LANGUAGE, "pt-BR")
        putExtra(RecognizerIntent.EXTRA_PROMPT, "Fale com a Lucksoy")
    }
    try {
        launch(intent)
    } catch (_: Exception) {
        Toast.makeText(context, "Não foi possível iniciar o reconhecimento de voz.", Toast.LENGTH_SHORT).show()
    }
}


@Composable
private fun MicGlyph() {
    androidx.compose.foundation.Canvas(
        modifier = Modifier.size(width = 22.dp, height = 24.dp)
    ) {
        val cx = size.width / 2f
        val stroke = 1.8.dp.toPx()
        drawRoundRect(
            color = Color.White,
            topLeft = androidx.compose.ui.geometry.Offset(cx - 3.2.dp.toPx(), 1.dp.toPx()),
            size = androidx.compose.ui.geometry.Size(6.4.dp.toPx(), 12.dp.toPx()),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(3.2.dp.toPx())
        )
        drawArc(
            color = Color.White,
            startAngle = 0f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = androidx.compose.ui.geometry.Offset(cx - 7.dp.toPx(), 5.dp.toPx()),
            size = androidx.compose.ui.geometry.Size(14.dp.toPx(), 14.dp.toPx()),
            style = androidx.compose.ui.graphics.drawscope.Stroke(width = stroke)
        )
        drawLine(
            color = Color.White,
            start = androidx.compose.ui.geometry.Offset(cx, 18.dp.toPx()),
            end = androidx.compose.ui.geometry.Offset(cx, 21.dp.toPx()),
            strokeWidth = stroke
        )
        drawLine(
            color = Color.White,
            start = androidx.compose.ui.geometry.Offset(cx - 4.dp.toPx(), 22.dp.toPx()),
            end = androidx.compose.ui.geometry.Offset(cx + 4.dp.toPx(), 22.dp.toPx()),
            strokeWidth = stroke
        )
    }
}


@Composable
private fun SendGlyph() {
    androidx.compose.foundation.Canvas(Modifier.size(20.dp)) {
        val path = androidx.compose.ui.graphics.Path().apply {
            moveTo(size.width * 0.08f, size.height * 0.48f)
            lineTo(size.width * 0.92f, size.height * 0.06f)
            lineTo(size.width * 0.63f, size.height * 0.94f)
            lineTo(size.width * 0.48f, size.height * 0.58f)
            close()
        }
        drawPath(path, Color.White)
        drawLine(
            Color(0xFF5D4B9C),
            start = androidx.compose.ui.geometry.Offset(size.width * 0.48f, size.height * 0.58f),
            end = androidx.compose.ui.geometry.Offset(size.width * 0.92f, size.height * 0.06f),
            strokeWidth = 1.2.dp.toPx()
        )
    }
}

@Composable
private fun SpeakerGlyph() {
    androidx.compose.foundation.Canvas(Modifier.size(16.dp)) {
        val body = androidx.compose.ui.graphics.Path().apply {
            moveTo(size.width * 0.08f, size.height * 0.38f)
            lineTo(size.width * 0.32f, size.height * 0.38f)
            lineTo(size.width * 0.58f, size.height * 0.16f)
            lineTo(size.width * 0.58f, size.height * 0.84f)
            lineTo(size.width * 0.32f, size.height * 0.62f)
            lineTo(size.width * 0.08f, size.height * 0.62f)
            close()
        }
        drawPath(body, Blue)
        drawArc(
            color = Blue,
            startAngle = -48f,
            sweepAngle = 96f,
            useCenter = false,
            topLeft = androidx.compose.ui.geometry.Offset(size.width * 0.39f, size.height * 0.16f),
            size = androidx.compose.ui.geometry.Size(size.width * 0.53f, size.height * 0.68f),
            style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.5.dp.toPx())
        )
        drawArc(
            color = Blue,
            startAngle = -48f,
            sweepAngle = 96f,
            useCenter = false,
            topLeft = androidx.compose.ui.geometry.Offset(size.width * 0.51f, size.height * 0.02f),
            size = androidx.compose.ui.geometry.Size(size.width * 0.47f, size.height * 0.96f),
            style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.dp.toPx())
        )
    }
}
