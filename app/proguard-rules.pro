# ML Kit finds parts of itself by name at runtime; R8's full mode strips or renames them, and
# creating the barcode scanner then crashes with a NullPointerException inside ML Kit.
-keep class com.google.mlkit.** { *; }
-keep class com.google.android.gms.internal.mlkit_** { *; }
-keep class com.google.android.gms.common.internal.** { *; }
-keep class com.google.firebase.components.** { *; }
