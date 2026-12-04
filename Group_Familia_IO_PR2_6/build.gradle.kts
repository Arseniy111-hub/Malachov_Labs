plugins {
    kotlin("jvm") version "2.0.21"
    application
}

repositories {
    mavenCentral()
}

application {
    mainClass.set("pr2.MainKt")
}

tasks.withType<JavaExec>().configureEach {
    standardInput = System.`in`
    workingDir = projectDir
    jvmArgs(
        "-Dfile.encoding=UTF-8",
        "-Dsun.stdout.encoding=UTF-8",
        "-Dsun.stderr.encoding=UTF-8",
        "-Dconsole.encoding=UTF-8",
    )
}

tasks.named<JavaExec>("run") {
    args("27", "9")
}
