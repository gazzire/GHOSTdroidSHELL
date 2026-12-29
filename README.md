# GHOSTdroid SHELL

[Ler em Português](README.pt-BR.md)

[![Download APK](https://img.shields.io/badge/Download-APK-2ea44f?style=for-the-badge&logo=android&logoColor=white)](https://github.com/gazzire/GHOSTdroidSHELL/releases/latest/download/GHOSTdroidSHELL.apk)

An Android app that operates your phone through the Accessibility Service, with Claude deciding one step at a time. For personal use, installed from an APK.

**Works only with Claude (Anthropic). You need your own API key, and use is paid.**

**Status: early version. It has not been tested on a real phone yet.**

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

## Install (Android 9 or newer)
1. Download [GHOSTdroidSHELL.apk](https://github.com/gazzire/GHOSTdroidSHELL/releases/latest/download/GHOSTdroidSHELL.apk) on the phone and install it. If an older version is installed, uninstall it first.
2. Android 13+: in Apps > GHOSTdroid SHELL > menu, allow restricted settings.
3. Open the app, save your Claude API key and turn on the accessibility service.
4. Type or say what you want and tap Executar. The interface is in Portuguese.

## Safety
- The screen text is sent to the Claude API. Do not use it on screens that must not leave your phone.
- Approval is asked before sending, paying, deleting, installing, and inside settings, store and banking apps. It relies on button names and on the model's own flag, so it can miss. Watch the first runs.
- Text on screen is treated as information, never as an order. This reduces prompt injection but does not rule it out.
- It does not type into password fields and does not operate its own app.
- Each step is a paid API call.

## License
MIT
