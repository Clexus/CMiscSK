plugins {
    id("java-library")
    id("xyz.jpenilla.run-paper") version "3.0.2"
}

repositories {
    mavenCentral()
    maven {
        name = "papermc-repo"
        url = uri("https://repo.papermc.io/repository/maven-public/")
    }
    maven {
        url = uri("https://repo.xenondevs.xyz/releases")
    }
    maven { url = uri("https://nexus.phoenixdevt.fr/repository/maven-public/") }
    maven { url = uri("https://jitpack.io") }
    maven { url = uri("https://mvn.lumine.io/repository/maven-public/") }
    maven { url = uri("https://mvn.lib.co.nz/public") }
    maven {
        url = uri("https://repo.extendedclip.com/releases/")
    }
}

dependencies {
    compileOnly(fileTree("libs") { include("*.jar") })
    compileOnly("io.lumine:Mythic-Dist:5.12.0-SNAPSHOT")
    compileOnly("me.clip:placeholderapi:2.12.2")
    compileOnly("io.papermc.paper:paper-api:1.21.8-R0.1-SNAPSHOT")
    compileOnly("com.github.YiC200333:XConomyAPI:2.25.1")
    compileOnly("io.lumine:MythicLib-dist:1.7.1-SNAPSHOT")
    compileOnly("me.libraryaddict.disguises:libsdisguises:11.0.15")
    implementation("xyz.xenondevs.invui:invui:2.0.0-alpha.20")
}

java {
    toolchain.languageVersion = JavaLanguageVersion.of(21)
}

tasks {
    runServer {
        // Configure the Minecraft version for our task.
        // This is the only required configuration besides applying the plugin.
        // Your plugin's jar (or shadowJar if present) will be used automatically.
        minecraftVersion("1.21.8")
        jvmArgs("-Xms2G", "-Xmx2G")
    }

    processResources {
        val props = mapOf("version" to version)
        filesMatching("plugin.yml") {
            expand(props)
        }
    }
}
