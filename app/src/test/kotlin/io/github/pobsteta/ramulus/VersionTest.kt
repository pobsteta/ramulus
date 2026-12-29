package io.github.pobsteta.ramulus

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/** La règle des versions (CLAUDE.md) : une seule source, `versionCode` croissant, journal des versions tenu. */
class VersionTest {
    private val version = File("../VERSION").readText().trim()

    @Test
    fun `la version du build est celle du fichier VERSION`() {
        assertEquals(version, assertNotNull(System.getProperty("ramulus.versionName")))
        assertTrue(Regex("""20\d\d\.([1-9]|1[0-2])\.\d{1,3}(\.9000)?""").matches(version), version)
    }

    @Test
    fun `le versionCode croit d'une version a la suivante`() {
        val codes = assertNotNull(System.getProperty("ramulus.codesEnOrdre")).split(",").map { it.toInt() }
        codes.zipWithNext().forEach { (a, b) -> assertTrue(a < b, "$a puis $b") }
        // Au-dessus du seul code jamais construit avant la règle (1).
        assertTrue(System.getProperty("ramulus.versionCode")!!.toInt() > 1)
    }

    @Test
    fun `une version stable est l'entree en tete du journal des versions`() {
        val tete = File("../CHANGELOG.md").readLines().first { it.startsWith("## ") }.removePrefix("## ").substringBefore(' ')
        if (version.endsWith(".9000")) return
        assertEquals(version, tete)
    }
}
