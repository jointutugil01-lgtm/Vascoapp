# Club News

Aplicativo Android local-first para notícias e alertas de partidas do Vasco. A especificação completa está em [SPEC.md](SPEC.md).

## Sprint 1

Inclui configuração Android, regras de domínio e persistência Room. A interface, a sincronização e a entrada do aplicativo serão implementadas nas próximas sprints.

## Compilação

Requer JDK 17, Android SDK 35 e Gradle 8.9. Configure o SDK no Android Studio ou por `ANDROID_HOME`.

```sh
gradle :app:testDebugUnitTest :app:assembleDebug
```

O APK de depuração será gerado em `app/build/outputs/apk/debug/`. Nesta sprint ainda não há atividade inicial.
