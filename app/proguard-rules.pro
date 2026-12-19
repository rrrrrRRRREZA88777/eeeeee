# Keep OpenCV JNI entry points and Android components discoverable by the framework.
-keep class org.opencv.** { *; }
-keepclasseswithmembers class * { native <methods>; }
