# 消费方混淆规则：SDK 的公开契约不参与混淆，内部实现可裁剪。
-keep public interface com.modelshelf.sdk.ModelLibrary { *; }
-keep public interface com.modelshelf.sdk.ModelLibrarySdk { *; }
-keep public class com.modelshelf.core.** { *; }
