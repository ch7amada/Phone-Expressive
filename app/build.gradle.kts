import com.android.build.api.instrumentation.AsmClassVisitorFactory
import com.android.build.api.instrumentation.ClassContext
import com.android.build.api.instrumentation.ClassData
import com.android.build.api.instrumentation.InstrumentationParameters
import com.android.build.api.instrumentation.InstrumentationScope
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Input
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.tasks.KotlinCompile
import org.jetbrains.kotlin.konan.properties.Properties
import org.objectweb.asm.ClassVisitor
import org.objectweb.asm.MethodVisitor
import org.objectweb.asm.Opcodes
import java.io.FileInputStream

plugins {
    alias(libs.plugins.android)
    alias(libs.plugins.kotlinCompose)
    alias(libs.plugins.kotlinSerialization)
    alias(libs.plugins.detekt)
}

val keystorePropertiesFile: File = rootProject.file("keystore.properties")
val keystoreProperties = Properties()
if (keystorePropertiesFile.exists()) {
    keystoreProperties.load(FileInputStream(keystorePropertiesFile))
}

fun hasSigningVars(): Boolean {
    return providers.environmentVariable("SIGNING_KEY_ALIAS").orNull != null
            && providers.environmentVariable("SIGNING_KEY_PASSWORD").orNull != null
            && providers.environmentVariable("SIGNING_STORE_FILE").orNull != null
            && providers.environmentVariable("SIGNING_STORE_PASSWORD").orNull != null
}

base {
    val versionCode = project.property("VERSION_CODE").toString().toInt()
    archivesName = "phone-$versionCode"
}

android {
    compileSdk = project.libs.versions.app.build.compileSDKVersion.get().toInt()

    defaultConfig {
        val appId = project.property("APP_ID").toString()
        applicationId = appId
        // Commons looks up launcher aliases using the app ID without the debug suffix.
        manifestPlaceholders["baseApplicationId"] = appId
        minSdk = project.libs.versions.app.build.minimumSDK.get().toInt()
        targetSdk = project.libs.versions.app.build.targetSDK.get().toInt()
        versionName = project.property("VERSION_NAME").toString()
        versionCode = project.property("VERSION_CODE").toString().toInt()
    }

    signingConfigs {
        if (keystorePropertiesFile.exists()) {
            register("release") {
                keyAlias = keystoreProperties.getProperty("keyAlias")
                keyPassword = keystoreProperties.getProperty("keyPassword")
                storeFile = file(keystoreProperties.getProperty("storeFile"))
                storePassword = keystoreProperties.getProperty("storePassword")
            }
        } else if (hasSigningVars()) {
            register("release") {
                keyAlias = providers.environmentVariable("SIGNING_KEY_ALIAS").get()
                keyPassword = providers.environmentVariable("SIGNING_KEY_PASSWORD").get()
                storeFile = file(providers.environmentVariable("SIGNING_STORE_FILE").get())
                storePassword = providers.environmentVariable("SIGNING_STORE_PASSWORD").get()
            }
        } else {
            logger.warn("Warning: No signing config found. Build will be unsigned.")
        }
    }

    buildFeatures {
        compose = true
        viewBinding = true
        buildConfig = true
    }

    buildTypes {
        debug {
            applicationIdSuffix = ".debug"
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            if (keystorePropertiesFile.exists() || hasSigningVars()) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
    }

    flavorDimensions.add("variants")
    productFlavors {
        register("foss")
        register("gplay")
    }

    sourceSets {
        getByName("main").java.directories.add("src/main/kotlin")
    }

    compileOptions {
        val currentJavaVersionFromLibs =
            JavaVersion.valueOf(libs.versions.app.build.javaVersion.get())
        sourceCompatibility = currentJavaVersionFromLibs
        targetCompatibility = currentJavaVersionFromLibs
    }

    dependenciesInfo {
        includeInApk = false
    }

    androidResources {
        @Suppress("UnstableApiUsage")
        generateLocaleConfig = true
    }

    tasks.withType<KotlinCompile> {
        compilerOptions.jvmTarget.set(
            JvmTarget.fromTarget(project.libs.versions.app.build.kotlinJVMTarget.get())
        )
    }

    namespace = "org.fossify.phone"

    lint {
        checkReleaseBuilds = false
        abortOnError = true
        warningsAsErrors = false
        baseline = file("lint-baseline.xml")
        lintConfig = rootProject.file("lint.xml")
    }

    bundle {
        language {
            enableSplit = false
        }
    }
}

androidComponents {
    onVariants { variant ->
        variant.instrumentation.transformClassesWith(
            CommonsPackageVisitor::class.java,
            InstrumentationScope.ALL,
        ) { parameters ->
            parameters.applicationId.set(variant.applicationId)
        }
    }
}

interface CommonsPackageParameters : InstrumentationParameters {
    @get:Input
    val applicationId: Property<String>
}

// Commons uses hardcoded Fossify package IDs for branding, storage prompts,
// default dialer checks, call intent dispatch, blocked numbers, and private contacts.
abstract class CommonsPackageVisitor : AsmClassVisitorFactory<CommonsPackageParameters> {
    override fun isInstrumentable(classData: ClassData) = classData.className in setOf(
        "org.fossify.commons.activities.BaseSimpleActivity",
        "org.fossify.commons.extensions.ActivityKt",
        "org.fossify.commons.extensions.ContextKt",
        "org.fossify.commons.activities.ManageBlockedNumbersActivity",
        "org.fossify.commons.helpers.MyContactsContentProvider\$Companion",
    )

    override fun createClassVisitor(classContext: ClassContext, nextClassVisitor: ClassVisitor): ClassVisitor {
        val appId = parameters.get().applicationId.get()
        val baseAppId = appId.removeSuffix(".debug")
        val className = classContext.currentClassData.className

        return object : ClassVisitor(Opcodes.ASM9, nextClassVisitor) {
            override fun visitMethod(
                access: Int,
                name: String,
                descriptor: String,
                signature: String?,
                exceptions: Array<out String>?,
            ): MethodVisitor {
                val method = super.visitMethod(access, name, descriptor, signature, exceptions)
                return when (className) {
                    "org.fossify.commons.activities.BaseSimpleActivity" -> when (name) {
                        "onCreate",
                        "handleAndroidSAFDialog",
                        "handleSAFCreateDocumentDialogSdk30",
                        "handleSAFDialog",
                        "handleSAFDialogSdk30" -> rewriteLdc(method) { value ->
                            if (value == "org.fossify" || value == "org.fossify.") appId else value
                        }
                        else -> method
                    }

                    "org.fossify.commons.extensions.ActivityKt" -> if (name.startsWith("launchCallIntent")) {
                        rewriteLdc(method) { value ->
                            if (value == "org.fossify.phone" || value == "org.fossify.phone.debug") appId else value
                        }
                    } else {
                        method
                    }

                    "org.fossify.commons.extensions.ContextKt" -> if (name == "isDefaultDialer") {
                        rewriteLdc(method) { value ->
                            if (value == "org.fossify.phone") baseAppId else value
                        }
                    } else {
                        method
                    }

                    "org.fossify.commons.activities.ManageBlockedNumbersActivity",
                    "org.fossify.commons.helpers.MyContactsContentProvider\$Companion" -> rewriteLdc(method) { value ->
                        if (value == "org.fossify.phone") baseAppId else value
                    }

                    else -> method
                }
            }
        }
    }

    private fun rewriteLdc(method: MethodVisitor, transform: (Any?) -> Any?): MethodVisitor {
        return object : MethodVisitor(Opcodes.ASM9, method) {
            override fun visitLdcInsn(value: Any?) {
                super.visitLdcInsn(transform(value))
            }
        }
    }
}

detekt {
    baseline = file("detekt-baseline.xml")
    config.setFrom("$rootDir/detekt.yml")
    buildUponDefaultConfig = true
    allRules = false
}

dependencies {
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.ui.graphics)
    implementation(libs.compose.ui.tooling.preview)
    implementation(libs.compose.foundation)
    implementation(libs.compose.animation)
    implementation(libs.compose.material3)
    implementation(libs.compose.material.icons.extended)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    debugImplementation(libs.compose.ui.tooling)

    implementation(libs.fossify.commons)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.eventbus)
    implementation(libs.libphonenumber)
    implementation(libs.geocoder)
    detektPlugins(libs.compose.detekt)
}
