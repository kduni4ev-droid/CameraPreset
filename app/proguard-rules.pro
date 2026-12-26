# Keep CameraPreset data classes and enums
-keep class com.kduni4ev.camerapreset.data.** { *; }

# Keep CameraX & Camera2 interop classes
-keep class androidx.camera.** { *; }
-dontwarn androidx.camera.**
