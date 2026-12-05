plugins {
    java
}

val pluginVersion = providers.gradleProperty("version").get()
val pluginDescription = providers.gradleProperty("description").get()
val pluginWebsite = providers.gradleProperty("website").get()
val minecraftRange = providers.gradleProperty("minecraft_range").get()

group = providers.gradleProperty("group").get()
version = pluginVersion
description = pluginDescription

java {
    toolchain.languageVersion = JavaLanguageVersion.of(21)
    withSourcesJar()
}

base {
    archivesName = "portalsymmetry"
}

tasks.withType<Jar>().configureEach {
    val suffix = archiveClassifier.orNull?.takeIf { it.isNotBlank() }?.let { "-$it" } ?: ""
    archiveFileName.set("portalsymmetry-$pluginVersion-mc$minecraftRange$suffix.jar")
}

repositories {
    mavenCentral()
    maven("https://repo.papermc.io/repository/maven-public/")
}

dependencies {
    compileOnly("io.papermc.paper:paper-api:1.21.11-R0.1-SNAPSHOT")

    testImplementation("io.papermc.paper:paper-api:1.21.11-R0.1-SNAPSHOT")
    testImplementation(platform("org.junit:junit-bom:5.11.3"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

tasks.processResources {
    val props = mapOf(
        "version" to pluginVersion,
        "description" to pluginDescription,
        "website" to pluginWebsite
    )
    inputs.properties(props)
    filesMatching("plugin.yml") {
        expand(props)
    }
}

tasks.test {
    useJUnitPlatform()
}

tasks.jar {
    from("LICENSE") {
        rename { "${it}_${rootProject.name}" }
    }
}
