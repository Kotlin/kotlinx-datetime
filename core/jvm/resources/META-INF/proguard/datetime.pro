# We depend on kotlinx-serialization as compileOnly.
# If the serializers don't get used, the library works properly even without the
# kotlinx-serialization dependency, but Proguard emits warnings about datetime
# classes mentioning some serialization-related entities.
# These rules should not cause problems: if a project actually relies on
# serialization, then much more than just these two classes will be required,
# so telling Proguard not to worry if these two are missing will not prevent it
# from emitting errors for code that does use serialization but somehow forgot
# to depend on it.
-dontwarn kotlinx.serialization.KSerializer
-dontwarn kotlinx.serialization.Serializable
# We use java.time.zone.ZoneRulesProvider to get information about time zone database version on JVM.
# The API is unavailable on Android and we fallback to other alternatives there,
# but we still refer to ZoneRulesProvider from the compiled code.
# To avoid warnings about this class on the users side, let's simply suppress it.
-dontwarn java.time.zone.ZoneRulesProvider
