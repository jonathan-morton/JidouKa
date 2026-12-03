import org.jetbrains.kotlin.gradle.dsl.KotlinVersion
import org.jetbrains.kotlin.gradle.tasks.KotlinCompile

plugins {
    `kotlin-dsl`
}

// kotlin-dsl pins 2.2 on each compile task so published plugins run on older Gradle.
// Remove once a Gradle major moves kotlin-dsl to 2.4.
tasks.withType<KotlinCompile>().configureEach {
    compilerOptions {
        languageVersion = KotlinVersion.KOTLIN_2_4
        apiVersion = KotlinVersion.KOTLIN_2_4
    }
}

dependencies {
    implementation(libs.jidouka.common)
    implementation(libs.kotlinx.coroutines.core)
    implementation(platform(libs.koin.bom))
    implementation(libs.koin.core)
    implementation(libs.commons.text)

    testImplementation(libs.kotlin.test.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.mockk)
    testImplementation(libs.koin.test)
}

gradlePlugin {
    plugins {
        create("jidoukaCodegen") {
            id = "dev.jidouka.codegen"
            implementationClass = "dev.jidouka.codegen.JidoukaCodegenPlugin"
        }
    }
}
