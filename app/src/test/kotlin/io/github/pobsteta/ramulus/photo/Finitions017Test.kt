package io.github.pobsteta.ramulus.photo

import io.github.pobsteta.ramulus.core.photo.RegimePhotos
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import fr.nemeton.terrain.style.StyleTerrain
import io.github.pobsteta.ramulus.ui.theme.fondAVerifier
import io.github.pobsteta.ramulus.ui.theme.texteAVerifier
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Mission 017 : PV1 lue à un seul endroit, couleurs par le thème, état de la capture hors de l'écran. */
class Finitions017Test {
    private val sources = File("src/main/kotlin/io/github/pobsteta/ramulus")

    private fun ecrans() = listOf("tournee/Ecrans.kt", "photo/EcranPhoto.kt", "notation/EcranNotation.kt").map { File(sources, it) }

    @Test
    fun `la fourchette de vues vient du regime, pas d'un litteral`() {
        assertEquals("${RegimePhotos.COLLECTE.min} à ${RegimePhotos.COLLECTE.max}", fourchetteDeVues(RegimePhotos.COLLECTE))
        assertEquals("1", fourchetteDeVues(RegimePhotos.ORDINAIRE))
        assertTrue(rappelDeConvention(RegimePhotos.COLLECTE).any { fourchetteDeVues(RegimePhotos.COLLECTE) in it })
        for (f in ecrans()) {
            assertTrue(f.exists(), f.path)
            assertFalse("2 à 4" in f.readText(), "PV1 écrite en dur dans ${f.name}")
        }
    }

    @Test
    fun `les ecrans n'ont ni Color Gray ni Ambre ni couleur litterale`() {
        for (f in ecrans()) {
            val t = f.readText()
            assertFalse("Color.Gray" in t, f.name)
            assertFalse(Regex("\\bAmbre\\b").containsMatchIn(t), f.name)
            assertFalse("Color(0x" in t, f.name)
        }
    }

    @Test
    fun `la capture se suit d'un bout a l'autre et garde son verdict`() {
        val s = SuiviCapture()
        assertEquals(EtatCapture(), s.etat.value)
        val t1 = s.commence()
        assertTrue(s.etat.value.enCours)
        s.echoue(t1, "Photo non gardée : disque plein")
        assertFalse(s.etat.value.enCours)
        assertEquals("Photo non gardée : disque plein", s.etat.value.message)
        val t2 = s.commence()
        assertNull(s.etat.value.message)
        s.reussit(t2)
        assertEquals(EtatCapture(), s.etat.value)
    }

    @Test
    fun `une capture interrompue par la rotation ne dit rien`() {
        val s = SuiviCapture()
        val t = s.commence()
        s.interrompue(t)
        assertFalse(s.etat.value.enCours)
        assertNull(s.etat.value.message)
    }

    @Test
    fun `capture commencee puis ecran recree sans retour le bouton revient`() {
        val s = SuiviCapture()
        val perdue = s.commence()
        assertTrue(s.etat.value.enCours)
        s.entree() // rotation : CameraX ne rend jamais son verdict
        assertFalse(s.etat.value.enCours)
        // Un verdict tardif de l'ancienne capture ne regrise pas le bouton ni n'efface la nouvelle.
        val neuve = s.commence()
        s.echoue(perdue, "vieux message")
        assertTrue(s.etat.value.enCours)
        assertNull(s.etat.value.message)
        s.reussit(neuve)
        assertFalse(s.etat.value.enCours)
    }

    @Test
    fun `le message d'echec ne suit pas l'arbre suivant`() {
        val s = SuiviCapture()
        s.echoue(s.commence(), "Photo non gardée")
        s.entree() // une rotation garde le message
        assertEquals("Photo non gardée", s.etat.value.message)
        s.quitte() // quitter l'écran photo le remet à zéro
        assertEquals(EtatCapture(), s.etat.value)
    }

    private fun luminance(argb: Int): Double {
        fun lin(v: Int): Double {
            val c = v / 255.0
            return if (c <= 0.03928) c / 12.92 else Math.pow((c + 0.055) / 1.055, 2.4)
        }
        return 0.2126 * lin(argb shr 16 and 255) + 0.7152 * lin(argb shr 8 and 255) + 0.0722 * lin(argb and 255)
    }

    private fun contraste(a: Int, b: Int): Double {
        val (x, y) = listOf(luminance(a), luminance(b)).sortedDescending()
        return (x + 0.05) / (y + 0.05)
    }

    /** Vrai si le source écrit une mention « à vérifier » dans une couleur propre (hors thème) plutôt que par l'état `alerte`. */
    private fun ambrePropre(source: String): Boolean =
        "couleurAVerifier" in source || "ambreAVerifier" in source || Regex("(?i)ambre").containsMatchIn(source.replace(Regex("(?s)/\\*.*?\\*/"), ""))

    @Test
    fun `a verifier prend l'etat alerte de terrain-style, texte lisible sur le conteneur, en clair et en sombre`() {
        for (sombre in listOf(false, true)) {
            val alerte = (if (sombre) StyleTerrain.sombre else StyleTerrain.clair).alerte
            assertEquals(Color(alerte.conteneur.toInt()), fondAVerifier(sombre), "fond, sombre=$sombre")
            assertEquals(Color(alerte.surConteneur.toInt()), texteAVerifier(sombre), "texte, sombre=$sombre")
            val c = contraste(texteAVerifier(sombre).toArgb(), fondAVerifier(sombre).toArgb())
            assertTrue(c >= 4.5, "contraste $c (sombre=$sombre)")
        }
    }

    @Test
    fun `les ecrans disent a verifier par l'etiquette alerte et ne referencent plus l'ambre propre`() {
        for (f in ecrans()) assertFalse(ambrePropre(f.readText()), f.name)
        val theme = File(sources, "ui/theme/Theme.kt").readText()
        assertFalse(ambrePropre(theme), "Theme.kt")
        assertTrue("alerte" in theme && "conteneur" in theme && "surConteneur" in theme)
        assertTrue(ecrans().any { "AVerifierEtiquette(" in it.readText() })
    }

    @Test
    fun `contre-epreuve, le detecteur voit l'ambre propre et le texte colore sur la surface`() {
        assertTrue(ambrePropre("Text(l, color = couleurAVerifier())"))
        assertTrue(ambrePropre("val x = ambreAVerifier(sombre = true)"))
        assertTrue(ambrePropre("val AmbreAVerifierClair = 1"))
        assertFalse(ambrePropre("AVerifierEtiquette(l)"))
        // texte noir sur jaune : un texte alerte.couleur sur la surface, lui, ne passerait pas le contraste en clair
        val surface = Color(StyleTerrain.clair.surface.toInt()).toArgb()
        assertTrue(contraste(StyleTerrain.clair.alerte.couleur.toInt(), surface) < 4.5)
    }

    @Test
    fun `le theme sombre se transmet par CompositionLocal, faux par defaut`() {
        val theme = File(sources, "ui/theme/Theme.kt").readText()
        assertTrue("LocalThemeSombre provides sombre" in theme)
        assertFalse(theme.contains("surface == SchemaSombre.surface"), "plus de devinette par comparaison de couleurs")
    }
}
