# lucksoy

Assistente pessoal para Android, desenvolvido em Kotlin e Jetpack Compose.

## Modo local gratuito — versão 1.4.0

Esta versão removeu a dependência obrigatória da OpenAI e não solicita chave de API, cartão, assinatura ou cobrança. O aplicativo não precisa de permissão de internet para seus recursos locais.

### Recursos implementados

- Interface escura roxo/azul com a arte original do mascote.
- Histórico de conversa guardado no armazenamento privado do aparelho.
- Memórias controladas pelo usuário, criptografadas com AES/GCM e Android Keystore.
- 20 especialistas lógicos em quatro equipes de cinco; o roteador seleciona a especialidade mais adequada.
- Núcleo local leve para saudações, hora, data, cálculos aritméticos simples e consulta das memórias.
- Reconhecimento de voz em português solicitado ao serviço de reconhecimento instalado no Android.
- Leitura em voz alta pelo mecanismo de Text-to-Speech do Android.
- Atalhos para abrir aplicativos comuns e aplicativos Samsung.
- Atalhos para configurações, volume, alarmes e temporizadores.
- Preparo de SMS e abertura do discador para confirmação do usuário.
- Integração com o papel de assistente digital do Android, nos aparelhos que oferecem essa opção.
- Testes unitários e build automatizado pelo GitHub Actions.

## Limite importante do modo local

O núcleo desta versão é um assistente local leve baseado em intenções e regras, não um modelo generativo grande. Ele não consegue manter uma conversa aberta com a mesma capacidade de um chatbot avançado, nem pesquisar notícias ou fatos atuais. Quando não souber responder, deve informar essa limitação em vez de inventar.

A próxima etapa técnica é integrar um modelo de linguagem pequeno e quantizado que rode no próprio celular, com carregamento opcional do modelo e limites de memória adequados ao Galaxy A06. Essa integração precisa ser medida no aparelho real antes de ser considerada pronta; não será substituída por uma API paga.

## Primeiro uso

1. Baixe o APK de depuração gerado na execução mais recente do workflow **Build Lucksoy APK**.
2. Instale e abra o aplicativo.
3. Conceda acesso ao microfone quando quiser usar entrada por voz.
4. Configure o reconhecimento de fala e a voz em português nas configurações do Android. A disponibilidade offline depende dos pacotes de idioma e do serviço instalados.

## Exemplos de comandos

- “Abrir YouTube”, “abrir WhatsApp” ou “abrir Spotify”.
- “Abrir Wi-Fi”, “abrir Bluetooth” ou “abrir configurações”.
- “Volume no máximo”, “diminuir volume” ou “volume em 40%”.
- “Definir alarme para 07:30”.
- “Temporizador de 10 minutos”.
- “Ligar para 14999990000” abre o discador; você confirma a chamada.
- “Enviar mensagem para 14999990000 dizendo Olá” abre o app de SMS para revisar e enviar.
- “Lembre que gosto de respostas curtas”, “o que você lembra?” e “apague minhas memórias”.
- “Quanto é 25 * 4?”, “que horas são?” e “qual a data de hoje?”.

## Privacidade

- Histórico e memórias permanecem no armazenamento privado local do aplicativo.
- As memórias são criptografadas com Android Keystore.
- O aplicativo não tem permissão de internet nesta versão e não transmite o conteúdo das conversas a uma API.
- O reconhecimento de voz e a leitura em voz alta são fornecidos pelos serviços de sistema Android; o comportamento offline depende da configuração e dos pacotes instalados.
- Mensagens e chamadas exigem confirmação nos aplicativos do sistema; a Lucksoy não envia SMS nem liga automaticamente.

## Compilar e testar

O workflow **Build Lucksoy APK** roda em cada push para `main`. Ele executa testes unitários, compila o APK de depuração e publica o artefato `Lucksoy-debug-apk`.

O APK de depuração é para testes e não é uma versão assinada para distribuição na Play Store. É necessário testar no Samsung Galaxy A06 para validar microfone, fala, gestos de assistente, atalhos e consumo de memória.
