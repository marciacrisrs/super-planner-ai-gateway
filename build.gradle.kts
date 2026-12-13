plugins {
    kotlin("jvm") version "2.2.20"
    kotlin("plugin.serialization") version "2.2.20"
    id("io.ktor.plugin") version "3.2.3"
    id("org.jlleitschuh.gradle.ktlint") version "14.2.0"
    id("dev.detekt") version "2.0.0-alpha.6"
    id("org.sonarqube") version "7.4.0.8496"
    id("org.cyclonedx.bom") version "3.3.0"
    jacoco
    application
}

group = "com.superplanner"
version = "0.1.0"

application {
    mainClass.set("io.ktor.server.netty.EngineMain")
}

dependencies {
    implementation(platform("io.netty:netty-bom:4.2.17.Final"))
    implementation(platform("com.fasterxml.jackson:jackson-bom:2.18.11"))
    implementation("io.ktor:ktor-server-core-jvm")
    implementation("io.ktor:ktor-server-netty-jvm")
    implementation("io.ktor:ktor-server-content-negotiation-jvm")
    implementation("io.ktor:ktor-serialization-kotlinx-json-jvm")
    implementation("io.ktor:ktor-server-call-logging-jvm")
    implementation("io.ktor:ktor-server-status-pages-jvm")
    implementation("io.ktor:ktor-server-auth-jvm")
    implementation("com.google.genai:google-genai:1.71.0")
    implementation("ch.qos.logback:logback-classic:1.5.34")
    testImplementation("io.ktor:ktor-server-test-host-jvm")
    testImplementation("org.jetbrains.kotlin:kotlin-test-junit5")
}

configurations.configureEach {
    resolutionStrategy.eachDependency {
        if (requested.group == "io.netty") {
            useVersion("4.2.17.Final")
            because("keep all Netty modules on a version containing current security fixes")
        }
        if (
            requested.group == "com.fasterxml.jackson.core" ||
            requested.group == "com.fasterxml.jackson.dataformat" ||
            requested.group == "com.fasterxml.jackson.module"
        ) {
            useVersion("2.18.11")
            because("keep Jackson modules on a version containing current security fixes")
        }
        if (requested.group == "com.google.guava" && requested.name == "guava") {
            useVersion("33.7.2-jre")
            because("google-genai brings an older Guava with a known denial-of-service fix pending")
        }
    }
}

kotlin {
    jvmToolchain(21)
}

ktlint {
    version.set("1.6.0")
    ignoreFailures.set(false)
}

detekt {
    config.setFrom(files("$rootDir/config/detekt/detekt.yml"))
    buildUponDefaultConfig = true
}

sonar {
    properties {
        property("sonar.projectKey", "marciacrisrs_super-planner-ai-gateway")
        property("sonar.organization", "marciacrisrs")
        property("sonar.host.url", "https://sonarcloud.io")
        property("sonar.sourceEncoding", "UTF-8")
        property("sonar.sources", "src/main/kotlin")
        property("sonar.tests", "src/test/kotlin")
        property("sonar.kotlin.detekt.reportPaths", "$rootDir/build/reports/detekt/detekt.xml")
        property("sonar.coverage.jacoco.xmlReportPaths", "$rootDir/build/reports/jacoco/test/jacocoTestReport.xml")
        property("sonar.junit.reportPaths", "$rootDir/build/test-results/test")
        property("sonar.coverage.exclusions", "**/Application.kt,**/*Config.kt")
        property("sonar.qualitygate.wait", "true")
    }
}

jacoco {
    toolVersion = "0.8.14"
}

tasks.test {
    useJUnitPlatform()
    finalizedBy(tasks.jacocoTestReport)
}

tasks.jacocoTestReport {
    dependsOn(tasks.test)
    reports {
        xml.required.set(true)
        html.required.set(true)
        csv.required.set(false)
    }
}

tasks.jacocoTestCoverageVerification {
    dependsOn(tasks.jacocoTestReport)
    violationRules {
        rule {
            element = "BUNDLE"
            limit {
                counter = "LINE"
                value = "COVEREDRATIO"
                minimum = "0.80".toBigDecimal()
            }
        }
    }
}

tasks.named("ktlintCheck") {
    dependsOn(tasks.named("ktlintFormat"))
}

tasks.check {
    dependsOn(tasks.jacocoTestCoverageVerification, tasks.ktlintCheck, tasks.detekt)
}

tasks.named("sonar") {
    dependsOn(tasks.detekt, tasks.test, tasks.jacocoTestReport)
}
