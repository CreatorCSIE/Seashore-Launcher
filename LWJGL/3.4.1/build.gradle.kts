plugins {
    java
}

val lwjglVersion = "3.4.1"
group = "org.lwjgl.glfw"

configurations {
    create("lwjglModules") {
        isCanBeResolved = true
    }
}

dependencies {
    compileOnly(fileTree(mapOf("dir" to "../compileOnly", "include" to listOf("*.jar"))))
    implementation(fileTree(mapOf("dir" to "libs/$lwjglVersion", "include" to listOf("*.jar"))))
    add(
        "lwjglModules",
        fileTree(mapOf("dir" to "libs/$lwjglVersion", "include" to listOf("*.jar")))
    )
    add("lwjglModules", project(":LWJGL:patches"))
    implementation(project(":LWJGL:patches"))
    implementation(libs.jspecify) // lwjgl3.3.3 has jsr305 included as a jar

}

tasks.jar {
    // 被排除的模块只经 doLast 复制、不参与合并，需显式声明为输入，
    // 否则更新这些 jar 后任务会误判 UP-TO-DATE，导致排除模块不复制
    inputs.files(configurations["lwjglModules"])

    // Modules to copy over to the components directory instead of patching and merging
    val excludedModules = arrayOf(
        "lwjgl-lwjglx.jar",
        "lwjgl.jar",
        "jsr305.jar",
        "lwjgl-freetype.jar",
        "lwjgl-jemalloc.jar",
        "lwjgl-nanovg.jar",
        "lwjgl-openal.jar",
        "lwjgl-stb.jar",
        "lwjgl-tinyfd.jar",
        "lwjgl-shaderc.jar",
        "lwjgl-spvc.jar",
        "lwjgl-vma.jar",
        "lwjgl-vulkan.jar",
        "lwjgl-spng.jar"
    )

    duplicatesStrategy = DuplicatesStrategy.EXCLUDE
    archiveBaseName.set("lwjgl-${lwjglVersion}-merged-modules")
    destinationDirectory.set(file("$rootDir/ZalithLauncher/src/main/assets/app_runtime/lwjgl/${lwjglVersion}"))

    from({
        // Ensure that the core lwjgl jar is processed first so duplicates in META-INF from other classes
        // are ignored. This avoids InvalidModuleDescriptorException due to say, using the module-info.class
        // from lwjgl-jemalloc.
        val includedModules = configurations["lwjglModules"].filter { dep ->
            !excludedModules.any { it == dep.name }
        }
        val coreJar = includedModules.find { it.name == "lwjgl.jar" }
        val jarList =
            if (coreJar != null) listOf(coreJar) + (includedModules - coreJar) else includedModules
        println("Merging LWJGL $lwjglVersion modules in the order: ")
        jarList.map {
            println(it.name)
            if (it.isDirectory) it else zipTree(it)
        }
    })

    // 让 jar 可复现，保证 manifest.json 的 SHA-1 清单在重新构建时保持稳定
    isPreserveFileTimestamps = false
    isReproducibleFileOrder = true

    doLast {
        val excludedModulesFileList = excludedModules.flatMap { fileName ->
            // ★Seashore C 路线：lwjgl-lwjglx.jar 原件不再原样拷贝，
            // 由 lwjglxPatched 任务输出重打版（剔 Display*.class + 注入源码覆写编译版）
            if (fileName == "lwjgl-lwjglx.jar") emptyList()
            else configurations["lwjglModules"].filter { it.name == fileName }
        }
        copy {
            // Copy excluded modules to the lwjgl classes dir
            from(excludedModulesFileList)
            into(archiveFile.get().asFile.parentFile)
        }
    }
    outputs.files(excludedModules.map { path -> File(destinationDirectory.get().asFile, path) })
    exclude("net/java/openjdk/cacio/ctc/**")
    // ★Seashore C 路线：Display/Keyboard/Mouse 覆写编译版不进 merged jar（与 LWJGL2 同类保持同 jar，见 lwjglxPatched）
    exclude("org/lwjgl/opengl/Display.class", "org/lwjgl/opengl/Display\$*.class")
    exclude("org/lwjgl/input/Keyboard.class", "org/lwjgl/input/Keyboard\$*.class")
    exclude("org/lwjgl/input/Mouse.class", "org/lwjgl/input/Mouse\$*.class")
    exclude("org/lwjgl/input/GLFWInputImplementation.class", "org/lwjgl/input/GLFWInputImplementation\$*.class")
    finalizedBy("lwjglxPatched")
}

// ★Seashore C 路线（最小覆写，B 形态）：仓内源码级覆写 Display.java（钉 ZalithLauncher/lwjgl3
// wip/rebase_3.4.1 + ★竞态修复C 补丁），编译后注入重打的 lwjgl-lwjglx.jar 回写 assets。
tasks.register<Jar>("lwjglxPatched") {
    archiveFileName.set("lwjgl-lwjglx.jar")
    destinationDirectory.set(file("$rootDir/ZalithLauncher/src/main/assets/app_runtime/lwjgl/${lwjglVersion}"))
    from(zipTree(file("libs/$lwjglVersion/lwjgl-lwjglx.jar"))) {
        exclude("org/lwjgl/opengl/Display.class", "org/lwjgl/opengl/Display\$*.class")
        // ★Seashore：Keyboard/Mouse.create 放宽检查覆写（Applet 形态宿主窗口在即放行，c0.30 早期 classic 修复）
        exclude("org/lwjgl/input/Keyboard.class", "org/lwjgl/input/Keyboard\$*.class")
        exclude("org/lwjgl/input/Mouse.class", "org/lwjgl/input/Mouse\$*.class")
        exclude("org/lwjgl/input/GLFWInputImplementation.class", "org/lwjgl/input/GLFWInputImplementation\$*.class")
        // ★Seashore：Project 仓内覆写（与基础 jar 保持同步）
        exclude("org/lwjgl/util/glu/Project.class", "org/lwjgl/util/glu/Project\$*.class")
        exclude("META-INF/MANIFEST.MF")
    }
    from(tasks.named("compileJava")) {
        include("org/lwjgl/opengl/Display.class", "org/lwjgl/opengl/Display\$*.class")
        include("org/lwjgl/input/Keyboard.class", "org/lwjgl/input/Keyboard\$*.class")
        include("org/lwjgl/input/Mouse.class", "org/lwjgl/input/Mouse\$*.class")
        include("org/lwjgl/input/GLFWInputImplementation.class", "org/lwjgl/input/GLFWInputImplementation\$*.class")
        include("org/lwjgl/util/glu/Project.class", "org/lwjgl/util/glu/Project\$*.class")
    }
    isPreserveFileTimestamps = false
    isReproducibleFileOrder = true
}

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(17))
    }
}