plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.library) apply false
    alias(libs.plugins.kotlin.jvm) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.ksp) apply false
    alias(libs.plugins.hilt) apply false
    alias(libs.plugins.ktlint) apply false
    alias(libs.plugins.detekt) apply false
    alias(libs.plugins.sonarqube)
}

sonar {
    properties {
        property("sonar.projectKey", "drehtuer_NextAlarmApp")
        property("sonar.organization", "drehtuer")
        property("sonar.host.url", "https://sonarcloud.io")
        property("sonar.androidVariant", "debug")
        // Generated code, such as Hilt's, is not ours to fix and would distort the coverage.
        property("sonar.exclusions", "**/build/**")
        // The documentation site's build and its browser script (.github/), checked by building the site on every pull
        // request rather than by unit tests. Not app code, so not part of the coverage.
        property("sonar.coverage.exclusions", ".github/**")
        // Clear-text traffic is allowed on purpose, for podcasts that still use plain http; Android can only allow it for
        // the whole app, and the app refuses it for RSS and Atom feeds itself. See the comment in the manifest and
        // openspec/specs/news-feeds/spec.md.
        property("sonar.issue.ignore.multicriteria", "cleartext,obfuscation")
        property("sonar.issue.ignore.multicriteria.cleartext.ruleKey", "xml:S5332")
        property("sonar.issue.ignore.multicriteria.cleartext.resourceKey", "app/src/main/AndroidManifest.xml")
        // The source code is public (GPL-3.0), so obfuscating the release APK hides nothing. Shrinking with R8 is a
        // separate decision: it changes what ships, and needs testing on the phone.
        property("sonar.issue.ignore.multicriteria.obfuscation.ruleKey", "kotlin:S7204")
        property("sonar.issue.ignore.multicriteria.obfuscation.resourceKey", "app/build.gradle.kts")
        // The reports are written by the task `coverageReports`, which has to run before `sonar`.
        property(
            "sonar.coverage.jacoco.xmlReportPaths",
            listOf(
                "domain/build/reports/jacoco/test/jacocoTestReport.xml",
                "data/build/reports/coverage/test/debug/report.xml",
                "app/build/reports/coverage/test/debug/report.xml",
            ).joinToString(",") { rootDir.resolve(it).path },
        )
    }
}

// Runs all unit tests and writes the line and branch coverage of every module as JaCoCo XML.
tasks.register("coverageReports") {
    group = "verification"
    description = "Runs the unit tests of all modules and writes their coverage reports."
    dependsOn(
        ":domain:jacocoTestReport",
        ":data:createDebugUnitTestCoverageReport",
        ":app:createDebugUnitTestCoverageReport",
    )
}

// Static analysis for every module (docs/development.adoc#static-analysis): ktlint for formatting,
// detekt for everything else in the Kotlin code, and Android lint for what only knows the platform.
//
// Each tool records the findings that were already there when it was switched on in a baseline file
// next to the module's build file (`ktlint-baseline.xml`, `detekt-baseline.xml`, `lint-baseline.xml`).
// Those are known and visible; anything new fails the build. Shrink a baseline by fixing what it lists
// and regenerating it (`ktlintGenerateBaseline`, `detektBaseline`, `updateLintBaseline`), never by
// regenerating it over new findings.
subprojects {
    apply(plugin = "org.jlleitschuh.gradle.ktlint")
    apply(plugin = "io.gitlab.arturbosch.detekt")

    dependencies {
        add("detektPlugins", rootProject.libs.detekt.formatting)
    }

    extensions.configure<org.jlleitschuh.gradle.ktlint.KtlintExtension> {
        baseline.set(file("ktlint-baseline.xml"))
    }

    extensions.configure<io.gitlab.arturbosch.detekt.extensions.DetektExtension> {
        buildUponDefaultConfig = true
        parallel = true
        config.setFrom(rootProject.file("config/detekt/detekt.yml"))
        baseline = file("detekt-baseline.xml")
    }

    plugins.withId("com.android.library") {
        extensions.configure<com.android.build.api.dsl.LibraryExtension> {
            lint { configureAndroidLint(this, project) }
        }
    }

    plugins.withId("com.android.application") {
        extensions.configure<com.android.build.api.dsl.ApplicationExtension> {
            lint {
                configureAndroidLint(this, project)
                // The app is linted together with the modules it depends on, so a finding that only shows
                // once their manifests and resources are merged is still caught.
                checkDependencies = true
            }
        }
    }
}

// Warnings fail the build like errors. The three disabled checks only ask whether a newer version of a
// dependency, of the Android Gradle plugin or of Gradle exists: with warnings as errors they would turn a
// green build red on a commit that changed nothing, the day something upstream publishes a release.
// Keeping up to date is Renovate's job.
fun configureAndroidLint(
    lint: com.android.build.api.dsl.Lint,
    project: Project,
) {
    lint.abortOnError = true
    lint.warningsAsErrors = true
    // Only modules that had findings when warnings became errors have a baseline file.
    project.file("lint-baseline.xml").takeIf { it.exists() }?.let { lint.baseline = it }
    lint.disable += setOf("NewerVersionAvailable", "GradleDependency", "AndroidGradlePluginVersion")
    // A library's own lint checks that this lint version cannot load (today androidx.lifecycle's). Reported, but not
    // as an error: the fix is a newer library, which is Renovate's, and a baseline cannot hold it, because lint records
    // the path of the library's jar inside the Gradle cache, which differs on every machine.
    lint.informational += "ObsoleteLintCustomCheck"
}
