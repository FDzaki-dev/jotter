package com.jotter.notes

import com.tngtech.archunit.core.domain.JavaClasses
import com.tngtech.archunit.core.importer.ClassFileImporter
import com.tngtech.archunit.core.importer.ImportOption
import com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses
import org.junit.Test

/**
 * Aturan arsitektur antar-paket (ArchUnit). Pola paket memakai awalan penuh `com.jotter.notes.<x>..`
 * (BUKAN `..ui..`, yang juga cocok dengan androidx.compose.ui). 7 aturan, tiap aturan = 1 tes.
 * Aturan yang `that()`-nya tidak cocok dengan kelas apa pun GAGAL (tidak diam-diam lolos).
 */
class ArchitectureTest {

    private val appClasses: JavaClasses = ClassFileImporter()
        .withImportOption(ImportOption.DoNotIncludeTests())
        .importPackages("com.jotter.notes")

    private fun pkg(name: String) = "com.jotter.notes.$name.."

    @Test
    fun data_tidak_bergantung_pada_lapisan_lain() {
        noClasses().that().resideInAPackage(pkg("data"))
            .should().dependOnClassesThat().resideInAnyPackage(
                pkg("ui"), pkg("viewmodel"), pkg("notification"), pkg("backup"), pkg("updater"), pkg("auth")
            ).check(appClasses)
    }

    @Test
    fun auth_mandiri() {
        noClasses().that().resideInAPackage(pkg("auth"))
            .should().dependOnClassesThat().resideInAnyPackage(
                pkg("ui"), pkg("viewmodel"), pkg("data"), pkg("notification"), pkg("backup"), pkg("updater")
            ).check(appClasses)
    }

    @Test
    fun updater_mandiri() {
        noClasses().that().resideInAPackage(pkg("updater"))
            .should().dependOnClassesThat().resideInAnyPackage(
                pkg("ui"), pkg("viewmodel"), pkg("data"), pkg("notification"), pkg("backup"), pkg("auth")
            ).check(appClasses)
    }

    @Test
    fun notification_hanya_bergantung_pada_data() {
        noClasses().that().resideInAPackage(pkg("notification"))
            .should().dependOnClassesThat().resideInAnyPackage(
                pkg("ui"), pkg("viewmodel"), pkg("backup"), pkg("updater"), pkg("auth")
            ).check(appClasses)
    }

    @Test
    fun backup_hanya_bergantung_pada_data() {
        noClasses().that().resideInAPackage(pkg("backup"))
            .should().dependOnClassesThat().resideInAnyPackage(
                pkg("ui"), pkg("viewmodel"), pkg("notification"), pkg("updater"), pkg("auth")
            ).check(appClasses)
    }

    @Test
    fun viewmodel_tidak_bergantung_pada_ui() {
        noClasses().that().resideInAPackage(pkg("viewmodel"))
            .should().dependOnClassesThat().resideInAPackage(pkg("ui")).check(appClasses)
    }

    @Test
    fun tema_tidak_bergantung_pada_logika_aplikasi() {
        noClasses().that().resideInAPackage(pkg("ui.theme"))
            .should().dependOnClassesThat().resideInAnyPackage(
                pkg("data"), pkg("viewmodel"), pkg("updater"), pkg("auth"), pkg("notification"), pkg("backup"),
                pkg("ui.components"), pkg("ui.screens"), pkg("ui.navigation")
            ).check(appClasses)
    }
}
