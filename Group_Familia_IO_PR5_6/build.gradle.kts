plugins {
    kotlin("jvm") version "2.0.21"
    application
}

repositories { mavenCentral() }
kotlin { jvmToolchain(21) }
application { mainClass.set("pr5.MainKt") }

tasks.withType<JavaExec>().configureEach {
    javaLauncher.set(javaToolchains.launcherFor { languageVersion.set(JavaLanguageVersion.of(21)) })
    jvmArgs("-Dfile.encoding=UTF-8", "-Dstdout.encoding=UTF-8", "-Dstderr.encoding=UTF-8",
        "-Dsun.stdout.encoding=UTF-8", "-Dsun.stderr.encoding=UTF-8", "-Djava.awt.headless=true")
}
