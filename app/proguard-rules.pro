# Keep Android components and CameraX lifecycle entry points safe under R8.
-keep class com.multilivestudio.app.MainActivity { *; }
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod
-dontwarn javax.annotation.**
