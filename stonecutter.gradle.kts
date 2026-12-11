// The Stonecutter project controller (runs once, singleton). The active
// version decides the state of the versioned comments in the shared src/ -
// file-based so the IDE and ad-hoc builds can switch without editing this
// file. CI builds each node's generated sources explicitly.
plugins {
    id("dev.kikugie.stonecutter")
    // Pre-register the loader toolkits on the build classpath (apply false) so
    // the per-node scripts can apply them by id without a version. Both
    // released lines are nodes here; Loom (fabric) is the 1.21.1-fabric
    // node's toolkit.
    id("net.neoforged.moddev") version "2.0.148" apply false
    id("net.neoforged.moddev.legacyforge") version "2.0.148" apply false
    id("fabric-loom") version "1.13-SNAPSHOT" apply false
    // The formatting gate lives on the root project. Spotless refuses targets
    // outside the project directory, and the nodes' project dir is
    // versions/<node> while the shared sources live at the repo root - a
    // node-held gate would pass vacuously. Stonecutter makes THIS file the
    // root project's build script (there is no separate root build.gradle), so
    // this is the one place a real target is possible. The static CI job
    // reaches it by task name: ./gradlew spotlessCheck resolves here, the
    // node tool tasks resolve to their nodes.
    id("com.diffplug.spotless") version "8.10.4"
}

stonecutter active file(".sc_active_version")

stonecutter parameters {
    // Boolean constants from the node's loader suffix, for the versioned
    // comments in src/ (e.g. //? if neoforge { ... //?}).
    constants.match(current.project.substringAfterLast('-'), "neoforge", "forge", "fabric")
}

// Files carrying versioned comments are excluded. Spotless's importOrder
// step re-sorts contiguous import statements and drops the directive lines
// interleaved between conditioned imports - its proposed "fix" deletes the
// conditioning (observed on CI, ability-hotbar #245). The structural conflict
// (import order is per-branch in a conditioned file) is recorded on
// neoforge-mod-template#132 for the template; Checkstyle and SpotBugs still
// cover the excluded files, and the whitespace steps trade away for them.
val conditionedSources = rootProject.fileTree("src").matching {
    include("**/*.java")
}.filter { it.readText().contains("//?") }

// Root-project Spotless: the formatting gate (see the plugins block above for
// why it lives here and not on the nodes). Kept out of Gradle `check` by
// design - the static CI job is the style gate; the junit job's build stays
// style-agnostic.
spotless {
    // Kotlin DSL: the Java bean getter is isEnforceCheck(), so the property
    // exposes that name (bare `enforceCheck` resolves to the package-private
    // field and fails to compile).
    isEnforceCheck = false
    java {
        // Minimal profile only: no formatter, so no repo-wide rewrites.
        // Trailing whitespace, final newline, deterministic import order.
        target("src/*/java/**/*.java")
        targetExclude(conditionedSources)
        trimTrailingWhitespace()
        endWithNewline()
        importOrder()
    }
}
