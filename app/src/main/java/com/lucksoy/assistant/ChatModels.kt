package com.lucksoy.assistant

data class ChatMessage(val text: String, val fromUser: Boolean)

data class Agent(
    val name: String,
    val role: String,
    val description: String,
    val keywords: List<String>
)

object AgentCatalog {
    val all = listOf(
        Agent("Nina", "Planejamento", "Organiza ideias, prioridades e etapas.", listOf("planejar", "plano", "organizar", "projeto", "ideia")),
        Agent("Otto", "Programação", "Ajuda a escrever e explicar código.", listOf("codigo", "programar", "bug", "python", "kotlin", "html")),
        Agent("Violet", "Design", "Cuida da interface, visual e experiência.", listOf("design", "interface", "visual", "cor", "layout", "imagem")),
        Agent("Koda", "Engenharia", "Analisa arquitetura e soluções técnicas.", listOf("arquitetura", "sistema", "tecnico", "integracao", "desenvolvimento")),
        Agent("Mika", "Qualidade", "Revisa fluxos, testes e possíveis falhas.", listOf("teste", "erro", "falha", "revisar", "qualidade")),
        Agent("Echo", "Interpretação", "Entende pedidos, intenção e contexto.", listOf("entender", "interpretar", "significado", "intencao")),
        Agent("Mem", "Contexto", "Organiza informações úteis da conversa.", listOf("lembrar", "memoria", "contexto", "historico")),
        Agent("Luma", "Linguagem", "Melhora escrita, tradução e comunicação.", listOf("escrever", "texto", "traduzir", "portugues", "gramatica")),
        Agent("Veritas", "Verificação", "Separa fatos, hipóteses e incertezas.", listOf("verificar", "verdade", "fonte", "confirmar", "fato")),
        Agent("Guard", "Segurança", "Prioriza privacidade e ações seguras.", listOf("seguranca", "privacidade", "permissao", "senha", "risco")),
        Agent("Launch", "Aplicativos", "Localiza e abre aplicativos instalados.", listOf("abrir", "aplicativo", "app")),
        Agent("Switch", "Configurações", "Orienta e abre configurações do Android.", listOf("configuracao", "wifi", "bluetooth", "tela", "bateria")),
        Agent("Wave", "Áudio e mídia", "Ajuda com som, música e reprodução.", listOf("musica", "som", "audio", "volume", "grave")),
        Agent("Connect", "Comunicação", "Ajuda com ligações e mensagens.", listOf("ligar", "mensagem", "sms", "contato")),
        Agent("Flow", "Rotinas", "Organiza lembretes, hábitos e rotinas.", listOf("rotina", "lembrete", "agenda", "tarefa")),
        Agent("Scout", "Pesquisa", "Estrutura pesquisas e busca informações.", listOf("pesquisar", "internet", "buscar", "noticia", "preco")),
        Agent("Iris", "Imagens", "Ajuda a planejar e interpretar conteúdo visual.", listOf("foto", "imagem", "desenho", "visualizar")),
        Agent("Page", "Documentos", "Organiza arquivos, relatórios e documentos.", listOf("documento", "pdf", "arquivo", "relatorio")),
        Agent("Patch", "Diagnóstico", "Investiga problemas e propõe correções.", listOf("diagnostico", "consertar", "problema", "lento", "travando")),
        Agent("Nova", "Geral", "Coordena pedidos que não cabem em outra área.", emptyList())
    )

    fun choose(message: String): Agent {
        val normalized = message.lowercase()
        return all.dropLast(1).maxByOrNull { agent ->
            agent.keywords.count { normalized.contains(it) }
        }?.takeIf { agent -> agent.keywords.any { normalized.contains(it) } } ?: all.last()
    }
}
