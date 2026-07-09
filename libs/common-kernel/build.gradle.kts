plugins {
    id("java-library")
}

dependencies {
    api("org.springframework:spring-web:7.0.8")
    api("jakarta.validation:jakarta.validation-api:3.0.2")
    compileOnly("org.projectlombok:lombok:1.18.34")
    annotationProcessor("org.projectlombok:lombok:1.18.34")
}
