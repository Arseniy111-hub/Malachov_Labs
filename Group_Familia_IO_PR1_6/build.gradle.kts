plugins {
    kotlin("jvm") version "2.0.21"
    application
}

repositories {
    mavenCentral()
}

application {
    mainClass.set("pr1.MainKt")
}

tasks.named<JavaExec>("run") {
    standardInput = System.`in`
    workingDir = projectDir
    args("27", "9")
    jvmArgs("-Dstdout.encoding=UTF-8", "-Dstderr.encoding=UTF-8")
}
