import org.springframework.boot.gradle.tasks.run.BootRun

plugins {
	java
	id("org.springframework.boot") version "4.2.0"
	id("io.spring.dependency-management") version "1.1.7"
}

group = "com.geopetrolitixai"
version = "0.0.1-SNAPSHOT"

java {
	toolchain {
		languageVersion = JavaLanguageVersion.of(25)
	}
}

repositories {
	mavenCentral()
}

dependencies {
	implementation("org.springframework.boot:spring-boot-data-jpa:4.1.0")
	implementation("org.hibernate.orm:hibernate-core:7.4.17.Final")
	implementation("jakarta.persistence:jakarta.persistence-api:3.2.0")
	implementation("org.springframework.boot:spring-boot-starter-data-redis")
	implementation("org.springframework.boot:spring-boot-starter-flyway")
	implementation("org.springframework.boot:spring-boot-starter-security")
	implementation("org.springframework.boot:spring-boot-starter-security-oauth2-resource-server")
	implementation("org.springframework.boot:spring-boot-starter-validation")
	implementation("org.springframework.boot:spring-boot-starter-webmvc")
	implementation("org.flywaydb:flyway-database-postgresql")
	implementation("org.springframework.boot:spring-boot-starter-actuator")

// TDengine (JDBC nativo)
	implementation("com.taosdata.jdbc:taos-jdbcdriver:3.4.0")

// S3 (MinIO/Silo compatible)
	implementation("software.amazon.awssdk:s3:2.29.0")

// Arrow (opt-in para /frames)
	implementation("org.apache.arrow:arrow-vector:17.0.0")
	implementation("org.apache.arrow:arrow-memory-unsafe:17.0.0")




	runtimeOnly("org.postgresql:postgresql")
	testImplementation("org.springframework.boot:spring-boot-starter-data-redis-test")
	testImplementation("org.springframework.boot:spring-boot-starter-flyway-test")
	testImplementation("org.springframework.boot:spring-boot-starter-security-oauth2-resource-server-test")
	testImplementation("org.springframework.boot:spring-boot-starter-security-test")
	testImplementation("org.springframework.boot:spring-boot-starter-validation-test")
	testImplementation("org.springframework.boot:spring-boot-starter-webmvc-test")

	// Testcontainers (para pruebas de integración)
	testImplementation("org.testcontainers:postgresql:1.20.4")
	testImplementation("org.testcontainers:junit-jupiter:1.20.4")

	testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

tasks.withType<Test> {
	useJUnitPlatform()
}

tasks.named<BootRun>("bootRun") {
	jvmArgs(
		"--add-opens=java.base/java.nio=org.apache.arrow.memory.core,ALL-UNNAMED",
		"--enable-native-access=io.netty.common",
		"--sun-misc-unsafe-memory-access=allow",
	)
}