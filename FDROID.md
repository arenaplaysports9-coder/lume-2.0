# Lume 2.0 no F-Droid — pacote pronto (não enviado)

O F-Droid exige código aberto e compila o app do fonte. Este projeto já está
organizado para isso; falta só o repositório público e o envio do pedido.

## O que já está pronto
- Licença MIT (`LICENSE`), sem bibliotecas de terceiros (Android/Java puro).
- Nenhum segredo no fonte: o código de sessão da tela é digitado pelo usuário
  no app (botão "⚙ Configurar código da tela", aceita colar o link inteiro)
  e fica só no aparelho. Conferido no fonte e no APK 1.0.2.
- Metadados da loja em pt-BR: `fastlane/metadata/android/pt-BR/`
  (título, descrições, changelog da 1.0.2 e ícone 512px).
- Receita de build sem Gradle: `metadata/br.lltv.lume.yml`
  (aapt2 + javac + d8 + zipalign, versionName 1.0.2 / versionCode 3).
- `.gitignore` exclui JDK/SDK locais, APKs e a chave de assinatura.

## O que falta (decisão/conta do Arena)
1. Criar repositório público no GitHub ou GitLab (conta dele) e publicar
   este projeto (sem `jdk/`, `sdk/`, `*.apk`, `debug.keystore`).
2. Marcar a versão com a tag `v1.0.2`.
3. Trocar `TODO` em `metadata/br.lltv.lume.yml` pelo endereço do repositório.
4. Enviar o Request For Packaging (texto abaixo) em
   https://gitlab.com/fdroid/rfp/-/issues — só com confirmação do Arena.
5. Aguardar revisão do F-Droid; possíveis apontamentos: serviço de rede não
   livre (muse.ai/LLTV/Google) entra como AntiFeature NonFreeNet, e os
   favoritos são da LLTV Brasil.

## Texto pronto do Request For Packaging (colar no GitLab do F-Droid)

Title: Lume 2.0

- Source code: https://github.com/TODO/lume-2.0
- License: MIT
- App: br.lltv.lume, version 1.0.2 (versionCode 3), tag v1.0.2
- Summary: Big-button browser, screen sharing and LLTV Brasil shortcuts.
- Description: Android app with a built-in browser (any site, quick
  favorites), MediaProjection screen sharing to a user-configured server
  (session code entered in the app, stored only on device, nothing embedded),
  photo/file sending and a local-network Roku shortcut. No ads, no tracking,
  no third-party libraries — plain Android/Java, builds without Gradle
  (aapt2 + javac + d8 + zipalign; recipe in metadata/br.lltv.lume.yml).
- Anti-features: NonFreeNet (muse.ai chat, LLTV Brasil sites, Google search
  fallback in the browser).
- Fastlane metadata: fastlane/metadata/android/pt-BR/
