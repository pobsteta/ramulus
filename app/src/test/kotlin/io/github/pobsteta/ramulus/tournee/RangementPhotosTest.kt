package io.github.pobsteta.ramulus.tournee

import java.io.File
import java.io.IOException
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import java.nio.file.Files
import kotlin.test.AfterTest
import kotlin.test.Test

/** Mission 023 : photos déjà prises migrées vers Documents/Ramulus, sans perte. */
class RangementPhotosTest {
    private val tmp = Files.createTempDirectory("ramulus-rangement").toFile()

    @AfterTest
    fun nettoyer() {
        tmp.deleteRecursively()
    }

    private val contenus = mapOf(
        "photos/photos/a_1.jpg" to byteArrayOf(1, 2, 3),
        "photos/photos/b_1.jpg" to byteArrayOf(4, 5, 6, 7),
        "photos-remplacees/c_1.jpg" to byteArrayOf(8),
    )

    private fun tournee(): Pair<File, File> {
        val dossier = File(tmp, "privé/T1")
        contenus.forEach { (nom, o) -> File(dossier, nom).apply { parentFile!!.mkdirs() }.writeBytes(o) }
        return dossier to File(tmp, "Documents/T1")
    }

    private fun verifierPublic(dossier: File, public: File) {
        assertEquals(public, RangementPhotos.racine(dossier))
        assertContentEquals(byteArrayOf(1, 2, 3), File(public, "photos/a_1.jpg").readBytes())
        assertContentEquals(byteArrayOf(4, 5, 6, 7), File(public, "photos/b_1.jpg").readBytes())
        assertContentEquals(byteArrayOf(8), File(public, "photos-remplacees/c_1.jpg").readBytes())
        assertTrue(File(public, ".nomedia").isFile)
        contenus.keys.forEach { assertFalse(File(dossier, it).exists(), it) }
        assertEquals(setOf("a_1.jpg", "b_1.jpg"), File(public, "photos").list()!!.toSet())
    }

    @Test
    fun `la migration deplace chaque photo sans la changer, avec un nomedia`() {
        val (dossier, public) = tournee()
        RangementPhotos.migrer(dossier, public)
        verifierPublic(dossier, public)
    }

    @Test
    fun `une migration coupee au milieu ne perd rien et se reprend`() {
        val (dossier, public) = tournee()
        var copies = 0
        assertFailsWith<IOException> {
            RangementPhotos.migrer(dossier, public) { source, cible ->
                if (++copies == 2) {
                    cible.writeBytes(byteArrayOf(0)) // la coupure laisse un fichier tronqué
                    throw IOException("coupure")
                }
                source.copyTo(cible, overwrite = true)
            }
        }
        contenus.forEach { (nom, o) -> assertContentEquals(o, File(dossier, nom).readBytes(), nom) }
        assertEquals(File(dossier, "photos"), RangementPhotos.racine(dossier))
        RangementPhotos.migrer(dossier, public)
        verifierPublic(dossier, public)
    }

    @Test
    fun `une copie qui ne redonne pas l'empreinte ne fait retirer aucun original`() {
        val (dossier, public) = tournee()
        assertFailsWith<IOException> { RangementPhotos.migrer(dossier, public) { _, cible -> cible.writeBytes(byteArrayOf(9)) } }
        contenus.forEach { (nom, o) -> assertContentEquals(o, File(dossier, nom).readBytes(), nom) }
    }

    @Test
    fun `une coupure entre la copie et le retrait des originaux se termine au lancement suivant`() {
        val (dossier, public) = tournee()
        RangementPhotos.migrer(dossier, public)
        File(dossier, "photos/photos/a_1.jpg").writeBytes(byteArrayOf(1, 2, 3))
        RangementPhotos.migrer(dossier, public)
        verifierPublic(dossier, public)
    }

    @Test
    fun `disque plein, le message le dit et le fichier partiel est retire`() {
        val (dossier, public) = tournee()
        val erreur = assertFailsWith<IOException> {
            RangementPhotos.migrer(dossier, public) { _, cible ->
                cible.writeBytes(byteArrayOf(1))
                throw IOException("write failed: ENOSPC (No space left on device)")
            }
        }
        assertTrue(erreur.message!!.contains("place insuffisante"), erreur.message)
        assertTrue(public.walk().none { it.name.endsWith(".partiel") })
        contenus.forEach { (nom, o) -> assertContentEquals(o, File(dossier, nom).readBytes(), nom) }
    }

}
