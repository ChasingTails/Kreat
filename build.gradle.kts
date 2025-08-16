plugins {
    kotlin("jvm") version "2.2.0"
    application
}

group = "gay.tinya"
version = "1.0-SNAPSHOT"

repositories {
    mavenCentral()
}

dependencies {
    testImplementation(kotlin("test"))
}

tasks.test {
    useJUnitPlatform()
}
application {
    // Specify your main class with the full package path
    mainClass.set("gay.tinya.MainKt") // replace with your main file package
}
kotlin {
    jvmToolchain(24)
}