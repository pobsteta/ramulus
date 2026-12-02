package io.github.pobsteta.ramulus.core.echange

import com.google.gson.JsonParser
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.io.File

/**
 * Mission 137 : le seuil de 30 m du signal `centre_eloigne` est retenu par Pascal (2026-11-25, confirmé le 2026-12-01).
 * Le message du contrôleur le dit : « seuil 30 m », sans « provisoire ». La valeur de 30 m et le motif ne changent pas.
 */
class MessageCentreEloigneTest {
    private val s2 = File("../fixtures/echange/S2-centre-eloigne/EXEMPLE-2027-01.instantane.json")

    @Test
    fun `le seuil du centre eloigne reste de 30 m`() {
        assertEquals(30.0, Controle.SEUIL_CENTRE_ELOIGNE_M)
    }

    @Test
    fun `le message du centre eloigne dit seuil 30 m et jamais provisoire`() {
        val inst = JsonParser.parseString(s2.readText()).asJsonObject
        val r = Controle.controler(inst, null, null)
        assertEquals(listOf("centre_eloigne"), r.motifs)
        val message = r.messages.single { it.startsWith("centre_eloigne :") }
        assertTrue(message.contains("(seuil 30 m)"), message)
        assertFalse(message.contains("provisoire", ignoreCase = true), message)
    }
}
