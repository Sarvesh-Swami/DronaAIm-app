# Retrofit, OkHttp, kotlinx.serialization and Amplify ship their own consumer rules.
# Keep our API data classes (serializers are looked up by reflection from Retrofit's converter).
-keep class ai.dronaaim.mobile.data.api.dto.** { *; }
-keepattributes Signature, InnerClasses, EnclosingMethod, *Annotation*
