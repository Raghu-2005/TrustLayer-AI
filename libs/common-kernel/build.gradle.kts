plugins {
    id("java-library")
    id("io.spring.dependency-management") version "1.1.6"
}

dependencyManagement {
    imports {
        // Keeps spring-web's version locked to whatever Spring Boot version
        // the rest of the project uses, so a Dependabot bump can never
        // propose an incompatible Spring Framework major version here in
        // isolation (Spring Framework 7.x pairs with Spring Boot 4.x, which
        // this project does not use yet).
        mavenBom("org.springframework.boot:spring-boot-dependencies:3.3.2")
    }
}

dependencies {
    api("org.springframework:spring-web")
    api("jakarta.validation:jakarta.validation-api:3.0.2")
    compileOnly("org.projectlombok:lombok:1.18.46")
    annotationProcessor("org.projectlombok:lombok:1.18.46")
}

