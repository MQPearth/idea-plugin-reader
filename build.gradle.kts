plugins {
    kotlin("jvm") version "1.9.25"
    id("org.jetbrains.intellij") version "1.17.3"
}

group = "com.idea.plugin"
version = "0.1.0"

repositories {
    mavenCentral()
}

intellij {
    version.set("2024.3")
    type.set("IC")
    plugins.set(listOf())
}

tasks {
    patchPluginXml {
        sinceBuild.set("243")
        untilBuild.set("999.*")
    }
    runIde {
        jvmArgs("-Xmx2g")
    }
}
