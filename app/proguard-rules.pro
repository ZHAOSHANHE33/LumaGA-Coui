# Protobuf generated code is reflected upon by the runtime.
-keep class com.google.protobuf.** { *; }
-dontwarn com.google.protobuf.**

# 腾讯 Bugly 崩溃监控
-dontwarn com.tencent.bugly.**
-keep public class com.tencent.bugly.**{*;}

# R8 只看静态引用，会报告一些永远不会走到的可选分支缺类。
-dontwarn javax.annotation.**
-dontwarn org.slf4j.**
-dontwarn io.grpc.**
-dontwarn com.google.errorprone.annotations.**

# Coil 的解码器/取图器通过工厂注册，保留其实现类入口。
-keep class coil.decode.** { *; }
-keep class coil.fetch.** { *; }

# 业务包与 JNI 桥接由 logic/consumer-rules.pro 统一 keep：
# Rust 侧按精确类名与方法名查找 com.bugenzhao.mnga.*，不能混淆。
