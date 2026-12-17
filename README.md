# Lume 2.0 — aplicativo Android da LLTV Brasil

Aplicativo simples, de botões grandes, para o celular do Arena:
conversar com a Lume, compartilhar a tela, enviar foto/arquivo, abrir a
Roku TV na rede local e navegar em qualquer site. Sem limite de uso,
sem anúncios, sem rastreamento.

Código aberto sob licença MIT, sem bibliotecas de terceiros
(Android/Java puro, sem Gradle).

## Instalar
Baixar o APK da versão mais recente e tocar nele no celular; permitir
"instalar aplicativos desconhecidos" e, se o Play Protect avisar,
"Instalar mesmo assim". No primeiro acesso, criar a senha do app.

## Compartilhar a tela
O código de sessão **não vai embutido** no aplicativo. Toque em
"⚙ Configurar código da tela" e digite o código (ou cole o link de
compartilhamento inteiro); ele fica guardado só no aparelho. Depois é só
tocar em "📱 Compartilhar minha tela" e autorizar — o botão Parar fica
sempre visível e na notificação.

## Compilar do fonte
Requer JDK 17 e Android SDK (build-tools 34, platform android-34):

    bash build.sh

Gera `lume-2.0-v1.0.2.apk` (versionCode 3, Android 8.0+), assinado com a
chave local `debug.keystore` (criada na primeira compilação, nunca
publicar). A receita equivalente para o F-Droid está em
`metadata/br.lltv.lume.yml`; ver `FDROID.md`.

## Estrutura
- `src/br/lltv/lume/` — código-fonte (MainActivity, TelaService, WsClient, Config)
- `res/` — ícones e configuração de rede (HTTP só para a Roku local)
- `fastlane/metadata/android/pt-BR/` — textos e ícone da loja
- `metadata/br.lltv.lume.yml` — receita de build do F-Droid

## Limitações honestas
- "Conversar" abre https://muse.ai/ no navegador do app; o login é lá.
- Favoritos e atalho da Roku são da LLTV Brasil/rede do Arena.
- HTTP sem criptografia liberado só para 192.168.1.113 (Roku local).
