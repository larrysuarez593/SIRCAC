plugins {
    application
}

group = "com.larrysuarez.sirca"
version = "0.1.0"

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

tasks.withType<JavaCompile>().configureEach {
    options.release.set(17)
}

dependencies {
    implementation(project(":domain"))
    runtimeOnly("org.postgresql:postgresql:42.7.15")
}

application {
    mainClass.set("com.larrysuarez.sirca.server.SircaServerApplication")
}
