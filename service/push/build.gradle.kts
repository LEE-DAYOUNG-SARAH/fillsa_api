// service:push — 푸시 도메인. 발송 이력 Entity/Repository + FCM 발송기. 앱(스케줄 발송)·어드민(수동 발송)이 공유한다.
plugins {
    kotlin("jvm")
    kotlin("plugin.spring")
    kotlin("plugin.jpa")
    id("io.spring.dependency-management")
}

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(17)
    }
}

val springBootVersion = "3.0.7"
val kotlinLoggingVersion = "3.0.5"

dependencies {
    implementation(project(":util"))
    // 발송 대상(MemberDevice) 조회·무효 토큰 정리
    implementation(project(":service:member"))
    // Member 가 Spring Security UserDetails 를 구현하므로 컴파일에 security-core 필요 (service:member 와 동일)
    implementation("org.springframework.security:spring-security-core:6.0.3")
    implementation("org.springframework.boot:spring-boot-starter-data-jpa:$springBootVersion")
    implementation("io.github.microutils:kotlin-logging-jvm:$kotlinLoggingVersion")

    // FCM (iOS 포함 푸시 발송 — Firebase 프로젝트에 APNs 키 등록 필요)
    implementation("com.google.firebase:firebase-admin:9.3.0")
}

allOpen {
    annotation("jakarta.persistence.Entity")
    annotation("jakarta.persistence.MappedSuperclass")
    annotation("jakarta.persistence.Embeddable")
}
