package io.github.pobsteta.ramulus.tournee

import com.google.gson.JsonParser
import io.github.pobsteta.ramulus.core.deperis.Essences
import io.github.pobsteta.ramulus.core.deperis.Note
import io.github.pobsteta.ramulus.core.echange.EchangeDeperis
import io.github.pobsteta.ramulus.core.echange.EchangeRefuse
import io.github.pobsteta.ramulus.core.gnss.CentreReleve
import io.github.pobsteta.ramulus.core.gnss.PointLambert93
import io.github.pobsteta.ramulus.core.photo.Empreinte
import io.github.pobsteta.ramulus.core.photo.JpegSansExif
import io.github.pobsteta.ramulus.core.photo.SignalementImage
import java.awt.image.BufferedImage
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.file.Files
import java.time.Instant
import java.util.zip.ZipFile
import javax.imageio.ImageIO
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

private class JournalMuet : Journal {
    /** (type, valeur JSON) de chaque saisie. */
    val saisies = mutableListOf<Pair<String, String>>()
    override fun saisir(codeTournee: String, objetUuid: String, type: String, valeur: String, operateur: String, remplaceUuid: String?) {
        saisies += type to valeur
    }
    override fun lignes(codeTournee: String): List<io.github.pobsteta.ramulus.core.journal.LigneJournal> = emptyList()
    override fun sauvegarderSiDue(codeTournee: String, versionNemeton: String?, finDePlacette: Boolean): String? = null
}

private class StockFixe : StockOperateur {
    override fun lire() = "operateur-A"
    override fun ecrire(nom: String) {}
}

private class ExportCopie(val dossier: File) : ExportRendu {
    override fun exporter(zip: File, nomSouhaite: String): String {
        zip.copyTo(File(dossier, nomSouhaite), overwrite = true)
        return nomSouhaite
    }
}

/** Les photos de l'arbre en cours (mission 008) : régime, nommage, `.nomedia`, EXIF, « photo manquante », rendu. */
class PhotosTourneeTest {
    private lateinit var tmp: File
    private val maintenant: Instant = Instant.parse("2027-07-06T09:12:00Z")

    @BeforeTest
    fun preparer() {
        tmp = Files.createTempDirectory("ramulus-photos").toFile()
    }

    @AfterTest
    fun nettoyer() {
        tmp.deleteRecursively()
    }

    private fun jpeg(graine: Int, avecExif: Boolean = false): ByteArray {
        val img = BufferedImage(24, 24, BufferedImage.TYPE_INT_RGB)
        for (x in 0 until 24) for (y in 0 until 24) img.setRGB(x, y, (x * 10 + y * graine) and 0xFFFFFF)
        val sortie = ByteArrayOutputStream()
        ImageIO.write(img, "jpg", sortie)
        val propre = sortie.toByteArray()
        if (!avecExif) return propre
        val exif = "Exif\u0000\u0000".toByteArray(Charsets.ISO_8859_1) + ByteArray(12) { 9 }
        val segment = byteArrayOf(0xFF.toByte(), 0xE1.toByte(), 0, (exif.size + 2).toByte()) + exif
        return propre.copyOfRange(0, 2) + segment + propre.copyOfRange(2, propre.size)
    }

    private val journal = JournalMuet()

    @Test
    fun `chaque photo gardee ajoute une ligne photo au journal avec l'uuid de la note, le nom et le SHA-256`() {
        val c = ouvrir("P001")
        saisir(c, "12")
        c.ajouterPhoto(jpeg(1), emptyList())
        c.ajouterPhoto(jpeg(2), emptyList())
        c.enregistrerArbre()
        val arbre = c.etat.tournee!!.placette("P001")!!.arbres.single()
        val lignes = journal.saisies.filter { it.first == "photo" }.map { JsonParser.parseString(it.second).asJsonObject }
        assertEquals(2, lignes.size)
        lignes.forEachIndexed { i, l ->
            assertEquals(arbre.uuid, l["note_uuid"].asString)
            assertEquals("photos/${arbre.uuid}_${i + 1}.jpg", l["nom"].asString)
            assertEquals(Empreinte.sha256(File(racinePhotos, "${arbre.uuid}_${i + 1}.jpg").readBytes()), l["sha256"].asString)
        }
        assertEquals(listOf("notation", "photo", "photo"), journal.saisies.map { it.first }.filter { it == "notation" || it == "photo" })
    }

    @Test
    fun `sans photo le journal n'a pas de ligne photo`() {
        val c = ouvrir()
        saisir(c, "12")
        c.enregistrerArbre()
        assertTrue(journal.saisies.none { it.first == "photo" })
    }

    private var refus = false
    private val echange = object : Echange by EchangeReel {
        override fun enregistrerNotation(gpkg: File, notation: String): String {
            if (refus) throw EchangeRefuse(listOf("note_hors_bornes"), "refus d'essai")
            return EchangeReel.enregistrerNotation(gpkg, notation)
        }
    }

    private var photosPubliques: File? = null
    private var ranger: (File, File) -> Unit = { prive, public -> RangementPhotos.migrer(prive, public) }

    private fun controleur() = ControleurTournee(
        racine = File(tmp, "tournees"), echange = echange, journal = journal, stock = StockFixe(),
        export = ExportCopie(File(tmp, "documents").also { it.mkdirs() }), versionRamulus = "test", horloge = { maintenant }, photosPubliques = photosPubliques, ranger = ranger,
    ).also { it.demarrer() }

    private fun ouvrir(plot: String = "P003"): ControleurTournee {
        val c = controleur()
        c.ouvrirTournee(File("../fixtures/echange/A1-tournee-depart/deperis.gpkg").inputStream())
        val p = c.etat.tournee!!.placette(plot)!!
        c.choisirPlacette(plot)
        c.enregistrerCentre(
            plot,
            CentreReleve(PointLambert93(p.prevu.xMetres + 3.0, p.prevu.yMetres - 2.0), 4.5, 10, maintenant, 1.0),
            null,
        )
        c.versArbres(plot)
        return c
    }

    private fun saisir(c: ControleurTournee, @Suppress("UNUSED_PARAMETER") repere: String) { // 018 : plus de numéro peint à saisir
        c.choisirEssence(Essences.toutes.first { it.nom == "Chêne sessile" })
        c.choisirMb(Note(2))
        c.choisirSecond(Note(1))
    }

    private val racinePhotos get() = File(tmp, "tournees/EXEMPLE-2027-01/photos/photos")

    @Test
    fun `une photo prise est nommee uuid_1, citee avec son SHA-256, et le dossier porte un nomedia`() {
        val c = ouvrir()
        saisir(c, "12")
        val octets = jpeg(3)
        assertTrue(c.ajouterPhoto(octets, listOf(SignalementImage.FLOU)))
        assertEquals(listOf(SignalementImage.FLOU), c.etat.arbre.photos.single().signalements)
        c.enregistrerArbre()

        val arbre = c.etat.tournee!!.placette("P003")!!.arbres.single()
        val nom = arbre.photos.single()
        assertEquals("photos/${arbre.uuid}_1.jpg", nom)
        val fichier = File(racinePhotos, "${arbre.uuid}_1.jpg")
        assertTrue(fichier.exists())
        assertEquals(Empreinte.sha256(fichier.readBytes()), citeeEnBase(c, arbre.uuid).single().second)
        assertTrue(File(racinePhotos.parentFile, ".nomedia").exists(), "aucune galerie n'indexe ce dossier")
        assertFalse(File(racinePhotos, ".nomedia").exists(), "le .nomedia ne doit pas entrer dans photos/ (photo_non_citee)")
        assertTrue(c.etat.arbre.photos.isEmpty(), "l'arbre suivant repart sans photo")
        assertEquals(emptyList(), File(tmp, "tournees/EXEMPLE-2027-01/photos-en-attente").listFiles().orEmpty().toList())
    }

    private fun citeeEnBase(c: ControleurTournee, uuid: String): List<Pair<String, String>> {
        val inst = JsonParser.parseString(EchangeDeperis.instantane(File(tmp, "tournees/EXEMPLE-2027-01/travail/deperis.gpkg"))).asJsonObject
        val ligne = inst.getAsJsonObject("tables").getAsJsonObject("notations").getAsJsonArray("lignes")
            .map { it.asJsonObject }.first { it["uuid"].asString == uuid }
        return ligne.getAsJsonArray("photos").map { it.asJsonObject["nom"].asString to it.asJsonObject["sha256"].asString }
    }

    @Test
    fun `une placette collecte garde de deux a quatre vues, nommees _1 a _4, et signale une seule vue`() {
        val c = ouvrir("P001")
        assertEquals(2, c.regimePhotos("P001").min)
        assertEquals(4, c.regimePhotos("P001").max)
        saisir(c, "12")
        c.ajouterPhoto(jpeg(1), emptyList())
        assertTrue(c.avertissementsArbre().any { it.startsWith("Photo manquante") }, "1 vue sur 2 à 4")
        for (k in 2..4) assertTrue(c.ajouterPhoto(jpeg(k), emptyList()))
        assertFalse(c.ajouterPhoto(jpeg(9), emptyList()), "une cinquième vue est refusée")
        assertTrue(c.avertissementsArbre().none { it.startsWith("Photo manquante") })
        c.enregistrerArbre()
        val arbre = c.etat.tournee!!.placette("P001")!!.arbres.single()
        assertEquals((1..4).map { "photos/${arbre.uuid}_$it.jpg" }, arbre.photos)
        assertEquals(4, citeeEnBase(c, arbre.uuid).size)
    }

    @Test
    fun `un JPEG qui arrive avec un EXIF est garde sans EXIF`() {
        val c = ouvrir()
        saisir(c, "12")
        val sale = jpeg(5, avecExif = true)
        assertTrue(JpegSansExif.contientExif(sale))
        c.ajouterPhoto(sale, emptyList())
        c.enregistrerArbre()
        val uuid = c.etat.tournee!!.placette("P003")!!.arbres.single().uuid
        assertFalse(JpegSansExif.contientExif(File(racinePhotos, "${uuid}_1.jpg").readBytes()))
    }

    @Test
    fun `une placette ordinaire n'accepte qu'une photo, et ce qui n'est pas un JPEG est refuse`() {
        val c = ouvrir()
        assertEquals(1, c.regimePhotos("P003").max)
        saisir(c, "12")
        assertFalse(c.ajouterPhoto(byteArrayOf(1, 2, 3, 4, 5, 6), emptyList()))
        assertTrue(c.etat.erreur!!.contains("JPEG"))
        assertTrue(c.ajouterPhoto(jpeg(1), emptyList()))
        assertFalse(c.ajouterPhoto(jpeg(2), emptyList()))
        assertEquals(1, c.etat.arbre.photos.size)
    }

    @Test
    fun `sans photo l'arbre s'enregistre quand meme et la photo manquante est signalee`() {
        val c = ouvrir()
        saisir(c, "12")
        assertTrue(c.avertissementsArbre().any { it.startsWith("Photo manquante") })
        c.enregistrerArbre()
        val arbre = c.etat.tournee!!.placette("P003")!!.arbres.single()
        assertEquals(emptyList(), arbre.photos)
        assertFalse(racinePhotos.exists() && racinePhotos.listFiles().orEmpty().any { it.name.endsWith(".jpg") })
        saisir(c, "13")
        c.ajouterPhoto(jpeg(1), emptyList())
        assertTrue(c.avertissementsArbre().none { it.startsWith("Photo manquante") })
    }

    @Test
    fun `retirer une photo la supprime`() {
        val c = ouvrir()
        saisir(c, "12")
        c.ajouterPhoto(jpeg(1), emptyList())
        val fichier = c.fichierEnAttente(c.etat.arbre.photos.single())!!
        assertTrue(fichier.exists())
        c.retirerPhoto(0)
        assertFalse(fichier.exists())
        assertTrue(c.etat.arbre.photos.isEmpty())
    }

    @Test
    fun `un arbre refuse par l'echange ne laisse aucune photo nommee, et la photo en attente reste`() {
        refus = true
        val c = ouvrir()
        saisir(c, "12")
        c.ajouterPhoto(jpeg(1), emptyList())
        c.enregistrerArbre()
        assertTrue(c.etat.erreur!!.startsWith("Refusé"))
        assertEquals(emptyList(), racinePhotos.listFiles().orEmpty().filter { it.name.endsWith(".jpg") })
        assertEquals(1, c.etat.arbre.photos.size, "l'opérateur peut corriger et enregistrer de nouveau")
        refus = false
        c.enregistrerArbre()
        assertEquals(1, c.etat.tournee!!.placette("P003")!!.arbres.single().photos.size)
    }

    @Test
    fun `le zip rendu contient la photo citee par la note et rien d'autre, sans refus de photo`() {
        val c = ouvrir()
        saisir(c, "12")
        c.ajouterPhoto(jpeg(4), listOf(SignalementImage.CONTRE_JOUR))
        c.enregistrerArbre()
        val uuid = c.etat.tournee!!.placette("P003")!!.arbres.single().uuid
        c.cloturerPlacette("P003")
        c.rendre()
        val r = c.etat.rendu!!
        assertTrue(r.motifs.none { it.contains("photo", ignoreCase = true) }, "motifs : ${r.motifs}")
        assertFalse(r.refuse, "verdict : ${r.verdict} ${r.motifs}")
        val zip = File(tmp, "documents/${c.etat.tournee!!.code}.zip")
        ZipFile(zip).use { z ->
            val photos = z.entries().asSequence().map { it.name }.filter { it.startsWith("photos/") }.toList()
            assertEquals(listOf("photos/${uuid}_1.jpg"), photos)
        }
    }

    // --- Mission 350 : la photo se range sur l'arbre du toucher --------------------------------------------------------

    @Test
    fun `une capture lancee sur l'arbre 1 et finie apres l'arbre 2 n'est pas rangee sur l'arbre 2`() {
        val c = ouvrir()
        saisir(c, "1")
        val cible = c.ciblePhoto()!! // toucher de « Prendre la photo » sur l'arbre 1
        c.enregistrerArbre() // l'opérateur passe à l'arbre 2 avant la fin de la capture
        assertFalse(c.ajouterPhoto(jpeg(1), emptyList(), cible), "la capture tardive vise l'arbre 1, déjà quitté")
        assertTrue(c.etat.arbre.photos.isEmpty(), "rien sur l'arbre 2")
        assertTrue(c.etat.erreur!!.contains("arbre précédent"))
        saisir(c, "2")
        c.enregistrerArbre()
        assertTrue(journal.saisies.none { it.first == "photo" }, "aucune photo n'a été rangée sur un arbre")
    }

    @Test
    fun `contre-epreuve, sans cible, la photo tardive se rangeait sur l'arbre suivant`() {
        val c = ouvrir()
        saisir(c, "1")
        c.enregistrerArbre()
        assertTrue(c.ajouterPhoto(jpeg(1), emptyList()), "ancien comportement : l'arbre 2 reçoit la photo de l'arbre 1")
        assertEquals(1, c.etat.arbre.photos.size)
    }

    @Test
    fun `une capture finie apres une rotation se range sur l'arbre du toucher`() {
        val c = ouvrir()
        saisir(c, "1")
        val cible = c.ciblePhoto()!!
        // La rotation recrée l'écran, pas l'arbre : la cible relevée avant reste la bonne.
        assertEquals(cible, c.ciblePhoto())
        assertTrue(c.ajouterPhoto(jpeg(1), emptyList(), cible))
        assertEquals(1, c.etat.arbre.photos.size)
    }

    @Test
    fun `un arbre rouvert a sa propre cible et une capture de l'arbre suivant ne s'y range pas`() {
        val c = ouvrir()
        saisir(c, "1")
        c.enregistrerArbre()
        val cible2 = c.ciblePhoto()!!
        c.rouvrirArbre(1)
        assertFalse(c.ajouterPhoto(jpeg(1), emptyList(), cible2))
        assertTrue(c.etat.arbre.photos.isEmpty())
    }

    // --- Mission 023 : Documents/Ramulus et photos orphelines ----------------------------------------------------

    private val code = "EXEMPLE-2027-01"
    private val documents get() = File(tmp, "Documents/Ramulus")

    private fun noterAvecPhoto(c: ControleurTournee) {
        saisir(c, "12")
        c.ajouterPhoto(jpeg(1), emptyList())
        c.enregistrerArbre()
    }

    private fun rendreSansRefus(c: ControleurTournee) {
        c.rendre()
        val r = c.etat.rendu!!
        assertFalse(r.refuse, "verdict : ${r.verdict} ${r.motifs}")
        assertTrue(r.motifs.none { it.contains("photo", ignoreCase = true) }, "motifs : ${r.motifs}")
    }

    @Test
    fun `une photo prise est rangee sous Documents Ramulus avec un nomedia, et le rendu passe`() {
        photosPubliques = documents
        val c = ouvrir("P001")
        noterAvecPhoto(c)
        assertEquals(1, File(documents, "$code/photos").list()!!.size)
        assertTrue(File(documents, "$code/.nomedia").isFile)
        assertTrue(racinePhotos.list().isNullOrEmpty())
        rendreSansRefus(c)
    }

    @Test
    fun `les photos deja prises sont deplacees au lancement, meme SHA-256`() {
        noterAvecPhoto(ouvrir("P001"))
        val ancienne = racinePhotos.listFiles()!!.single()
        val empreinte = Empreinte.sha256(ancienne.readBytes())
        photosPubliques = documents
        val c = controleur()
        assertFalse(ancienne.exists())
        assertEquals(empreinte, Empreinte.sha256(File(documents, "$code/photos/${ancienne.name}").readBytes()))
        c.reprendre(code)
        rendreSansRefus(c)
    }

    @Test
    fun `une photo orpheline est mise a part a l'ouverture, jamais effacee, et le rendu est accepte`() {
        photosPubliques = documents
        noterAvecPhoto(ouvrir("P001"))
        val orpheline = File(documents, "$code/photos/orpheline_1.jpg").apply { writeBytes(jpeg(7)) }
        val octets = orpheline.readBytes()
        val c = controleur()
        c.reprendre(code)
        assertFalse(orpheline.exists())
        assertContentEquals(octets, File(documents, "$code/photos-remplacees/orpheline_1.jpg").readBytes())
        assertEquals(1, File(documents, "$code/photos").list()!!.size, "la photo citée reste")
        rendreSansRefus(c)
    }

    @Test
    fun `Documents inaccessible, les photos restent dans l'application et l'operateur est averti`() {
        photosPubliques = File(tmp, "pas-un-dossier").apply { writeText("x") }
        val c = ouvrir("P001")
        assertTrue(c.etat.avertissements.any { it.contains("Documents/Ramulus") } || run {
            c.reprendre(code); c.etat.avertissements.any { it.contains("Documents/Ramulus") }
        })
        c.versArbres("P001")
        noterAvecPhoto(c)
        assertEquals(1, racinePhotos.list()!!.size)
    }


    // --- Mission 024 : confirmer avant d'abandonner l'arbre en cours ----------------------------------------------

    /** Un arbre noté (rang 1), puis un autre en cours, sur la placette P001. */
    private fun unArbreNote(): ControleurTournee = ouvrir("P001").also { saisir(it, "12"); it.enregistrerArbre() }

    @Test
    fun `toucher un autre arbre avec une note et une photo en cours ne change rien sans confirmation`() {
        val c = unArbreNote()
        c.choisirMb(Note(1))
        c.ajouterPhoto(jpeg(3), emptyList())
        val avant = c.etat.arbre
        val fichier = c.fichierEnAttente(avant.photos.single())!!
        c.rouvrirArbre(1)
        assertEquals<Abandon?>(Abandon.Rouvrir(1), c.etat.abandonDemande)
        assertEquals(avant, c.etat.arbre)
        assertTrue(fichier.isFile)
        c.continuerArbre()
        assertEquals(null, c.etat.abandonDemande)
        assertEquals(avant, c.etat.arbre)
        assertTrue(fichier.isFile)
    }

    @Test
    fun `abandon confirme, l'arbre en cours et ses photos en attente sont abandonnes`() {
        val c = unArbreNote()
        c.ajouterPhoto(jpeg(3), emptyList())
        val fichier = c.fichierEnAttente(c.etat.arbre.photos.single())!!
        c.rouvrirArbre(1)
        assertTrue(fichier.isFile)
        c.confirmerAbandon()
        assertEquals(null, c.etat.abandonDemande)
        assertTrue(c.etat.arbre.rouvert)
        assertEquals(1, c.etat.arbre.rang)
        assertFalse(fichier.exists())
    }

    @Test
    fun `arbre en cours vide, pas de question`() {
        val c = unArbreNote()
        c.rouvrirArbre(1)
        assertEquals(null, c.etat.abandonDemande)
        assertTrue(c.etat.arbre.rouvert)
    }


    // --- Reprise 1 de la mission 394 ------------------------------------------------------------------------------

    @Test
    fun `correction, la mise a part echoue, le journal est ecrit quand meme et l'operateur averti`() {
        val c = ouvrir("P001")
        noterAvecPhoto(c)
        File(tmp, "tournees/$code/photos-remplacees").writeText("pas un dossier")
        c.rouvrirArbre(1)
        c.reprendrePhoto(1)
        c.ajouterPhoto(jpeg(5), emptyList())
        journal.saisies.clear()
        c.enregistrerArbre()
        assertEquals(listOf("notation", "photo"), journal.saisies.map { it.first })
        assertTrue(c.etat.avertissements.any { it.contains("mise à part") }, "${c.etat.avertissements}")
        assertFalse(c.etat.arbre.rouvert)
    }

    @Test
    fun `au lancement les tournees sont montrees avant la copie des photos`() {
        noterAvecPhoto(ouvrir("P001"))
        photosPubliques = documents
        var vu: EtatTournee? = null
        lateinit var c: ControleurTournee
        ranger = { _, _ -> vu = c.etat }
        c = ControleurTournee(
            racine = File(tmp, "tournees"), echange = echange, journal = journal, stock = StockFixe(),
            export = ExportCopie(tmp), versionRamulus = "test", photosPubliques = photosPubliques, ranger = ranger,
        )
        c.demarrer()
        assertEquals(Ecran.Accueil, vu!!.ecran)
        assertEquals(1, vu!!.enCours.size)
        assertTrue(vu!!.rangement)
        assertFalse(c.etat.rangement)
    }

    @Test
    fun `une photo supprimee par un tiers est signalee a l'ouverture avec sa placette et son arbre`() {
        noterAvecPhoto(ouvrir("P001"))
        racinePhotos.listFiles()!!.single().delete()
        val c = controleur()
        c.reprendre(code)
        assertTrue(c.etat.avertissements.any { it.contains("P001") && it.contains("arbre 1") }, "${c.etat.avertissements}")
    }

    private fun entame(): ControleurTournee = ouvrir("P001").also {
        saisir(it, "12"); it.enregistrerArbre(); it.choisirMb(Note(1)); it.ajouterPhoto(jpeg(3), emptyList())
    }

    @Test
    fun `clore la placette avec un arbre entame pose la question, continuer garde tout`() {
        val c = entame()
        val avant = c.etat.arbre
        c.cloturerPlacette("P001")
        assertEquals<Abandon?>(Abandon.Clore("P001"), c.etat.abandonDemande)
        assertFalse(c.etat.tournee!!.placette("P001")!!.estNotee)
        c.continuerArbre()
        assertEquals(avant, c.etat.arbre)
        c.cloturerPlacette("P001")
        c.confirmerAbandon()
        assertTrue(c.etat.tournee!!.placette("P001")!!.estNotee)
        assertEquals(Ecran.Placettes, c.etat.ecran)
    }

    @Test
    fun `le retour arriere avec un arbre entame pose la question`() {
        val c = entame()
        val fichier = c.fichierEnAttente(c.etat.arbre.photos.single())!!
        c.retour()
        assertEquals<Abandon?>(Abandon.Retour, c.etat.abandonDemande)
        assertEquals(Ecran.Arbres("P001"), c.etat.ecran)
        assertTrue(fichier.isFile)
        c.confirmerAbandon()
        assertEquals(Ecran.Placette("P001"), c.etat.ecran)
        assertFalse(fichier.exists())
    }

    @Test
    fun `un arbre rouvert sans changement ne pose pas de question, et le retoucher garde les changements`() {
        val c = unArbreNote()
        c.rouvrirArbre(1)
        c.retour()
        assertEquals(null, c.etat.abandonDemande)
        assertEquals(Ecran.Placette("P001"), c.etat.ecran)
        c.versArbres("P001")
        c.rouvrirArbre(1)
        c.choisirMb(Note(5))
        c.rouvrirArbre(1)
        assertEquals(null, c.etat.abandonDemande)
        assertEquals(Note(5), c.etat.arbre.mb)
    }

}
