# lucksoy

Assistente pessoal para Android, desenvolvido em Kotlin e Jetpack Compose.

## Recursos implementados

- Interface escura roxo/azul com a arte original do mascote no ícone e no cabeçalho.
- Conversa com IA pela OpenAI Responses API.
- Histórico recente salvo localmente no aparelho.
- Memórias locais controladas pelo usuário, criptografadas com AES/GCM e Android Keystore: “lembre que…”, “o que você lembra?” e “apague minhas memórias”.
- Chave de API criptografada com AES/GCM usando Android Keystore.
- 20 especialistas lógicos em quatro equipes de cinco; eles são funções coordenadas por uma única IA.
- Reconhecimento de voz em português brasileiro.
- Leitura em voz alta das respostas; respostas a mensagens faladas são lidas automaticamente.
- Pesquisa na internet opcional com fontes clicáveis no chat.
- Atalhos para abrir aplicativos comuns e aplicativos Samsung.
- Atalhos para Wi-Fi, Bluetooth, som, tela, bateria e configurações.
- Ajuste de volume de mídia, configuração de alarmes, preparo de SMS e abertura do discador para confirmação.
- Integração com o papel de assistente digital do Android, nos aparelhos que oferecem essa opção.
- Testes unitários de roteamento de especialistas e build automatizado pelo GitHub Actions.

## Primeiro uso

1. Instale o APK de depuração gerado pelo GitHub Actions.
2. Abra **Ajustes** e configure sua chave de API da OpenAI.
3. Escolha um modelo nas configurações: GPT-6.2 Sol (equilíbrio), GPT-6.3 Astra (mais avançado) ou GPT-6 Luna (mais econômico). A disponibilidade depende do projeto da API.
4. Ative **Pesquisa na internet** apenas quando quiser permitir pesquisas atuais.
5. Para selecionar a Lucksoy como assistente digital, use o botão correspondente em **Ajustes** e aceite a solicitação do Android.

A API da OpenAI é cobrada separadamente da assinatura do ChatGPT. O uso de pesquisa na web também pode gerar custos adicionais. A Lucksoy limita o contexto enviado e o tamanho máximo das respostas para ajudar a controlar o consumo, mas o custo efetivo depende do modelo e do uso.

## Exemplos de comandos

- “Abrir YouTube”, “abrir WhatsApp” ou “abrir Spotify”.
- “Abrir Wi-Fi”, “abrir Bluetooth” ou “abrir configurações”.
- “Volume no máximo”, “diminuir volume” ou “volume em 40%”.
- “Definir alarme para 07:30”.
- “Temporizador de 10 minutos” abre o Relógio para você confirmar o temporizador.
- “Temporizador de 10 minutos” abre o Relógio para você confirmar o temporizador.
- “Ligar para 14999990000” abre o discador com o número; você confirma a chamada.
- “Enviar mensagem para 14999990000 dizendo Olá” abre o aplicativo de SMS com o texto; você revisa e envia.
- “Lembre que gosto de respostas curtas”, “o que você lembra?” e “apague minhas memórias”.

## Assistente digital do Android

A Lucksoy oferece um serviço de interação por voz e permite pedir ao Android para selecioná-la como assistente padrão. Depois da seleção, confira os atalhos e gestos de assistente nas configurações do aparelho. A disponibilidade e o gesto variam conforme o modelo, a versão do Android e a interface Samsung.

Não há palavra de ativação permanente (“Ei Lucksoy”) nesta versão. A integração com o papel de assistente precisa ser validada no aparelho real; a compilação automatizada não prova que o gesto está disponível em todos os modelos.

## Privacidade

- A chave da API é criptografada no armazenamento local do Android e não é incluída no repositório.
- O histórico fica no armazenamento local privado do aplicativo; as memórias salvas e a chave de API são criptografadas com Android Keystore.
- Ao usar a IA, as mensagens recentes e as memórias que você salvou são transmitidas à OpenAI para gerar a resposta.
- Com a pesquisa habilitada, a IA pode consultar a web e exibir os links retornados.
- A Lucksoy não solicita acesso a capturas de tela ou ao conteúdo de outros aplicativos.
- Mensagens e chamadas exigem confirmação no aplicativo do sistema; a Lucksoy não envia SMS nem liga automaticamente.

## Compilar e testar

O workflow **Build Lucksoy APK** roda em cada push para `main`. Ele executa os testes unitários, compila o APK de depuração e publica o artefato `Lucksoy-debug-apk`.

1. Abra a aba **Actions** deste repositório.
2. Abra a execução mais recente de **Build Lucksoy APK**.
3. Verifique se os testes e a compilação terminaram com sucesso.
4. Baixe o artefato `Lucksoy-debug-apk`.
5. Extraia o ZIP e instale `app-debug.apk`.

O APK de depuração é para testes e não é uma versão assinada para distribuição na Play Store. Ainda é necessário testar no aparelho físico Samsung para validar o comportamento da assistente, o microfone, a voz, os atalhos e o consumo de memória.
