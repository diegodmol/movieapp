# Gson lê os DTOs por reflexão: mantém classes, campos e o construtor sem argumentos
# (é ele que aplica os valores padrão dos campos ausentes na resposta da API).
-keepattributes Signature
-keepattributes *Annotation*
-keep class com.movieapp.data.remote.dto.** { *; }

-keepclassmembers,allowobfuscation class * {
  @com.google.gson.annotations.SerializedName <fields>;
}

-dontwarn okhttp3.**
-dontwarn retrofit2.**
