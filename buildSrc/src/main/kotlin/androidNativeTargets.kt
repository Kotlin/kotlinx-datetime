/*
 * Copyright 2019-2026 JetBrains s.r.o. and contributors.
 * Use of this source code is governed by the Apache 2.0 License that can be found in the LICENSE.txt file.
 */

import org.gradle.api.Project
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension
import org.jetbrains.kotlin.gradle.plugin.getKotlinPluginVersion

/**
 * Configures the `androidNative` targets, unless the Kotlin version used to build the project no longer supports them.
 */
fun KotlinMultiplatformExtension.androidNativeTargets(project: Project) {
    // Starting from 2.5.20, androidNative targets can't be built, see KT-90218.
    // While there is a DSL to configure them, it won't let you build the targets.
    // To prevent build failures in configurations where the project is built with the fresh Kotlin version,
    // let's skip targets' configuration.
    // The check compares only major.minor.patch, so 2.5.20 dev and pre-release builds also skip the targets.
    // TODO: remove the function completely after updating to Kotlin 2.5.20
    val (major, minor, patch) = project.getKotlinPluginVersion().substringBefore('-').split('.').map(String::toInt)
    if (!KotlinVersion(major, minor, patch).isAtLeast(2, 5, 20)) {
        @Suppress("DEPRECATION", "DEPRECATION_ERROR")
        androidNativeArm32()
        @Suppress("DEPRECATION", "DEPRECATION_ERROR")
        androidNativeArm64()
        @Suppress("DEPRECATION", "DEPRECATION_ERROR")
        androidNativeX86()
        @Suppress("DEPRECATION", "DEPRECATION_ERROR")
        androidNativeX64()
    }
}
