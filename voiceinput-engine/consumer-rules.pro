# 宿主开启 R8 后仍必须保留 JNI 桥接类与 native 方法名
-keep class com.k2fsa.sherpa.onnx.** { *; }
-keepclasseswithmembernames class * { native <methods>; }
