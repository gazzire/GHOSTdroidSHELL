![GHOSTdroidSHELL](capa-ghost-grande.gif)

# GHOSTdroid SHELL

[Ler em Português](README.pt-BR.md)

[![Download APK](https://img.shields.io/badge/Download-APK-2ea44f?style=for-the-badge&logo=android&logoColor=white)](https://github.com/gazzire/GHOSTdroidSHELL/releases/latest/download/GHOSTdroidSHELL.apk)

An Android app that operates your phone through the Accessibility Service, with Claude or Gemini deciding one step at a time. For personal use, installed from an APK.

**Works with Claude (Anthropic) or Gemini (Google), using your own API key. You only need one.**

## Features
- Text or voice commands (voice fills the field, you confirm)
- Reads the screen, taps, long presses, types, presses Enter (Android 11+), waits, scrolls and opens apps
- Asks you a question and carries on with your answer
- Hands the phone to you for logins and codes, then continues
- Detects repeated actions and stops
- Asks for your approval before sensitive actions
- Floating STOP button, 30 step limit, local activity log
- API key encrypted with the Android Keystore

## Build
The APK is built by GitHub Actions on every push (see the Actions tab). On your computer, with JDK 17 and the Android SDK (platform 34 and build-tools):

    powershell -ExecutionPolicy Bypass -File compilar.ps1

Each build on GitHub gets a higher version number.

## Signing
The APK is signed with a fixed key that is not in the repository. In your own copy, add the secrets `CHAVE_BASE64` (keystore in base64, alias of your choice) and `CHAVE_SENHA` (its password) under Settings > Secrets and variables > Actions. Without them the build uses a temporary test key.

## Install (Android 9 or newer)
1. Download [GHOSTdroidSHELL.apk](https://github.com/gazzire/GHOSTdroidSHELL/releases/latest/download/GHOSTdroidSHELL.apk) on the phone and install it. A new version installs over the old one. If yours was signed with a temporary key, uninstall it once.
2. Android 13+: in Apps > GHOSTdroid SHELL > menu, allow restricted settings.
3. Open the app, choose Claude or Gemini, save its API key and turn on the accessibility service.
4. Type or say what you want and tap Executar. The interface is in Portuguese.

## Get your API key
The key is like a password that lets the app talk to the AI. You only need one of the two.

**Gemini (has a free plan)**
1. Open https://aistudio.google.com/apikey and sign in with your Google account.
2. Tap **Create API key** and copy it.
3. In the app, pick Gemini, paste the key and tap **Guardar chave**.

**Claude (paid)**
1. Open https://platform.claude.com/settings/keys and create an account or sign in.
2. Add credits, tap **Create Key** and copy it. A claude.ai subscription is not an API key.
3. In the app, pick Claude, paste the key and tap **Guardar chave**.

Never share the key or post it anywhere. If it leaks, delete it on the same page and create another.

## Safety
- The screen text is sent to the chosen AI (Claude or Gemini API). Do not use it on screens that must not leave your phone.
- On the free Gemini plan, Google may use that text to improve its products and human reviewers may read it.
- Approval is asked before sending, paying, deleting, installing, and inside settings, store and banking apps. It relies on button names and on the model's own flag, so it can miss. Watch the first runs.
- Text on screen is treated as information, never as an order. This reduces prompt injection but does not rule it out.
- It does not type into password fields and does not operate its own app.
- Each step is an API call. Claude is paid; Gemini has a free plan with limits.

## License
MIT
