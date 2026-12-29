package io.github.pobsteta.ramulus.tournee

import io.github.pobsteta.ramulus.core.photo.Empreinte
import java.io.File
import java.io.FileOutputStream
import java.io.IOException

/**
 * Où sont les photos d'une tournée, et comment elles changent de place (mission 023, ADR 0006). **Aucune photo n'est
 * effacée** : un original n'est retiré qu'après que sa copie a redonné la même empreinte SHA-256.
 *
 * Tant que la marque [MARQUE] manque, les photos sont dans le dossier privé de la tournée (`photos/photos/`,
 * `photos-remplacees/`). Une fois **toutes** copiées et vérifiées, la marque donne le dossier public
 * (`Documents/Ramulus/<code>/`), et les originaux sont retirés. Coupée avant la marque, la migration recommence ;
 * coupée après, les originaux restants sont retirés au passage suivant.
 */
object RangementPhotos {
    private const val MARQUE = "photos-publiques"
    const val PLACE_INSUFFISANTE = "place insuffisante sur l'appareil"

    private fun publicDe(dossierTournee: File): File? =
        File(dossierTournee, MARQUE).takeIf { it.isFile }?.readText()?.takeIf { it.isNotBlank() }?.let(::File)

    /** La racine donnée au rendu : les photos citées sont sous `racine/photos/`. */
    fun racine(dossierTournee: File): File = publicDe(dossierTournee) ?: File(dossierTournee, "photos")

    /** Les photos reprises ou orphelines : hors de `photos/` (R10c), mais gardées. */
    fun remplacees(dossierTournee: File): File = File(publicDe(dossierTournee) ?: dossierTournee, "photos-remplacees")

    /**
     * Range les photos de la tournée sous [public]. Lève [IOException] si le dossier n'est pas utilisable ou si une
     * copie n'est pas fidèle ; aucun original n'est alors retiré. Se rejoue sans dommage.
     */
    fun migrer(dossierTournee: File, public: File, copier: (File, File) -> Unit = ::copierSurDisque) {
        preparer(public)
        val paires = listOf(
            File(dossierTournee, "photos/photos") to File(public, "photos"),
            File(dossierTournee, "photos-remplacees") to File(public, "photos-remplacees"),
        ).flatMap { (source, cible) ->
            source.listFiles { f -> f.isFile }.orEmpty().map { it to File(cible, it.name) }
        }
        paires.forEach { (source, cible) -> copierVerifie(source, cible, public, copier) }
        val marque = File(dossierTournee, MARQUE)
        if (!marque.isFile) {
            dossierTournee.mkdirs()
            val tmp = File(dossierTournee, "$MARQUE.partiel")
            ecrire(tmp, dossierTournee) {
                FileOutputStream(tmp).use { it.write(public.absolutePath.toByteArray()); it.fd.sync() }
                if (!tmp.renameTo(marque)) throw IOException("marque de migration non écrite")
            }
        }
        paires.forEach { (source, cible) -> if (empreinte(source) == empreinte(cible)) source.delete() }
    }

    /**
     * Déplace [source] dans [dossier] sans jamais écraser un autre fichier (il prend alors le suffixe `-2`, `-3`…).
     */
    fun mettreAPart(source: File, dossier: File) {
        if (!dossier.isDirectory && !dossier.mkdirs()) throw IOException("dossier ${dossier.name} impossible à créer")
        val cible = generateSequence(1) { it + 1 }
            .map { File(dossier, if (it == 1) source.name else "${source.nameWithoutExtension}-$it.${source.extension}") }
            .first { !it.exists() }
        if (source.renameTo(cible)) return
        copierVerifie(source, cible, dossier.parentFile!!, ::copierSurDisque)
        source.delete()
    }

    /** Le dossier public avec son `.nomedia`, essayé avec un `.jpg` : Android peut refuser une image ici. */
    private fun preparer(public: File) {
        if (!public.isDirectory && !public.mkdirs()) throw IOException("dossier ${public.name} impossible à créer")
        val nomedia = File(public, ".nomedia")
        if (!nomedia.exists()) nomedia.writeBytes(ByteArray(0))
        val essai = File(public, "essai-ecriture.jpg")
        ecrire(essai, public) { essai.writeBytes(byteArrayOf(1)) }
        essai.delete()
    }

    /** Copie par un fichier temporaire hors de `photos/` : [cible] n'existe jamais à moitié écrite. */
    private fun copierVerifie(source: File, cible: File, zoneTemporaire: File, copier: (File, File) -> Unit) {
        val attendue = empreinte(source)
        if (cible.isFile) {
            if (empreinte(cible) == attendue) return
            throw IOException("${cible.name} existe déjà avec un autre contenu")
        }
        cible.parentFile!!.mkdirs()
        val tmp = File(zoneTemporaire, "${source.name}.partiel")
        ecrire(tmp, zoneTemporaire, source.length()) {
            copier(source, tmp)
            if (empreinte(tmp) != attendue) throw IOException("copie infidèle : ${source.name}")
            if (!tmp.renameTo(cible)) throw IOException("${cible.name} non écrit")
        }
    }

    /** Écrit par [geste] ; en cas d'échec, retire [partiel] et nomme le disque plein. */
    private fun ecrire(partiel: File, dossier: File, taille: Long = 1, geste: () -> Unit) {
        try {
            geste()
        } catch (e: IOException) {
            partiel.delete()
            val message = e.message.orEmpty()
            if ("ENOSPC" in message || "No space left" in message || dossier.usableSpace < taille) {
                throw IOException(PLACE_INSUFFISANTE, e)
            }
            throw e
        }
    }

    private fun empreinte(f: File): String? = if (f.isFile) f.inputStream().use { Empreinte.sha256(it) } else null

    /** Copie et force l'écriture sur le disque : l'original n'est retiré qu'après. */
    private fun copierSurDisque(source: File, cible: File) {
        FileOutputStream(cible).use { sortie ->
            source.inputStream().use { it.copyTo(sortie) }
            sortie.fd.sync()
        }
    }
}
