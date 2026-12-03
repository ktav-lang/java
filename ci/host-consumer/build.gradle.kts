import java.nio.file.Files
import java.security.MessageDigest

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

// Strict binding to the explicitly staged native artifact of the same
// PR: every JavaExec (run) gets KTAV_LIB_PATH pointed at that exact
// file, so the candidate NEVER falls back to downloading a release
// native that does not exist yet. No property, no run.
val stagedNative = providers.gradleProperty("ktavNativeLib").orNull
    ?: throw GradleException("pass -PktavNativeLib=<staged libktav_cabi artifact of this PR>")
val stagedNativeFile = file(stagedNative)
if (!stagedNativeFile.isFile) {
    throw GradleException("staged native artifact is missing: " + stagedNativeFile)
}

tasks.withType<JavaExec>().configureEach {
    environment("KTAV_LIB_PATH", stagedNativeFile.absolutePath)
}

// Prove the resolved ktav artifact IS the freshly installed 0.9.0
// candidate jar: exact version, and byte identity (SHA-256) with the
// jar the install step published, passed independently via
// -PinstalledJarChecksum. No assumption about any repo/cache path.
tasks.register("verifyResolved") {
    doLast {
        val expectedChecksum = providers.gradleProperty("installedJarChecksum").orNull
            ?: throw GradleException("pass -PinstalledJarChecksum=<sha256 of the installed ktav-0.9.0.jar>")
        val candidate = configurations.named("runtimeClasspath").get()
            .resolvedConfiguration.resolvedArtifacts.single { artifact ->
                val id = artifact.moduleVersion.id
                id.group == "io.github.ktav-lang" && id.name == "ktav"
            }
        require(candidate.moduleVersion.id.version == "0.9.0")
        val bytes = Files.readAllBytes(candidate.file.toPath())
        val checksum = MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }
        require(checksum == expectedChecksum) { "Resolved JAR differs from the installed candidate" }
    }
}
