plugins {
    kotlin("jvm") version "2.0.21"
    application
}

repositories { mavenCentral() }
dependencies { implementation("org.apache.commons:commons-math3:3.6.1") }
kotlin { jvmToolchain(21) }
application { mainClass.set("pr4.MainKt") }

tasks.withType<JavaExec>().configureEach {
    javaLauncher.set(javaToolchains.launcherFor { languageVersion.set(JavaLanguageVersion.of(21)) })
    jvmArgs("-Dfile.encoding=UTF-8", "-Dstdout.encoding=UTF-8", "-Dstderr.encoding=UTF-8",
        "-Dsun.stdout.encoding=UTF-8", "-Dsun.stderr.encoding=UTF-8", "-Djava.awt.headless=true")
}
