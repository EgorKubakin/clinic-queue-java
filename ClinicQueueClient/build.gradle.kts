plugins {
    application
    id("org.openjfx.javafxplugin") version "0.1.0"
}

repositories {
    mavenCentral()
}

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(25)
    }
}

javafx {
    version = "25"
    modules = listOf("javafx.controls")
}

application {
    mainClass = "lab2.Main"
}

dependencies {
    // Spring Boot: REST API и встроенный сервер Tomcat
    implementation("org.springframework.boot:spring-boot-starter-web:3.5.16")

    // Swagger UI
    implementation("org.springdoc:springdoc-openapi-starter-webmvc-ui:2.9.0")

    // Согласование версий Jackson
    implementation(platform("com.fasterxml.jackson:jackson-bom:2.22.4"))

    // Jackson: JSON-сериализация и десериализация
    implementation("com.fasterxml.jackson.core:jackson-databind")

    // Поддержка LocalTime, LocalDateTime и других типов java.time
    implementation("com.fasterxml.jackson.datatype:jackson-datatype-jsr310")

    // JUnit 5
    testImplementation(platform("org.junit:junit-bom:5.14.4"))
    testImplementation("org.junit.jupiter:junit-jupiter")

    // Запуск JUnit-тестов через Gradle
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

tasks.test {
    useJUnitPlatform()
}