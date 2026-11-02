// Libreria dei giorni di chiusura degli uffici del Comune di Valle Verde.
// La usano Scaffale e lo sportello anagrafe. api la costruisce dai sorgenti, con includeBuild in
// settings.gradle.kts: niente più publishToMavenLocal.
plugins {
    `java-library`
    `maven-publish`
}

group = "it.valleverde"
version = "1.4.0"

repositories {
    mavenCentral()
}

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(25)
    }
}

dependencies {
    testImplementation(platform("org.junit:junit-bom:6.0.3"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

tasks.test {
    useJUnitPlatform()
}

publishing {
    publications {
        create<MavenPublication>("library") {
            from(components["java"])
        }
    }
}
