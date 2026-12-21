# lucksoy

Assistente pessoal para Android, desenvolvido em Kotlin e Jetpack Compose.

## Modo gratuito com IA local — versão 1.5.0

A Lucksoy não exige assinatura, chave de API, cartão ou servidor pago. O chat pode usar um modelo GGUF executado no próprio celular. O modelo não vem embutido no APK: você pode baixá-lo gratuitamente e importá-lo quando quiser.

### Recursos

- Interface roxo/azul com o mascote original.
- Histórico local e memórias criptografadas com Android Keystore.
- 20 especialistas lógicos em quatro equipes de cinco.
- Motor de inferência local baseado em llama.cpp para modelos GGUF.
- Importação de modelos GGUF a partir dos arquivos do aparelho; o modelo escolhido é copiado para o espaço privado do aplicativo.
- Modelo recomendado: Qwen2.5-0.5B-Instruct GGUF Q4_K_M, cerca de 491 MB.
- Núcleo local de reserva para saudações, cálculos simples, hora, data e ajuda básica quando nenhum modelo está carregado.
- Entrada por voz em português e leitura em voz alta usando serviços do Android.
- Atalhos para apps, configurações, volume, alarmes, temporizadores, SMS e discador.
- Integração opcional com o papel de assistente digital do Android.
- Testes unitários e build automatizado pelo GitHub Actions.

## Ativar a IA local

1. Abra **Configurações** dentro da Lucksoy.
2. Toque em **Baixar modelo gratuito**. A página do modelo recomendado é pública no Hugging Face.
3. Baixe o arquivo **qwen2.5-0.5b-instruct-q4_k_m.gguf** (Q4_K_M, aproximadamente 491 MB).
4. Volte à Lucksoy e toque em **Importar modelo GGUF**.
5. Selecione o arquivo baixado e aguarde a cópia e o carregamento. Nas próximas vezes, use **Carregar modelo salvo**.

O modelo é publicado sob licença Apache 2.0. A inferência é feita localmente por llama.cpp. Depois de baixar e importar o arquivo, o modelo não precisa de internet para gerar respostas. O download inicial consome aproximadamente 500 MB de dados; use Wi-Fi se preferir.

## Limites e desempenho

O Galaxy A06 vendido no Brasil tem 4 GB de RAM e processador MediaTek Helio G85. Por isso, a Lucksoy usa uma configuração conservadora de 2.048 tokens de contexto, lote reduzido e até quatro threads. O modelo de 0,5 bilhão de parâmetros é pequeno e mais leve que modelos de nuvem, mas não terá a mesma capacidade de modelos grandes. A velocidade e a memória livre variam conforme os aplicativos abertos e a versão do aparelho.

Se o celular ficar lento ou fechar o app, descarregue o modelo e use os comandos locais básicos. A compatibilidade e o consumo precisam ser validados no Galaxy A06 real; a compilação automatizada não substitui esse teste.

## Comandos locais disponíveis

- “Abrir YouTube”, “abrir WhatsApp” ou “abrir Spotify”.
- “Abrir Wi-Fi”, “abrir Bluetooth” ou “abrir configurações”.
- “Volume no máximo”, “diminuir volume” ou “volume em 40%”.
- “Definir alarme para 07:30” e “temporizador de 10 minutos”.
- “Ligar para 14999990000” abre o discador para confirmação.
- “Enviar mensagem para 14999990000 dizendo Olá” abre o app de SMS para revisar e enviar.
- “Lembre que gosto de respostas curtas”, “o que você lembra?” e “apague minhas memórias”.
- “Quanto é 25 * 4?”, “que horas são?” e “qual a data de hoje?”.

## Privacidade

- Histórico e memórias permanecem no armazenamento privado local.
- As memórias são criptografadas pelo Android Keystore.
- O arquivo do modelo é copiado para a pasta privada do app.
- A inferência GGUF acontece no próprio aparelho. A Lucksoy não envia prompts ou histórico a uma API.
- O APK não solicita permissão de internet. O botão de download apenas abre o navegador externo.
- Reconhecimento de voz e leitura em voz alta dependem dos serviços e pacotes de idioma instalados no Android; o modo offline deve ser habilitado nesses serviços quando disponível.
- SMS e ligações exigem confirmação nos aplicativos do sistema.

## Compilar e testar

O workflow **Build Lucksoy APK** executa testes unitários, compila o APK de depuração com o runtime nativo arm64 e publica o artefato `Lucksoy-debug-apk`.

O APK de depuração é para testes e não é uma versão assinada para a Play Store. Ainda é necessário testar no Samsung Galaxy A06 para validar carregamento do GGUF, velocidade de geração, consumo de RAM, microfone, voz, gestos e atalhos.
