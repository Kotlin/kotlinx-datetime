/*
 * Copyright 2019-2026 JetBrains s.r.o. and contributors.
 * Use of this source code is governed by the Apache 2.0 License that can be found in the LICENSE.txt file.
 */
import ru.vyarus.gradle.plugin.animalsniffer.AnimalSnifferExtension

plugins {
    id("ru.vyarus.animalsniffer")
}

pluginManager.withPlugin("org.jetbrains.kotlin.multiplatform") {
    extensions.configure<AnimalSnifferExtension> {
        defaultTargets = setOf("jvmMain")
        annotation = "kotlinx.datetime.internal.SuppressAnimalSniffer"
    }

    dependencies {
        // API level 26 (Android 8.0) is the first one to provide `java.time`.
        "signature"("net.sf.androidscents.signature:android-api-level-26:8.0.0_r2@signature")
    }
}
