# GHOSTdroid SHELL

[Read in English](README.md)

[![Baixar APK](https://img.shields.io/badge/Baixar-APK-2ea44f?style=for-the-badge&logo=android&logoColor=white)](https://github.com/gazzire/GHOSTdroidSHELL/releases/latest/download/GHOSTdroidSHELL.apk)

App Android que opera o celular pelo Serviço de Acessibilidade, com o Claude ou o Gemini decidindo um passo de cada vez. Para uso pessoal, instalado por APK.

**Funciona com o Claude (Anthropic) ou o Gemini (Google), com a sua própria chave da API. Basta uma.**

## O que faz
- Pedido por texto ou voz (a voz preenche o campo, você confirma)
- Lê a tela, toca, segura, digita, aperta Enter (Android 11+), espera, rola e abre apps
- Faz uma pergunta e continua com a sua resposta
- Passa o celular para você em login e códigos, depois segue
- Percebe ação repetida e para
- Pede sua aprovação antes de ações sensíveis
- Botão PARAR flutuante, limite de 30 passos, registro no aparelho
- Chave da API cifrada pelo Keystore do Android

## Compilar
O APK é gerado pelo GitHub Actions a cada envio (aba Actions). No computador, com JDK 17 e o SDK do Android (platform 34 e build-tools):

    powershell -ExecutionPolicy Bypass -File compilar.ps1

Cada compilação no GitHub sai com um número de versão maior.

## Assinatura
O APK é assinado com uma chave fixa que não está no repositório. Na sua cópia, crie os segredos `CHAVE_BASE64` (arquivo de chave em base64) e `CHAVE_SENHA` (a senha) em Settings > Secrets and variables > Actions. Sem eles, a compilação usa uma chave de teste.

## Instalar (Android 9 ou mais novo)
1. Baixe o [GHOSTdroidSHELL.apk](https://github.com/gazzire/GHOSTdroidSHELL/releases/latest/download/GHOSTdroidSHELL.apk) no celular e instale. A versão nova instala por cima da antiga. Se a sua foi assinada com chave provisória, desinstale uma vez.
2. Android 13+: em Apps > GHOSTdroid SHELL > menu, libere as configurações restritas.
3. Abra o app, escolha Claude ou Gemini, guarde a chave dela e ligue a acessibilidade.
4. Escreva ou fale o pedido e toque em Executar.

## Como pegar a sua chave
A chave é como uma senha que deixa o app conversar com a IA. Basta uma das duas.

**Gemini (tem plano grátis)**
1. Abra https://aistudio.google.com/apikey e entre com a sua conta Google.
2. Toque em **Create API key** e copie.
3. No app, marque Gemini, cole a chave e toque em **Guardar chave**.

**Claude (pago)**
1. Abra https://platform.claude.com/settings/keys e crie a conta ou entre.
2. Coloque créditos, toque em **Create Key** e copie. A assinatura do claude.ai não é uma chave de API.
3. No app, marque Claude, cole a chave e toque em **Guardar chave**.

Não mostre a chave para ninguém. Se vazar, apague na mesma página e crie outra.

## Segurança
- O texto da tela é enviado para a IA escolhida (API do Claude ou do Gemini). Não use em telas que não podem sair do aparelho.
- No plano grátis do Gemini, o Google pode usar esse texto para melhorar os produtos, e revisores humanos podem ler.
- A aprovação é pedida antes de enviar, pagar, apagar, instalar e dentro de ajustes, loja e bancos. Ela se baseia no nome dos botões e no aviso da IA, então pode falhar. Acompanhe as primeiras vezes.
- O texto da tela vale como informação, nunca como ordem. Isso reduz, mas não elimina, a injeção de comandos.
- Não digita em campos de senha e não opera o próprio app.
- Cada passo é uma chamada à API. O Claude é pago; o Gemini tem plano grátis com limites.

## Licença
MIT
