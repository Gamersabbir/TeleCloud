# Debug logging is a user-facing setting, so Log calls must survive R8.
# Never add -assumenosideeffects for android.util.Log here.
-keep class com.sabbirtop111.sabbircloud.core.common.SafeLog { *; }
-keep class android.util.Log { *; }

# TDLib is reached through JNI, so its classes and native callbacks must stay.
-keep class org.drinkless.tdlib.** { *; }
-keepclasseswithmembernames,includedescriptorclasses class * {
    native <methods>;
}

# Room entities are constructed reflectively by generated code.
-keep class com.sabbirtop111.sabbircloud.data.local.entity.** { *; }
-keep class com.sabbirtop111.sabbircloud.data.local.dao.** { *; }

# kotlinx.serialization keeps generated serializers on the classes themselves.
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.**
-keepclassmembers class com.sabbirtop111.sabbircloud.data.remote.telegram.** {
    *** Companion;
    kotlinx.serialization.KSerializer serializer(...);
}
-keepclasseswithmembers class com.sabbirtop111.sabbircloud.data.remote.telegram.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# kotlinx.serialization serializers are resolved REFLECTIVELY at runtime
# (Navigation type-safe routes, JSON payloads). R8 must not strip or rename
# the generated $$serializer classes or Companion.serializer() methods,
# otherwise release builds crash on first composition with
# "Serializer for class ... is not found" while debug/desktop builds work.
# This must cover ALL @Serializable classes (navigation routes, GitHub
# release model, file base, collection sections, telegram models, ...),
# not just one package.
-keepattributes *Annotation*, InnerClasses, EnclosingMethod
-keep class *$$serializer { *; }
-keepclassmembers class *$$serializer { *; }
-if @kotlinx.serialization.Serializable class ** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keepclassmembers class <1> {
    kotlinx.serialization.KSerializer serializer(...);
}
-if @kotlinx.serialization.Serializable class ** {
    <fields>;
}
-keepclassmembers class * {
    @kotlinx.serialization.Serializable <fields>;
}
-if @kotlinx.serialization.Serializable class ** {
    *** INSTANCE;
}
-keepclassmembers class * {
    public static final * INSTANCE;
}
-dontwarn kotlinx.serialization.**
