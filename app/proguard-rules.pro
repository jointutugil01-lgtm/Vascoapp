# O WorkManager e o AlarmManager guardam o nome da classe entre versões do app.
-keep class br.com.crvg.newsapp.worker.** extends androidx.work.ListenableWorker { <init>(...); }
-keep class br.com.crvg.newsapp.worker.MatchAlarmReceiver { <init>(); }

# Nomes de enums são gravados no banco.
-keepclassmembers enum br.com.crvg.newsapp.domain.model.** { *; }

# Anotações usadas só na compilação do jsoup.
-dontwarn org.jspecify.annotations.**

# Mantém nomes e linhas legíveis nos relatos de erro.
-keepattributes SourceFile,LineNumberTable
