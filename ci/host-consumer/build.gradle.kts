// Host consumer for the installed candidate: resolves the REAL
// io.github.ktav-lang:ktav package from the ISOLATED install repo that
// the CI job published with publishToMavenLocal (never the repo's own
// :lib project, never the default ~/.m2). The exact 0.9.0 coordinate
// is required, so any other installed version fails the resolution
// instead of silently substituting 0.8.1.
plugins {
    application
}

repositories {
    mavenLocal()
    mavenCentral()
}

dependencies {
    implementation("io.github.ktav-lang:ktav:0.9.0")
}

application {
    mainClass.set("consumer.Smoke")
}

// Prove the resolved ktav artifact IS the freshly installed 0.9.0
// candidate jar from the isolated repo: exact version and file located
// inside the repo directory passed via -PinstalledRepo.
tasks.register("verifyResolved") {
    doLast {
        val installedRepo = providers.gradleProperty("installedRepo").orNull
            ?: throw GradleException("pass -PinstalledRepo=<isolated maven repo dir>")
        val repoRoot = java.nio.file.Path.of(installedRepo).toAbsolutePath().normalize()
        configurations.named("runtimeClasspath").get()
            .resolvedConfiguration.resolvedArtifacts.forEach { artifact ->
                val id = artifact.moduleVersion.id
                println("resolved: " + id + " -> " + artifact.file)
                if (id.group == "io.github.ktav-lang" && id.name == "ktav") {
                    if (id.version != "0.9.0") {
                        throw GradleException("installed ktav version is not 0.9.0: " + id.version)
                    }
                    val file = artifact.file.toPath().toAbsolutePath().normalize()
                    if (!file.startsWith(repoRoot)) {
                        throw GradleException(
                            "resolved ktav artifact is outside the isolated install repo: " + file)
                    }
                }
            }
    }
}
