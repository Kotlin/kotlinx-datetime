/*
 * Copyright 2016-2020 JetBrains s.r.o.
 * Use of this source code is governed by the Apache 2.0 License that can be found in the LICENSE.txt file.
 */

import jetbrains.buildServer.configs.kotlin.*
import jetbrains.buildServer.configs.kotlin.buildFeatures.commitStatusPublisher
import jetbrains.buildServer.configs.kotlin.buildFeatures.notifications
import jetbrains.buildServer.configs.kotlin.buildSteps.gradle
import jetbrains.buildServer.configs.kotlin.buildSteps.script
import jetbrains.buildServer.configs.kotlin.triggers.schedule
import jetbrains.buildServer.configs.kotlin.vcs.GitVcsRoot

fun Project.additionalConfiguration() {
    knownBuilds.buildAll.features {
        commitStatusPublisher {
            vcsRootExtId = "${DslContext.settingsRoot.id}"
            publisher = github {
                githubUrl = "https://api.github.com"
                authType = storedToken {
                    tokenId = "tc_token_id:CID_7db3007c46f7e30124f81ef54591b223:-1:4b5743ff-b95e-41b0-89d6-e9a50d3048db"
                }
            }
        }
    }

    BuildType {
        id("Check_Updates")
        name = "Check for timezone database updates"
        description = "Queries the Internet to see if the timezone data was updated"

        vcs {
            root(DslContext.settingsRoot)
            cleanCheckout = true
        }

        steps {
            gradle {
                name = "Check if a new version of the timezone database is present"
                id = "Check_if_a_new_version_of_the_timezone_database_is_present"
                tasks = "checkTzdbVersion"
                jdkHome = "%env.JDK_17_0%"
            }
            gradle {
                name = "Check if the Windows names need updating"
                id = "Check_if_the_Windows_names_need_updating"
                tasks = "downloadWindowsZonesMapping"
                jdkHome = "%env.JDK_17_0%"
            }
        }

        triggers {
            schedule {
                schedulingPolicy = daily {
                    hour = 1
                    minute = 50
                }
                triggerBuild = always()
                withPendingChangesOnly = false
                branchFilter = "+:<default>"
            }
        }

        features {
            notifications {
                notifierSettings = slackNotifier {
                    connection = "PROJECT_EXT_51"
                    sendTo = "#kotlin-lib-team"
                    messageFormat = simpleMessageFormat()
                }
                buildFailed = true
                firstFailureAfterSuccess = true
            }
        }

        requirements {
            doesNotContain("teamcity.agent.jvm.os.name", "Windows")
        }
    }.also { buildType(it) }

    val deployment = knownBuilds.deploymentSubproject
    val deployStart = deployment.knownBuilds.deployStart
    deployStart.params {
        param("reverse.dep.*.DeploymentName", "kotlinx-datetime %releaseVersion%")

        select(
            "reverse.dep.*.publicationCommand",
            "",
            options = listOf(
                "all" to "publishAllPublicationsToBuildLocalRepository",
                "zoneinfo only" to ":kotlinx-datetime-zoneinfo:publishAllPublicationsToBuildLocalRepository",
                "core only" to ":kotlinx-datetime:publishAllPublicationsToBuildLocalRepository"
            ),
            label = "Artifacts to publish",
            display = ParameterDisplay.PROMPT
        )
    }

    val deployVersion = deployment.knownBuilds.deployVersion
    val checkArtifacts = deployment.buildType {
        id("Check_Artifacts")
        name = "Check artifacts"
        description = "Check that project publishes all required artifacts"

        params {
            param("CHECK_COMMAND", "checkArtifacts")
        }

        vcs {
            root(DslContext.settingsRoot)
            cleanCheckout = true
        }

        buildNumberPattern = deployVersion.depParamRefs.buildNumber.ref
        dependsOnSnapshot(deployVersion)

        steps {
            script {
                name = "Select verification command"
                id = "VerificationTarget"
                scriptContent = """                      
            CHECK_COMMAND_VALUE=$(echo '%publicationCommand%' | sed -e 's@publishAllPublicationsToBuildLocalRepository@checkArtifacts@g')                                           
            echo "##teamcity[setParameter name='CHECK_COMMAND' value='${'$'}CHECK_COMMAND_VALUE']"
            """.trimIndent()
            }
            gradle {
                name = "Verification"
                id = "Verification"
                tasks = "clean %CHECK_COMMAND%"
                enableStacktrace = true
                jdkHome = "%env.JDK_17_0%"
            }
            stepsOrder = arrayListOf("VerificationTarget", "Verification")
        }
    }
    deployment.knownBuilds.deployStart.dependsOnSnapshot(checkArtifacts)
    deployment.buildTypesOrder.filter { it.id?.value?.contains("_Binaries_") == true }.forEach { build ->
        build.dependsOnSnapshot(checkArtifacts)
    }

    val upload = deployment.knownBuilds.deployUpload
    upload.buildNumberPattern = deployVersion.depParamRefs.buildNumber.ref
    upload.params {
        param("CORE_ARTIFACTS", "")
        param("ZONEINFO_ARTIFACTS", "")
    }
    upload.steps {
        script {
            name = "Select verification command"
            id = "VerificationTarget"
            scriptContent = """
            TZDB_VERSION=$(grep 'tzdbVersion=' gradle.properties | cut -d'=' -f2)
            ZONEINFO_VERSION="${'$'}TZDB_VERSION""-spi.""%DeployVersion%"
            
            echo '%publicationCommand%' | grep ':kotlinx-datetime-zoneinfo:'
            HAS_ZONEINFO="$?"
            echo '%publicationCommand%' | grep ':kotlinx-datetime:'
            HAS_CORE="$?"
            
            # Verify all by default
            ZONEINFO_ARTIFACTS_PARAM="--artifacts-list=artifacts/kotlinx-datetime-zoneinfo.txt:${'$'}ZONEINFO_VERSION"
            CORE_ARTIFACTS_PARAM="--artifacts-list=artifacts/kotlinx-datetime.txt:%DeployVersion%"
            # If there's zoneinfo module, we don't need to verify core
            if [ "${'$'}HAS_ZONEINFO" = "0" ]; then
                # Empty values don't work: TW-98204
                CORE_ARTIFACTS_PARAM=" "                
            fi
            # If there's a core module, we don't need to verify zoneinfo
            if [ "${'$'}HAS_CORE" = "0" ]; then  
                # Empty values don't work: TW-98204
                ZONEINFO_ARTIFACTS_PARAM=" "
            fi
                           
            echo "##teamcity[setParameter name='CORE_ARTIFACTS' value='${'$'}CORE_ARTIFACTS_PARAM']"
            echo "##teamcity[setParameter name='ZONEINFO_ARTIFACTS' value='${'$'}ZONEINFO_ARTIFACTS_PARAM']"
            """.trimIndent()
        }
        gradle {
            name = "Verification"
            id = "Verification"
            tasks = ":validateLocalMavenRepo --artifacts-dir=buildRepo %CORE_ARTIFACTS% %ZONEINFO_ARTIFACTS% --require-signatures --require-checksums=MD5,SHA1"
            enableStacktrace = true
            jdkHome = "%env.JDK_17_0%"
        }
        stepsOrder = arrayListOf("VerificationTarget", "Verification", "Create_Deployment_Bundle", "Upload_deployment_to_the_central_portal", "Check_Deployment_State")
    }
}
