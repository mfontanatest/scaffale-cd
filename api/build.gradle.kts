import org.springframework.boot.gradle.plugin.SpringBootPlugin

plugins {
    java
    jacoco
    checkstyle
    id("org.springframework.boot") version "4.1.1"
    id("com.github.spotbugs") version "6.5.13"
}

group = "it.valleverde"
// La versione è in gradle.properties: la scrive build.sh, nella cartella sopra.

repositories {
    mavenCentral()
}

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(25)
    }
}

dependencies {
    implementation(platform(SpringBootPlugin.BOM_COORDINATES))
    implementation("org.springframework.boot:spring-boot-starter-webmvc")
    implementation("org.springframework.boot:spring-boot-starter-validation")
    implementation("org.springframework.boot:spring-boot-starter-jdbc")
    implementation("org.springframework.boot:spring-boot-starter-flyway")
    implementation("org.springframework.boot:spring-boot-starter-actuator")
    implementation("org.flywaydb:flyway-database-postgresql")
    // Dalla build inclusa (settings.gradle.kts), cioè dai sorgenti di closing-days/.
    implementation("it.valleverde:closing-days:1.4.0")
    runtimeOnly("org.postgresql:postgresql")
    testImplementation("org.springframework.boot:spring-boot-starter-test")
    testImplementation("org.springframework.boot:spring-boot-starter-webmvc-test")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

tasks.test {
    useJUnitPlatform()
}

// Il quality gate: stile, bug comuni e copertura fermano la build, con ./gradlew check (e quindi
// ./gradlew build e docker build) e anche con ./gradlew test, perché girano subito dopo i test.

// Stile: le regole di config/checkstyle/checkstyle.xml, che il codice di oggi rispetta. Nessun
// avviso ammesso: un avviso viene solo da codice nuovo o cambiato.
checkstyle {
    toolVersion = "14.3.0"
    maxWarnings = 0
}

// Bug comuni: al livello predefinito, senza eccezioni per categoria. Le eccezioni, una per una e con
// il motivo, sono in config/spotbugs/exclude.xml.
spotbugs {
    toolVersion = "4.10.5"
    excludeFilter = file("config/spotbugs/exclude.xml")
}
tasks.spotbugsMain {
    reports.create("html") {
        required = true
    }
}

// Copertura: almeno l'80% delle righe in ogni classe, quindi anche in ogni classe nuova. Le classi
// che oggi sono sotto la soglia restano fuori, finché qualcuno non scrive i loro test: l'elenco si
// accorcia, non si allunga.
jacoco {
    toolVersion = "0.8.15"
}
tasks.jacocoTestCoverageVerification {
    violationRules {
        rule {
            element = "CLASS"
            excludes = listOf(
                "it.valleverde.scaffale.ScaffaleApplication",       // main: lo avvia java -jar
                "it.valleverde.scaffale.loan.LoanController",       // prestiti di un iscritto, promemoria
                "it.valleverde.scaffale.loan.LoanRepository",       // prestiti di un iscritto, promemoria
                "it.valleverde.scaffale.reservation.ReservationController", // coda e annullamento senza test
            )
            limit {
                counter = "LINE"
                minimum = "0.80".toBigDecimal()
            }
        }
    }
}
tasks.check {
    dependsOn(tasks.jacocoTestCoverageVerification)
}
tasks.test {
    finalizedBy(tasks.checkstyleMain, tasks.spotbugsMain, tasks.jacocoTestCoverageVerification)
}

// I test unitari di closing-days: una build inclusa non esegue i suoi test da sola, quindi check li
// chiede, e docker build li esegue con quelli di api.
tasks.check {
    dependsOn(gradle.includedBuild("closing-days").task(":test"))
}
