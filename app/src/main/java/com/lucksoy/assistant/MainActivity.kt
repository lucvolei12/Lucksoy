package com.lucksoy.assistant

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import java.util.Locale

private val Ink = Color(0xFF090B18)
private val Panel = Color(0xFF151A30)
private val Purple = Color(0xFF9B78FF)
private val Blue = Color(0xFF55C7FF)
private val TextMain = Color(0xFFF4F2FF)
private val TextMuted = Color(0xFFA6AAC4)

data class ChatMessage(val text: String, val fromUser: Boolean)
data class Agent(val name: String, val role: String, val description: String)

private val agents = listOf(
    Agent("Nina", "Planejamento", "Organiza ideias e etapas de projetos."),
    Agent("Otto", "Programação", "Ajuda a estruturar e escrever código."),
    Agent("Violet", "Design", "Cuida da interface e experiência."),
    Agent("Koda", "Engenharia", "Analisa arquitetura e soluções técnicas."),
    Agent("Mika", "Qualidade", "Revisa fluxos e procura problemas."),
    Agent("Echo", "Interpretação", "Entende pedidos e intenção."),
    Agent("Mem", "Contexto", "Organiza o contexto da conversa."),
    Agent("Luma", "Linguagem", "Melhora clareza e comunicação."),
    Agent("Veritas", "Verificação", "Destaca dúvidas e checa consistência."),
    Agent("Guard", "Segurança", "Prioriza privacidade e ações seguras."),
    Agent("Launch", "Aplicativos", "Ajuda a localizar e abrir apps."),
    Agent("Switch", "Configurações", "Orienta ajustes do Android."),
    Agent("Wave", "Áudio", "Ajuda com música e mídia."),
    Agent("Connect", "Comunicação", "Ajuda com mensagens e contatos."),
    Agent("Flow", "Rotinas", "Organiza tarefas repetitivas."),
    Agent("Scout", "Pesquisa", "Planeja pesquisas e buscas."),
    Agent("Iris", "Imagens", "Ajuda com ideias visuais."),
    Agent("Page", "Documentos", "Organiza textos e documentos."),
    Agent("Patch", "Diagnóstico", "Ajuda a investigar falhas."),
    Agent("Nova", "Geral", "Cuida de tarefas variadas.")
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { LucksoyApp() }
    }
}

@Composable
private fun LucksoyApp() {
    val context = LocalContext.current
    var tab by remember { mutableIntStateOf(0) }
    var input by remember { mutableStateOf("") }
    val messages = remember {
        mutableStateListOf(ChatMessage("Oi! Eu sou a Lucksoy. 💜\nPosso conversar e ajudar você. O que vamos fazer?", false))
    }
    val voiceLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val spoken = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
        if (!spoken.isNullOrBlank()) {
            messages.add(ChatMessage(spoken, true))
            messages.add(ChatMessage(localReply(spoken), false))
        }
    }
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) launchVoice(context) { voiceLauncher.launch(it) }
        else Toast.makeText(context, "Permissão de microfone negada.", Toast.LENGTH_SHORT).show()
    }

    MaterialTheme(colorScheme = darkColorScheme(
        primary = Purple, secondary = Blue, background = Ink, surface = Panel,
        onBackground = TextMain, onSurface = TextMain
    )) {
        Box(Modifier.fillMaxSize().background(
            Brush.verticalGradient(listOf(Color(0xFF17112F), Ink, Color(0xFF080D1B)))
        )) {
            Column(Modifier.fillMaxSize().padding(horizontal = 18.dp)) {
                Spacer(Modifier.height(22.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(46.dp).background(Brush.linearGradient(listOf(Purple, Blue)), CircleShape), contentAlignment = Alignment.Center) {
                        Text("L", color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Black)
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("lucksoy", color = TextMain, fontSize = 25.sp, fontWeight = FontWeight.Bold)
                        Text("ASSISTENTE PESSOAL", color = TextMuted, fontSize = 10.sp, letterSpacing = 2.sp)
                    }
                    Text("● LOCAL", color = Color(0xFF83E6C0), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(20.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TabPill("Conversa", tab == 0) { tab = 0 }
                    TabPill("Agentes", tab == 1) { tab = 1 }
                    TabPill("Sobre", tab == 2) { tab = 2 }
                }
                Spacer(Modifier.height(16.dp))
                when (tab) {
                    0 -> {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text("Seu espaço", color = TextMain, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                                Text("Uma conversa de cada vez.", color = TextMuted, fontSize = 12.sp)
                            }
                            TextButton(onClick = { messages.clear(); messages.add(ChatMessage("Conversa reiniciada. Como posso ajudar?", false)) }) {
                                Text("Limpar", color = Purple)
                            }
                        }
                        LazyColumn(Modifier.weight(1f).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(vertical = 10.dp)) {
                            items(messages) { MessageBubble(it) }
                        }
                        Row(Modifier.fillMaxWidth().padding(bottom = 18.dp).background(Panel, RoundedCornerShape(24.dp)).padding(7.dp), verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(
                                value = input, onValueChange = { input = it }, modifier = Modifier.weight(1f),
                                placeholder = { Text("Escreva para a Lucksoy…", color = TextMuted, fontSize = 13.sp) },
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = Color.Transparent, unfocusedBorderColor = Color.Transparent,
                                    focusedTextColor = TextMain, unfocusedTextColor = TextMain, cursorColor = Purple
                                ), maxLines = 4
                            )
                            IconButton(onClick = {
                                if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
                                    launchVoice(context) { voiceLauncher.launch(it) }
                                } else permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            }) { Text("🎙", fontSize = 20.sp) }
                            IconButton(onClick = {
                                val value = input.trim()
                                if (value.isNotEmpty()) {
                                    messages.add(ChatMessage(value, true))
                                    messages.add(ChatMessage(localReply(value), false))
                                    input = ""
                                }
                            }, modifier = Modifier.background(Brush.linearGradient(listOf(Purple, Blue)), CircleShape)) {
                                Text("➤", color = Color.White, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    1 -> {
                        Text("20 agentes especialistas", color = TextMain, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                        Text("Papéis organizados para diferentes tipos de tarefa.", color = TextMuted, fontSize = 12.sp)
                        Spacer(Modifier.height(12.dp))
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                            items(agents) { agent ->
                                Row(Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(17.dp)).padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Box(Modifier.size(38.dp).background(Color(0xFF292348), CircleShape), contentAlignment = Alignment.Center) {
                                        Text(agent.name.take(1), color = Purple, fontWeight = FontWeight.Bold)
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Column {
                                        Text("${agent.name}  ·  ${agent.role}", color = TextMain, fontWeight = FontWeight.SemiBold)
                                        Text(agent.description, color = TextMuted, fontSize = 11.sp)
                                    }
                                }
                            }
                        }
                    }
                    else -> {
                        Column(Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(22.dp)).padding(18.dp)) {
                            Text("Sobre a Lucksoy", color = TextMain, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(8.dp))
                            Text("A Lucksoy está em sua primeira versão. Esta compilação oferece interface, conversa local demonstrativa, catálogo de 20 agentes e reconhecimento de voz do Android.", color = TextMuted, fontSize = 14.sp, lineHeight = 21.sp)
                            Spacer(Modifier.height(14.dp))
                            Text("Versão 1.0.0 · Android 8.0 ou superior", color = Blue, fontSize = 12.sp)
                            Spacer(Modifier.height(10.dp))
                            Text("Respostas inteligentes online, memória persistente e ações avançadas ainda precisam ser integradas. O modo local não é um modelo de IA.", color = TextMuted, fontSize = 12.sp, lineHeight = 18.sp)
                        }
                    }
                }
            }
        }
    }
}

private fun launchVoice(context: android.content.Context, launch: (Intent) -> Unit) {
    if (!SpeechRecognizer.isRecognitionAvailable(context)) {
        Toast.makeText(context, "Reconhecimento de voz indisponível.", Toast.LENGTH_SHORT).show()
        return
    }
    val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
        putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
        putExtra(RecognizerIntent.EXTRA_LANGUAGE, "pt-BR")
        putExtra(RecognizerIntent.EXTRA_PROMPT, "Fale com a Lucksoy")
    }
    try { launch(intent) } catch (_: Exception) {
        Toast.makeText(context, "Não foi possível iniciar a voz.", Toast.LENGTH_SHORT).show()
    }
}

@Composable
private fun TabPill(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(Modifier.background(if (selected) Color(0xFF34265E) else Panel, RoundedCornerShape(30.dp)).clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 10.dp)) {
        Text(label, color = if (selected) Color.White else TextMuted, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun MessageBubble(message: ChatMessage) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = if (message.fromUser) Arrangement.End else Arrangement.Start) {
        Column(Modifier.widthIn(max = 300.dp).background(
            if (message.fromUser) Brush.linearGradient(listOf(Color(0xFF49328A), Color(0xFF244C75)))
            else Brush.linearGradient(listOf(Panel, Color(0xFF1B2038))), RoundedCornerShape(18.dp)
        ).padding(14.dp)) {
            if (!message.fromUser) Text("LUCKSOY", color = Blue, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
            Text(message.text, color = TextMain, fontSize = 14.sp, lineHeight = 20.sp)
        }
    }
}

private fun localReply(text: String): String {
    val normalized = text.lowercase(Locale("pt", "BR"))
    return when {
        normalized.contains("abrir") -> "Posso orientar você a abrir aplicativos, mas a execução direta de comandos ainda não está integrada nesta versão."
        normalized.contains("seu nome") || normalized.contains("quem é") -> "Eu sou a Lucksoy, sua assistente no Android. 💜"
        normalized.contains("ajuda") -> "Claro! Posso conversar, mostrar meus 20 agentes e orientar você. A conexão com uma IA online ainda será adicionada."
        normalized.contains("oi") || normalized.contains("olá") || normalized.contains("ola") -> "Oii! 💜 Que bom ter você aqui. O que vamos fazer hoje?"
        else -> "Recebi sua mensagem! 💜 Nesta primeira versão estou funcionando em modo demonstrativo local. A inteligência online será conectada em uma próxima etapa."
    }
}