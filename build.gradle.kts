plugins {
    java
    id("org.springframework.boot") version "3.4.2"
    id("io.spring.dependency-management") version "1.1.5"
}

group = "com.mohamedbentaher"
version = "0.1.0"

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(21)
    }
}

repositories {
    mavenCentral()
}

val jjwtVersion = "0.12.5"
val testcontainersVersion = "1.20.6"

dependencyManagement {
    imports {
        mavenBom("org.testcontainers:testcontainers-bom:$testcontainersVersion")
    }
}

dependencies {
    // Web: REST controllers
    implementation("org.springframework.boot:spring-boot-starter-web")

    // JPA + Hibernate
    implementation("org.springframework.boot:spring-boot-starter-data-jpa")

    // Postgres driver
    runtimeOnly("org.postgresql:postgresql")

    // Bean Validation (@Valid, @NotNull, etc.)
    implementation("org.springframework.boot:spring-boot-starter-validation")

    // Spring Security
    implementation("org.springframework.boot:spring-boot-starter-security")

    // JWT issuing/parsing for the /auth/login endpoint
    implementation("io.jsonwebtoken:jjwt-api:$jjwtVersion")
    runtimeOnly("io.jsonwebtoken:jjwt-impl:$jjwtVersion")
    runtimeOnly("io.jsonwebtoken:jjwt-jackson:$jjwtVersion")

    // Actuator: /health, /metrics
    implementation("org.springframework.boot:spring-boot-starter-actuator")

    // Lombok: optional, cuts getter/setter/constructor boilerplate
    compileOnly("org.projectlombok:lombok")
    annotationProcessor("org.projectlombok:lombok")

    // Swagger / OpenAPI docs
    implementation("org.springdoc:springdoc-openapi-starter-webmvc-ui:2.5.0")

    // ===== Test dependencies =====

    // JUnit 5 + Mockito + Spring test utilities
    testImplementation("org.springframework.boot:spring-boot-starter-test")

    // Spring Security test helpers (mockUser, JWT test support)
    testImplementation("org.springframework.security:spring-security-test")

    // Testcontainers: real Postgres in integration tests, not H2
    testImplementation("org.testcontainers:junit-jupiter")
    testImplementation("org.testcontainers:postgresql")

    testCompileOnly("org.projectlombok:lombok")
    testAnnotationProcessor("org.projectlombok:lombok")

    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
    testRuntimeOnly("com.h2database:h2")
}

tasks.withType<Test> {
    useJUnitPlatform()
}