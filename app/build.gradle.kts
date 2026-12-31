plugins {
 id("com.android.application")
 id("org.jetbrains.kotlin.android")
}
android {
 namespace="com.example.mycloner"
 compileSdk=35
 defaultConfig { applicationId="com.example.mycloner"; minSdk=26; targetSdk=28; versionCode=4; versionName="0.3.1" }
 signingConfigs {
  create("orbitDebug") {
   storeFile = rootProject.file("orbit-debug.keystore")
   storePassword = "orbitdebug123"
   keyAlias = "orbitdebug"
   keyPassword = "orbitdebug123"
  }
 }
 compileOptions { sourceCompatibility=JavaVersion.VERSION_17; targetCompatibility=JavaVersion.VERSION_17 }
 kotlinOptions { jvmTarget="17" }
 buildTypes { getByName("debug") { signingConfig = signingConfigs.getByName("orbitDebug") } }
 dependencies {
  val shizukuVersion = "13.1.5"
  implementation("dev.rikka.shizuku:api:$shizukuVersion")
  implementation("dev.rikka.shizuku:provider:$shizukuVersion")
 }
}
