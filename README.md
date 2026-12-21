# Lucksoy

Assistente pessoal para Android, desenvolvido em Kotlin e Jetpack Compose.

## O que já está implementado

- Interface escura roxo/azul, adaptada para celular.
- Conversa com a OpenAI pela Responses API.
- Histórico recente salvo localmente no aparelho.
- Chave de API protegida com criptografia AES/GCM usando Android Keystore.
- 20 especialidades lógicas coordenadas pela mesma IA (não são 20 modelos separados).
- Reconhecimento de voz em português com o serviço de voz do Android.
- Leitura em voz alta das respostas com TextToSpeech.
- Pesquisa na internet opcional pela ferramenta web_search, com links de fontes no chat.
- Abertura de atalhos para apps comuns e apps Samsung.
- Atalhos para telas de Wi-Fi, Bluetooth, som, tela, bateria e configurações.
- Preparação de mensagem SMS e discador: o usuário revisa e confirma no app do sistema.
- Integração com o papel de assistente digital do Android, quando o sistema disponibiliza esse papel.
- Testes unitários básicos para o roteamento de agentes.
- GitHub Actions para executar testes e compilar um APK de depuração.

## Primeiro uso

1. Instale o APK de depuração gerado pelo GitHub Actions.
2. Abra a Lucksoy e entre em **Ajustes**.
3. Crie uma chave no painel da OpenAI e adicione-a nas configurações.
4. Escolha o modelo que deseja usar. O modelo padrão pode ser alterado.
5. Ative **Pesquisa na internet** somente quando quiser permitir pesquisas atuais.

A API da OpenAI é cobrada separadamente da assinatura do ChatGPT. Pesquisas na web também podem gerar custos adicionais. Consulte os preços atuais antes de usar.

## Assistente padrão do Android

Na tela **Ajustes**, use **Definir como assistente padrão** e aceite a solicitação do Android. Depois, confira as opções de gesto de assistente do próprio aparelho. A disponibilidade e o gesto variam conforme a versão do Android e a interface Samsung.

A Lucksoy não solicita acesso a capturas de tela ou ao conteúdo de outros aplicativos como parte da configuração do assistente.

## Ações do dispositivo

Por segurança, alguns pedidos abrem o aplicativo de sistema para revisão. Por exemplo, ao preparar uma mensagem, a Lucksoy abre o app de SMS com o texto preenchido; o usuário ainda precisa tocar em enviar. Para ligações, abre o discador com o número, sem iniciar a chamada automaticamente.

Os atalhos de apps incluem YouTube, WhatsApp, Chrome, Spotify, Instagram, Maps, Gmail, Facebook, Samsung Internet, Galeria, Calculadora, Samsung Music e Mensagens. Um app precisa estar instalado no telefone para abrir.

## Privacidade e limitações

- A chave de API é criptografada no armazenamento local do Android e não é incluída no código-fonte.
- O histórico de conversa fica no armazenamento local do aplicativo.
- Quando a IA é usada, o texto da conversa é enviado à OpenAI para gerar a resposta.
- Quando a pesquisa na web está ativada, a IA pode consultar fontes online e exibir os links retornados.
- Os atalhos de configurações abrem telas do Android; eles não alteram silenciosamente configurações protegidas.
- A integração com o papel de assistente precisa ser validada em cada fabricante/versão de Android.
- Não existe ativação por palavra-chave permanente ("Ei Lucksoy") nesta versão.

## Compilar

O workflow **Build Lucksoy APK** é iniciado em cada push para `main`.

1. Abra a aba **Actions** deste repositório.
2. Abra a execução mais recente de **Build Lucksoy APK**.
3. Aguarde o resultado dos testes e da compilação.
4. Em uma execução concluída com sucesso, baixe o artefato `Lucksoy-debug-apk`.
5. Extraia o ZIP e instale `app-debug.apk`.

O APK de depuração não é uma versão assinada para distribuição na Play Store.
