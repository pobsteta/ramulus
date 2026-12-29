package io.github.pobsteta.ramulus.tournee

import io.github.pobsteta.ramulus.core.journal.LigneJournal
import java.lang.reflect.Modifier
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * Mission 021, réserve 5 (relecture de 015) : un futur journal ne doit pas perdre `remplace_uuid` en silence. Les deux
 * méthodes qui le portent sont abstraites : un journal qui ne les écrit pas ne compile pas.
 */
class PortJournalTest {
    private fun abstraite(nom: String, nbArgs: Int): Boolean {
        val m = Journal::class.java.methods.single { it.name == nom && it.parameterCount == nbArgs }
        return Modifier.isAbstract(m.modifiers)
    }

    @Test
    fun `la methode de controle (une methode a corps du port Echange) n est pas abstraite : le test sait distinguer`() {
        val m = Echange::class.java.methods.single { it.name == "remplacerCentre" }
        assertFalse(Modifier.isAbstract(m.modifiers), "sinon ce test ne prouverait rien")
    }

    @Test
    fun `saisir avec remplaceUuid et lignes sont abstraites`() {
        assertTrue(abstraite("saisir", 6), "saisir(..., remplaceUuid) doit être abstraite")
        assertTrue(abstraite("lignes", 1), "lignes(codeTournee) doit être abstraite")
    }

    @Test
    fun `la saisie ordinaire passe par la saisie avec lien, sans lien`() {
        val vues = mutableListOf<String?>()
        val j = object : Journal {
            override fun saisir(codeTournee: String, objetUuid: String, type: String, valeur: String, operateur: String, remplaceUuid: String?) {
                vues += remplaceUuid
            }
            override fun lignes(codeTournee: String): List<LigneJournal> = emptyList()
            override fun sauvegarderSiDue(codeTournee: String, versionNemeton: String?, finDePlacette: Boolean): String? = null
        }
        j.saisir("T", "o", "notation", "{}", "op")
        j.saisir("T", "o", "notation", "{}", "op", "ligne-1")
        assertEquals(listOf(null, "ligne-1"), vues)
    }
}
