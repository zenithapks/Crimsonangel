# Consumer proguard rules for :core module
-keep class kotlin.coroutines.jvm.internal.SpillingKt { *; }
-keep class com.dokar.quickjs.** { *; }
-keep class com.crimsonangel.core.sync.supabase.** { *; }
-keepclassmembers class com.crimsonangel.core.sync.supabase.** { *; }
-keep class com.crimsonangel.core.gifts.** { *; }
-keepclassmembers class com.crimsonangel.core.gifts.** { *; }
