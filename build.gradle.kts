plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.library) apply false
    alias(libs.plugins.kotlin.jvm) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.ksp) apply false
    alias(libs.plugins.hilt) apply false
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
