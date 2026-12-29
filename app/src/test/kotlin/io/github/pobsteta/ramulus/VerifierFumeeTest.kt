package io.github.pobsteta.ramulus

import java.io.File
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Garde-fou de l'essai de fumée (ADR 0011 de Surculus, repris de `scripts/verifier-fumee.sh`) : Gradle rend un succès
 * quand l'instrumentation plante avant le premier test ; le script doit alors échouer, comme avec un test en échec.
 */
class VerifierFumeeTest {
    private val script = File("../scripts/verifier-fumee.sh").canonicalFile

    private fun lancer(rapport: String?): Pair<Int, String> {
        val dossier = Files.createTempDirectory("fumee").toFile()
        try {
            if (rapport != null) File(dossier, "TEST-fumee.xml").writeText(rapport)
            val p = ProcessBuilder("bash", script.path, dossier.path).redirectErrorStream(true).start()
            val sortie = p.inputStream.bufferedReader().readText()
            return p.waitFor() to sortie
        } finally {
            dossier.deleteRecursively()
        }
    }

    private fun rapport(tests: Int, echecs: Int, erreurs: Int) =
        """<?xml version="1.0" encoding="UTF-8"?><testsuites tests="$tests" failures="$echecs" errors="$erreurs"></testsuites>"""

    @Test
    fun `le script existe`() {
        assertTrue(script.isFile, "scripts/verifier-fumee.sh est à la racine du dépôt")
    }

    @Test
    fun `un test joue sans echec passe`() {
        assertEquals(0, lancer(rapport(1, 0, 0)).first)
    }

    @Test
    fun `aucun rapport, donc aucun test joue, echoue`() {
        val (code, sortie) = lancer(null)
        assertEquals(1, code)
        assertTrue("0 test joué" in sortie, sortie)
    }

    @Test
    fun `un rapport a zero test echoue`() {
        assertEquals(1, lancer(rapport(0, 0, 0)).first)
    }

    @Test
    fun `un echec ou une erreur fait echouer`() {
        assertEquals(1, lancer(rapport(3, 1, 0)).first)
        assertEquals(1, lancer(rapport(3, 0, 1)).first)
    }
}
