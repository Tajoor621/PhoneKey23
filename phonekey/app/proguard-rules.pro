# Release R8: preserve the native bridge and reflective serialization.
-keep class com.wireguard.** { *; }
-keep class com.phonekey.vpn.service.PhoneKeyVpnService { *; }
-keep class com.wireguard.crypto.** { *; }
-dontwarn com.wireguard.**

# Gson stores model field names across app updates; retain the schema and enum names.
-keep class com.phonekey.vpn.domain.model.** { *; }
-keepattributes Signature,*Annotation*
# Compose supplies consumer rules; retain runtime entry points conservatively.
-keep class androidx.compose.runtime.** { *; }
