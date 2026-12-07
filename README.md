# Meditação Diária

Aplicativo Android para leitura das meditações diárias em português publicadas pelo site [Hablar con Dios](https://hablarcondios.org/pt/meditacao-diaria/). O app carrega o conteúdo do site original em uma WebView; é necessária conexão com a internet.

## Funcionalidades

- Abre a meditação diária no site oficial.
- Usa os links do próprio site para navegar entre os dias.
- Atalho para o calendário do site e botão para atualizar a página.
- Abre links fora do domínio `hablarcondios.org` no navegador ou aplicativo adequado.
- Exibe indicador de carregamento e uma opção para tentar novamente quando a página não carrega.
- Permite ativar, configurar e desativar um lembrete diário local.
- Envia uma notificação que abre o aplicativo ao ser tocada.
- Restaura o lembrete depois que o aparelho reinicia.

## Requisitos

- Docker Engine e Docker Compose.
- Acesso à internet para baixar a imagem do container e as dependências Gradle na primeira compilação.
- Android com WebView atualizado e conexão à internet para ler as meditações.

O container usa a imagem pública [`ghcr.io/cirruslabs/android-sdk:35`](https://github.com/cirruslabs/docker-images-android), Gradle 8.9 e Android SDK API 35. Não é necessário ter Android Studio, Java ou conta do Docker Hub instalados no computador.

## Compilar o APK

Na raiz do repositório, execute:

```sh
docker compose -f compose.yaml run --build --rm android-build
```

O APK de depuração será criado em:

```text
app/build/outputs/apk/debug/app-debug.apk
```

O container de compilação é descartado ao final do comando; o cache de dependências Gradle é temporário.

## Instalar no Android

Transfira `app-debug.apk` para o aparelho e abra o arquivo. Se solicitado, permita a instalação de apps desconhecidos para o aplicativo que abriu o arquivo. Confirme em **Instalar**. A permissão pode ser revogada depois em Configurações do Android.

## Lembrete diário

Toque no ícone de relógio no cabeçalho do app para ativar o lembrete, escolher outro horário ou desativá-lo. Em Android 13 ou mais recente, permita notificações quando o app solicitar. O alarme é inexato de propósito; a economia de bateria do Android pode atrasar a notificação. Se as notificações forem negadas nas configurações do aparelho, o alarme não poderá exibi-las.

## Estrutura do projeto

```text
.
├── app/
│   ├── build.gradle.kts
│   └── src/main/
│       ├── AndroidManifest.xml
│       └── java/org/hablarcondios/meditacaodiaria/
│           ├── MainActivity.kt       # Interface, WebView e configurações do lembrete
│           ├── ReminderReceiver.kt   # Agenda e exibe a notificação diária
│           └── BootReceiver.kt      # Restaura o alarme após reiniciar o aparelho
├── Dockerfile
├── compose.yaml
└── README.md
```

## Configuração Android

- Namespace e application ID: `org.hablarcondios.meditacaodiaria`
- Ícone adaptativo: livro aberto e cruz, em verde, marfim e dourado.
- `minSdk`: 23 (Android 6.0)
- `targetSdk` e `compileSdk`: 35
- Versão do app: 1.0.1 (versionCode 2)

## Conteúdo e atribuição

As meditações permanecem hospedadas no site Hablar con Dios e são exibidas pela WebView. Este projeto não armazena nem republica os textos do site.
