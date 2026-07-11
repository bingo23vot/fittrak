plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.kotlin.serialization)
    application
}

kotlin {
    jvmToolchain(17)
}

dependencies {
    implementation(libs.kotlinx.serialization.json)
}

application {
    mainClass.set("com.healthcon.seed.SeedParserKt")
}

tasks.register<JavaExec>("buildSeed") {
    group = "healthcon"
    description = "Parse dish_master_list.md + recipes_batch_*.md → app/src/main/assets/seed/seed_bundle.json"
    classpath = sourceSets["main"].runtimeClasspath
    mainClass.set("com.healthcon.seed.SeedParserKt")
    val repoRoot = rootProject.projectDir
    args(
        repoRoot.absolutePath,
        File(repoRoot, "app/src/main/assets/seed/seed_bundle.json").absolutePath,
    )
}
