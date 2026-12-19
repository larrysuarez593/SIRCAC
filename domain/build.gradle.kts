plugins {
    `java-library`
}

java {
    sourceCompatibility = JavaVersion.VERSION_11
    targetCompatibility = JavaVersion.VERSION_11
}

// Mantiene los paquetes existentes para que los consumidores no requieran
// cambios de imports al depender del módulo de dominio.
sourceSets {
    main {
        java.srcDir("src/main/java")
    }
}

dependencies {
    testImplementation("junit:junit:4.13.2")
}
