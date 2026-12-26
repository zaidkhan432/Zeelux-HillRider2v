import java.io.File
import java.util.Base64

// Top-level build file where you can add configuration options common to all sub-projects/modules.
plugins {
  alias(libs.plugins.android.application) apply false
  alias(libs.plugins.kotlin.compose) apply false
  alias(libs.plugins.google.devtools.ksp) apply false
  alias(libs.plugins.secrets) apply false
  alias(libs.plugins.google.services) apply false
}

// Ensures root/debug.keystore exists before :app:validateSigningDebug without modifying
// protected signingConfigs in app/build.gradle.kts or overwriting an existing debug.keystore.
val ensureDebugKeystore = tasks.register("ensureDebugKeystore") {
  val keystoreFile = layout.projectDirectory.file("debug.keystore").asFile
  val base64File = layout.projectDirectory.file("debug.keystore.base64").asFile
  doLast {
    if (!keystoreFile.exists()) {
      if (base64File.exists()) {
        val decoded = Base64.getMimeDecoder().decode(base64File.readText().trim())
        keystoreFile.writeBytes(decoded)
      } else {
        val javaHome = System.getProperty("java.home")
        val keytoolBin = if (javaHome != null) {
          val candidate = File(javaHome, "bin/keytool")
          if (candidate.exists()) candidate.absolutePath else "keytool"
        } else {
          "keytool"
        }
        val proc = ProcessBuilder(
          keytoolBin, "-genkeypair", "-v",
          "-keystore", keystoreFile.absolutePath,
          "-storepass", "android",
          "-alias", "androiddebugkey",
          "-keypass", "android",
          "-keyalg", "RSA",
          "-keysize", "2048",
          "-validity", "10000",
          "-dname", "CN=Android Debug,O=Android,C=US"
        ).redirectErrorStream(true).start()
        val exitCode = proc.waitFor()
        if (exitCode != 0) {
          val out = proc.inputStream.bufferedReader().readText()
          throw GradleException("Failed to generate debug.keystore (exit $exitCode): $out")
        }
      }
    }
  }
}

subprojects {
  tasks.matching { it.name == "validateSigningDebug" }.configureEach {
    dependsOn(ensureDebugKeystore)
  }
}
