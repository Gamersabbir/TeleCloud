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

# Navigation type-safe routes are resolved REFLECTIVELY BY CLASS NAME at
# runtime (NavHost graph building, SavedStateHandle.toRoute<...>()) inside
# ViewModel constructors. If the generated $$serializer classes are stripped
# or renamed, the release build crashes instantly with
# "Serializer for class ... is not found" while debug builds work. Keep the
# serializer-bearing packages fully intact (names + members) so reflective
# lookups always succeed, whichever lookup path kotlinx.serialization uses.
-keep class **$$serializer { *; }
-keepclassmembers class ** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep class com.sabbirtop111.sabbircloud.presentation.navigation.** { *; }
-keep class com.sabbirtop111.sabbircloud.presentation.collection.** { *; }

# R8 full mode strips the no-arg constructor of ComponentRegistrar
# implementations (the firebase-components keep rule names no members), so
# ML Kit's CommonComponentRegistrar is never instantiated reflectively at
# startup, SharedPrefManager is missing from MlKitContext, and
# GmsDocumentScanning.getClient() throws a NullPointerException (release only).
-keep class * implements com.google.firebase.components.ComponentRegistrar {
    public <init>();
}
-keep class com.google.mlkit.common.internal.CommonComponentRegistrar {
    public <init>();
}

# ML Kit Document Scanner (Play services flavor)
-keep class com.google.mlkit.vision.documentscanner.** { *; }
-keep class com.google.android.gms.mlkit_document_scanner.** { *; }
-keep class com.google.android.gms.internal.mlkit_document_scanner.** { *; }
-keep class com.google.android.gms.internal.mlkit_common.** { *; }
-dontwarn com.google.mlkit.vision.documentscanner.**
