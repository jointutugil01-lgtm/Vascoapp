# Colina News (Vascoapp)

Aplicativo Android para notícias e alertas de jogos do Vasco. Roda inteiro no aparelho, sem servidor próprio. A especificação original está em [SPEC.md](SPEC.md).

## Instalar uma versão nova

Versão pronta, para qualquer pessoa: abra [a última versão](https://github.com/jointutugil01-lgtm/Vascoapp/releases/latest) no celular, baixe o arquivo `.apk` e confirme a instalação (Android 8.0 ou superior). Da v5.2 em diante, o próprio app avisa quando sai uma nova. Cada versão que chega à `main` é publicada ali sozinha.

Versão em teste, antes de ir para a `main`:

1. Na aba **Actions** do GitHub, abra a execução mais recente de **Build APK**.
2. Em **Artifacts**, baixe `Colina_News_v…` e extraia o APK.

A versão instala por cima da anterior, sem perder dados, desde que as duas tenham a assinatura fixa. Se o nome do arquivo terminar em `SEM_ASSINATURA_FIXA`, os secrets abaixo não estão configurados.

## Assinatura fixa

Em **Settings > Secrets and variables > Actions**, o repositório precisa de:

- `SIGNING_KEYSTORE_BASE64`: o arquivo da chave, em Base64.
- `SIGNING_PASSWORD`: a senha da chave.

Guarde uma cópia da chave fora do GitHub. Sem ela, será preciso desinstalar o app para atualizar. Nunca envie a chave ao repositório, que é público.

## Mudar a versão

Altere `appVersionName` e aumente `appVersionCode` em `app/build.gradle.kts`. O nome do APK acompanha.

## Compilar no computador

Com JDK 17 e Android SDK 35:

```sh
./gradlew testDebugUnitTest lintDebug assembleRelease
```

## Onde ficam os dados

- Fontes de notícias: `DefaultSources.kt`. Regras de cada fonte: `SourcePolicy.kt`.
- Jogos e classificação: `dados/jogos.json`. Para atualizar, peça a qualquer IA com acesso ao repositório: **"Atualizar tabela de jogos"**. O passo a passo está em [AGENTS.md](AGENTS.md), e os aparelhos recebem sem APK novo.
