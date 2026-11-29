// Top-level build file where you can add configuration options common to all sub-projects/modules.
plugins {
  alias(libs.plugins.android.application) apply false
  alias(libs.plugins.android.library) apply false
  alias(libs.plugins.kotlin.compose) apply false
  alias(libs.plugins.kotlin.jvm) apply false
  alias(libs.plugins.kotlin.serialization) apply false
  alias(libs.plugins.google.devtools.ksp) apply false
  alias(libs.plugins.hilt.android) apply false
  alias(libs.plugins.secrets) apply false
  alias(libs.plugins.google.services) apply false
}

subprojects {
  configurations.configureEach {
    resolutionStrategy {
      force("org.jetbrains.kotlin:kotlin-metadata-jvm:${libs.versions.kotlin.get()}")
    }
  }
}

// Guardrail (M0 T01 / Security Guide): fail build if unauthorized network libraries
// (Retrofit / OkHttp / Ktor / Volley) are added to any module without review.
val checkNoUnauthorizedNetworkDependencies by tasks.registering {
  group = "verification"
  description = "Fails the build if Retrofit, OkHttp, Ktor, or Volley are declared in any module."

  val bannedGroups = listOf(
    "com.squareup.retrofit2",
    "com.squareup.okhttp3",
    "io.ktor",
    "com.android.volley",
  )

  val declaredDependencies: List<String> = subprojects.flatMap { sub ->
    sub.configurations
      .filter { cfg ->
        !cfg.name.contains("Test", ignoreCase = true)
      }
      .flatMap { cfg ->
        cfg.allDependencies.mapNotNull { dep ->
          val group = dep.group ?: return@mapNotNull null
          "${sub.path}:${cfg.name} -> $group:${dep.name}"
        }
      }
  }.distinct()

  inputs.property("bannedGroups", bannedGroups)
  inputs.property("declaredDependencies", declaredDependencies)

  doLast {
    @Suppress("UNCHECKED_CAST")
    val deps = inputs.properties["declaredDependencies"] as List<String>
    @Suppress("UNCHECKED_CAST")
    val banned = inputs.properties["bannedGroups"] as List<String>
    val violations = deps.filter { entry ->
      val coord = entry.substringAfter(" -> ")
      banned.any { group -> coord.startsWith("$group:") }
    }
    if (violations.isNotEmpty()) {
      throw GradleException(
        "Unauthorized network dependencies detected (V1.1 is offline-first; requires review & issue): " +
          violations.joinToString(", ")
      )
    }
  }
}
