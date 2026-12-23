# Vascoapp

Aplicativo Android local-first para notícias e alertas de jogos do Vasco. A versão `alpha-1` aguarda revisão e testes em aparelho. A especificação está em [SPEC.md](SPEC.md).

## Como gerar o APK no Android Studio

1. Instale o Android Studio, JDK 17 e Android SDK 35.
2. Abra a pasta raiz do projeto. Se o Gradle Wrapper estiver ausente, instale o Gradle 8.9 e execute na raiz `gradle wrapper --gradle-version 8.9 --distribution-type bin`. O comando gera os arquivos oficiais do Wrapper.
3. Sincronize o projeto com Gradle. No menu **Build**, selecione **Build Bundle(s) / APK(s) > Build APK(s)**.
4. O APK de depuração estará em `app/build/outputs/apk/debug/app-debug.apk`.
5. Transfira o APK para outro dispositivo Android 8.0 ou superior, abra o arquivo e permita a instalação por essa origem quando solicitado.

Também é possível compilar e testar pelo terminal após gerar o Wrapper.

```sh
./gradlew :app:testDebugUnitTest :app:assembleDebug
```

As fontes padrão ficam em `DefaultSources.kt`. Jogos podem ser cadastrados em **Jogos** e os alertas respeitam a permissão do Android e o horário silencioso. A execução em segundo plano depende das restrições do dispositivo.
