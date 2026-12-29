package io.github.pobsteta.ramulus.tournee

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.Image
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import io.github.pobsteta.ramulus.accueil.EcranAccueil
import io.github.pobsteta.ramulus.accueil.EcranParametres
import io.github.pobsteta.ramulus.accueil.ReglagesRamulus
import io.github.pobsteta.ramulus.core.deperis.Essences
import io.github.pobsteta.ramulus.gnss.ReleverLeCentre
import io.github.pobsteta.ramulus.notation.ClasseEnCours
import io.github.pobsteta.ramulus.notation.LigneNotes
import io.github.pobsteta.ramulus.photo.EcranPhoto
import io.github.pobsteta.ramulus.photo.PriseDeVue
import io.github.pobsteta.ramulus.core.photo.RegimePhotos
import io.github.pobsteta.ramulus.photo.fourchetteDeVues
import io.github.pobsteta.ramulus.photo.rappelDeConvention
import io.github.pobsteta.ramulus.ui.theme.AVerifierEtiquette
import io.github.pobsteta.ramulus.ui.theme.couleurClasse
import java.util.Locale

/*
 * Les écrans d'une tournée (mission 006). Fiche d'affichage : chaque écran répond à une question de l'opérateur en
 * forêt, montre une chose en grand, et tient en peu de lignes. Gants, soleil, une main : cibles de 64 dp au moins,
 * aucune saisie au clavier sauf le numéro peint et le nom de l'opérateur. Quatre couleurs : vert (action), rouge
 * (refus), alerte de terrain-style (à vérifier), gris (le reste) ; les couleurs des classes A à F sont celles de l'abaque.
 */

/** Ce que l'écran montre. Toujours quelque chose : jamais d'écran vide (écart de 006 au premier lancement). */
enum class Vue { NOM, ACCUEIL, PARAMETRES, PLACETTES, PLACETTE, CENTRE, ARBRES, RENDU }

/**
 * La vue à montrer pour un état. Avant que le nom de l'opérateur soit lu, c'est l'accueil (liste vide, bandeau, menu) ;
 * une tournée ou une placette introuvable ramène à la vue au-dessus, jamais à du vide.
 */
fun vueDe(etat: EtatTournee): Vue {
    val t = etat.tournee
    return when (val e = etat.ecran) {
        Ecran.Operateur -> Vue.NOM
        Ecran.Accueil -> Vue.ACCUEIL
        Ecran.Parametres -> Vue.PARAMETRES
        Ecran.Placettes -> if (t != null) Vue.PLACETTES else Vue.ACCUEIL
        Ecran.Rendu -> if (t != null) Vue.RENDU else Vue.ACCUEIL
        is Ecran.Placette -> if (t?.placette(e.plotId) != null) Vue.PLACETTE else if (t != null) Vue.PLACETTES else Vue.ACCUEIL
        is Ecran.Centre -> if (t?.placette(e.plotId) != null) Vue.CENTRE else if (t != null) Vue.PLACETTES else Vue.ACCUEIL
        is Ecran.Arbres -> if (t?.placette(e.plotId) != null) Vue.ARBRES else if (t != null) Vue.PLACETTES else Vue.ACCUEIL
    }
}

@Composable
fun AppRamulus(vm: TourneeViewModel, reglages: ReglagesRamulus) {
    val c = vm.controleur
    val etat by c.etats.collectAsState()
    BackHandler(enabled = etat.ecran !in listOf(Ecran.Accueil, Ecran.Operateur)) { vm.enArriere { c.retour() } }
    val plotId = when (val e = etat.ecran) {
        is Ecran.Placette -> e.plotId
        is Ecran.Centre -> e.plotId
        is Ecran.Arbres -> e.plotId
        else -> ""
    }
    when (vueDe(etat)) {
        Vue.NOM -> EcranOperateur(etat) { nom -> vm.enArriere { c.definirOperateur(nom) } }
        Vue.ACCUEIL -> EcranAccueil(vm, etat, reglages)
        Vue.PARAMETRES -> EcranParametres(vm, etat, reglages)
        Vue.PLACETTES -> EcranPlacettes(vm, etat)
        Vue.PLACETTE -> EcranPlacette(vm, etat, plotId)
        Vue.CENTRE -> EcranCentre(vm, etat, plotId, reglages)
        Vue.ARBRES -> EcranArbres(vm, etat, plotId)
        Vue.RENDU -> EcranRendu(vm, etat)
    }
}

// --- Éléments communs -------------------------------------------------------------------------------------------

private const val REGLE_CHOIX_PAR_DEFAUT = "Kraft 1 à 3, tour d'horizon depuis le nord, sens horaire"

@Composable
private fun Page(
    titre: String,
    question: String? = null,
    pied: String? = null,
    retour: (() -> Unit)? = null,
    contenu: @Composable () -> Unit,
) {
    Scaffold { marges ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(marges)
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            if (retour != null) {
                TextButton(onClick = retour, Modifier.heightIn(min = 48.dp)) { Text("‹ Retour", fontSize = 17.sp) }
            }
            Text(titre, fontSize = 34.sp, fontWeight = FontWeight.Bold)
            if (question != null) Text(question, style = MaterialTheme.typography.titleMedium)
            contenu()
            if (pied != null) Text(pied, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun GrosBouton(texte: String, enabled: Boolean = true, principal: Boolean = true, onClick: () -> Unit) {
    val mod = Modifier.fillMaxWidth().heightIn(min = 64.dp)
    if (principal) {
        Button(onClick = onClick, enabled = enabled, modifier = mod) { Text(texte, fontSize = 20.sp) }
    } else {
        OutlinedButton(onClick = onClick, enabled = enabled, modifier = mod) { Text(texte, fontSize = 20.sp) }
    }
}

@Composable
private fun Erreur(texte: String?) {
    if (texte != null) Text(texte, color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.SemiBold, fontSize = 17.sp)
}

@Composable
private fun AVerifier(lignes: List<String>) {
    for (l in lignes) AVerifierEtiquette(l, fontSize = 16.sp)
}

private fun pied(t: TourneeLue, operateur: String?): String =
    "Tournée ${t.code} · préparée le ${t.prepareLe?.take(10) ?: "?"} · Nemeton ${t.versionNemeton ?: "?"} · $operateur"

// --- 1. Qui êtes-vous ? -----------------------------------------------------------------------------------------

@Composable
private fun EcranOperateur(etat: EtatTournee, valider: (String) -> Unit) {
    var nom by rememberSaveable { mutableStateOf("") }
    Page("Ramulus", "Quel est votre nom ?", pied = "Saisi une fois. Il reste sur ce téléphone et signe vos notes.") {
        OutlinedTextField(
            value = nom,
            onValueChange = { nom = it },
            singleLine = true,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
            modifier = Modifier.fillMaxWidth(),
            textStyle = MaterialTheme.typography.titleLarge,
        )
        Erreur(etat.erreur)
        GrosBouton("Valider", enabled = nom.isNotBlank()) { valider(nom) }
    }
}

// --- 3. Quelle placette ? ---------------------------------------------------------------------------------------

@Composable
private fun EcranPlacettes(vm: TourneeViewModel, etat: EtatTournee) {
    val t = etat.tournee ?: return
    val c = vm.controleur
    Page(
        titre = t.code,
        question = "${t.nbNotees} sur ${t.placettes.size} placettes notées" + if (t.estContreNotation) " · contre-notation" else "",
        pied = pied(t, etat.operateur),
        retour = { vm.enArriere { c.retour() } },
    ) {
        LinearProgressIndicator(progress = { t.nbNotees.toFloat() / t.placettes.size.coerceAtLeast(1) }, Modifier.fillMaxWidth())
        AVerifier(etat.avertissements)
        for (p in t.placettes) {
            val statut = p.statut
            val (libelle, couleur) = when (statut) {
                Statut.NOTEE -> "Notée" to MaterialTheme.colorScheme.primary
                Statut.EN_COURS -> "${p.nbRangsNotes} sur ${p.nbArbres} arbres" to null // à vérifier : état `alerte`
                Statut.CENTRE_RELEVE -> "Centre relevé" to null
                Statut.A_FAIRE -> "À faire" to MaterialTheme.colorScheme.onSurfaceVariant
            }
            Row(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 72.dp)
                    .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(12.dp))
                    .clickable { c.choisirPlacette(p.plotId) }
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(p.plotId, fontSize = 26.sp, fontWeight = FontWeight.Bold)
                if (couleur == null) AVerifierEtiquette(libelle, fontSize = 20.sp)
                else Text(libelle, fontSize = 20.sp, color = couleur, fontWeight = FontWeight.SemiBold)
            }
        }
        GrosBouton("Rendre le .zip", principal = t.nbNotees > 0) { c.versRendu() }
    }
}

// --- 4. Que faire sur cette placette ? --------------------------------------------------------------------------

@Composable
private fun EcranPlacette(vm: TourneeViewModel, etat: EtatTournee, plotId: String) {
    val t = etat.tournee ?: return
    val p = t.placette(plotId) ?: return
    val c = vm.controleur
    val saison = c.avertissementSaison(plotId)
    val centre = p.centre
    Page(
        titre = plotId,
        question = when (p.statut) {
            Statut.NOTEE -> "Placette notée"
            else -> "${p.nbRangsNotes} sur ${p.nbArbres} arbres notés"
        },
        pied = pied(t, etat.operateur),
        retour = { vm.enArriere { c.retour() } },
    ) {
        // K1 : la règle de choix et le tour d'horizon, rappelés ici (Pascal, 2026-10-28).
        Column(
            Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(12.dp)).padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text("Règle de choix", style = MaterialTheme.typography.labelLarge)
            Text(p.regleChoix ?: REGLE_CHOIX_PAR_DEFAUT, fontSize = 18.sp)
        }
        if (saison != null) AVerifier(listOf(saison))
        Erreur(etat.erreur)
        if (t.estContreNotation) {
            Text(
                if (centre != null) "Centre du premier opérateur : ${un(centre.x)} ; ${un(centre.y)} (lecture seule)" else "Centre : non fourni",
                style = MaterialTheme.typography.bodyMedium,
            )
        } else {
            if (centre != null) {
                Text("Centre relevé · ±${centre.precisionM?.let { un(it) } ?: "?"} m", style = MaterialTheme.typography.bodyMedium)
            }
            // Relever de nouveau remplace le centre (mission 015) : il en reste un par placette.
            GrosBouton(
                if (centre != null) "Relever de nouveau" else "Relever le centre",
                principal = centre == null,
            ) { c.versCentre(plotId) }
        }
        GrosBouton(
            if (p.estNotee) "Voir les arbres" else "Noter les arbres",
            principal = centre != null || t.estContreNotation,
        ) { vm.enArriere { c.versArbres(plotId) } }
        if (!p.estNotee) {
            GrosBouton("Clore la placette", enabled = p.arbres.isNotEmpty(), principal = p.complete) {
                vm.enArriere { c.cloturerPlacette(plotId) }
            }
            if (p.arbres.isNotEmpty() && !p.complete) {
                AVerifier(listOf("${p.nbRangsNotes} sur ${p.nbArbres} arbres notés : vous pouvez clore quand même."))
            }
            if (!t.estContreNotation && centre == null && p.arbres.isNotEmpty()) AVerifier(listOf("Aucun centre relevé."))
        }
        if (p.collectePhotos) {
            Text("Placette « collecte » : ${fourchetteDeVues(RegimePhotos.COLLECTE)} photos du houppier par arbre, à 90° les unes des autres.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

// --- 5. Où est le centre ? --------------------------------------------------------------------------------------

@Composable
private fun EcranCentre(vm: TourneeViewModel, etat: EtatTournee, plotId: String, reglages: ReglagesRamulus) {
    val t = etat.tournee ?: return
    val p = t.placette(plotId) ?: return
    Page(plotId, pied = pied(t, etat.operateur), retour = { vm.enArriere { vm.controleur.retour() } }) {
        Erreur(etat.erreur)
        if (p.centre != null) Text("Un centre est déjà relevé : le nouveau le remplacera.", style = MaterialTheme.typography.bodyMedium)
        ReleverLeCentre(
            prevu = p.prevu,
            reglages = reglages,
            surCentre = { centre, ecart -> vm.enArriere { vm.controleur.enregistrerCentre(plotId, centre, ecart) } },
        )
    }
}

// --- 6. Cet arbre, quelle note ? --------------------------------------------------------------------------------

@Composable
private fun EcranArbres(vm: TourneeViewModel, etat: EtatTournee, plotId: String) {
    val t = etat.tournee ?: return
    val p = t.placette(plotId) ?: return
    val c = vm.controleur
    val a = etat.arbre
    val contexte = LocalContext.current
    var menu by remember { mutableStateOf(false) }
    var photographie by rememberSaveable { mutableStateOf(false) }
    if (photographie) {
        EcranPhoto(vm, plotId) { photographie = false }
        return
    }
    val regime = c.regimePhotos(plotId)

    Page(
        titre = "$plotId · arbre ${a.rang} sur ${p.nbArbres}",
        question = p.regleChoix ?: REGLE_CHOIX_PAR_DEFAUT,
        pied = pied(t, etat.operateur),
        retour = { vm.enArriere { c.retour() } },
    ) {
        // Une placette close ne reçoit plus d'arbre, mais ses arbres se corrigent (arbitrage du 2026-10-30).
        val formulaire = (!p.complete && !p.estNotee) || a.rouvert
        if (!formulaire) {
            Text((if (p.estNotee) "Placette close" else "Placette complète") + " : ${p.nbRangsNotes} arbres sur ${p.nbArbres}", style = MaterialTheme.typography.titleLarge)
            if (!p.estNotee) GrosBouton("Clore la placette", principal = true) { vm.enArriere { c.cloturerPlacette(plotId) } }
        } else Text(
            "Arbre ${a.rang} sur ${p.nbArbres} — continuez le tour depuis le nord, sens horaire",
            style = MaterialTheme.typography.titleLarge,
        )
        if (formulaire) Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Box {
            OutlinedButton(onClick = { menu = true }, Modifier.fillMaxWidth().heightIn(min = 64.dp)) {
                Text(a.essence?.nom ?: "Choisir l'essence", fontSize = 20.sp)
            }
            DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                for (e in Essences.toutes) {
                    DropdownMenuItem(text = { Text(e.nom, fontSize = 18.sp) }, onClick = { c.choisirEssence(e); menu = false })
                }
            }
        }
        val essence = a.essence
        if (essence != null) {
            val fiche = essence.fiche(p.saison) ?: essence.fiche(io.github.pobsteta.ramulus.core.deperis.Saison.ETE)
            if (fiche != null) {
                TextButton(onClick = { contexte.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(fiche))) }) {
                    Text("Ouvrir la fiche du DSF")
                }
            }
            LigneNotes("Mortalité de branches (MB)", a.mb) { c.choisirMb(it) }
            LigneNotes("${essence.type.secondCritere.libelle} (${essence.type.secondCritere.name})", a.second) { c.choisirSecond(it) }
            ClasseEnCours(a.classe)
        }
        // La note d'abord, la photo après (brief) ; elle n'est jamais obligatoire pour enregistrer l'arbre.
        if (a.complet && (!p.estNotee || a.rouvert)) {
            Text("Photo du houppier", style = MaterialTheme.typography.titleMedium)
            for (l in rappelDeConvention(regime)) Text(l, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            // Arbre rouvert : chaque vue de la note corrigée passe à la nouvelle sous le même numéro, sauf si
            // l'opérateur la reprend : la photo reprise prend alors ce numéro (arbitrage du 2026-10-30).
            a.photosAnciennes.forEachIndexed { i, nom ->
                val reprise = a.photos.indexOfLast { it.reprendVue == i + 1 }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    val fichier = if (reprise >= 0) c.fichierEnAttente(a.photos[reprise]) else c.fichierGarde(nom)
                    val miniature = remember(fichier?.path) {
                        fichier?.let { f ->
                            BitmapFactory.decodeFile(f.path, BitmapFactory.Options().apply { inSampleSize = 8 })?.asImageBitmap()
                        }
                    }
                    if (miniature != null) Image(miniature, contentDescription = "Vue ${i + 1}", modifier = Modifier.size(64.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Vue ${i + 1} · " + if (reprise >= 0) "reprise" else "gardée", fontWeight = FontWeight.Bold)
                        if (reprise >= 0) for (sg in a.photos[reprise].signalements) AVerifierEtiquette(PriseDeVue.enClair(sg))
                    }
                    if (reprise >= 0) {
                        TextButton(onClick = { vm.enArriere { c.retirerPhoto(reprise) } }, Modifier.heightIn(min = 48.dp)) { Text("Garder l'ancienne") }
                    } else {
                        TextButton(onClick = { c.reprendrePhoto(i + 1); photographie = true }, Modifier.heightIn(min = 48.dp)) { Text("Reprendre") }
                    }
                }
            }
            var numero = a.photosAnciennes.size
            a.photos.forEachIndexed { i0, photo ->
                if (photo.reprendVue != null) return@forEachIndexed
                numero += 1
                val i = numero - 1
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    val fichier = c.fichierEnAttente(photo)
                    val miniature = remember(photo.fichier) {
                        fichier?.let { f ->
                            BitmapFactory.decodeFile(f.path, BitmapFactory.Options().apply { inSampleSize = 8 })?.asImageBitmap()
                        }
                    }
                    if (miniature != null) Image(miniature, contentDescription = "Vue ${i + 1}", modifier = Modifier.size(64.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Vue ${i + 1}", fontWeight = FontWeight.Bold)
                        for (sg in photo.signalements) AVerifierEtiquette(PriseDeVue.enClair(sg))
                    }
                    TextButton(onClick = { vm.enArriere { c.retirerPhoto(i0) } }, Modifier.heightIn(min = 48.dp)) { Text("Retirer") }
                }
            }
            GrosBouton(
                if (a.nbPhotos == 0) "Photographier le houppier" else "Photographier une autre vue",
                enabled = a.nbPhotos < regime.max,
                principal = a.nbPhotos < regime.min,
            ) { c.nouvelleVue(); photographie = true }
        }
        AVerifier(c.avertissementsArbre() + etat.avertissements)
        Erreur(etat.erreur)
        GrosBouton(if (p.arbres.any { it.rang == a.rang }) "Enregistrer la correction" else "Enregistrer l'arbre", enabled = a.complet && (!p.estNotee || a.rouvert)) { vm.enArriere { c.enregistrerArbre() } }
        }

        if (etat.abandonDemande != null) QuestionAbandon(
            continuer = { vm.enArriere { c.continuerArbre() } },
            abandonner = { vm.enArriere { c.confirmerAbandon() } },
        )
        if (p.arbres.isNotEmpty()) {
            Text("Déjà notés (touchez un arbre pour le corriger)", style = MaterialTheme.typography.titleMedium)
            for (n in p.arbresRetenus) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable { vm.enArriere { c.rouvrirArbre(n.rang) } },
                ) {
                    Text("${n.rang}", fontWeight = FontWeight.Bold, fontSize = 18.sp, modifier = Modifier.size(24.dp))
                    Box(
                        Modifier.size(36.dp).background(n.classe?.let(::couleurClasse) ?: MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(8.dp)),
                        contentAlignment = Alignment.Center,
                    ) { Text(n.classe?.name ?: "?", color = if (n.classe == null) MaterialTheme.colorScheme.onSurfaceVariant else Color.White, fontWeight = FontWeight.Bold) }
                    Column {
                        Text("${n.essence} · MB ${n.mb} · ${n.second}" + if (n.rang in p.rangsCorriges) " · en double" else "")
                        if (n.photos.size < regime.min) AVerifierEtiquette("photo manquante")
                    }
                }
            }
        }
        if (!p.estNotee && p.arbres.isNotEmpty() && formulaire) {
            GrosBouton("Clore la placette", principal = p.complete) { vm.enArriere { c.cloturerPlacette(plotId) } }
        }
    }
}

// --- 7. Rendu ---------------------------------------------------------------------------------------------------

@Composable
private fun EcranRendu(vm: TourneeViewModel, etat: EtatTournee) {
    val t = etat.tournee ?: return
    val c = vm.controleur
    val contexte = LocalContext.current
    val r = etat.rendu
    val lancer = { vm.enArriere { c.rendre() } }
    // Avant Android 10, écrire dans Documents demande l'autorisation de stockage.
    val demande = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { lancer() }
    val rendre = {
        val besoin = Build.VERSION.SDK_INT < Build.VERSION_CODES.Q &&
            ContextCompat.checkSelfPermission(contexte, Manifest.permission.WRITE_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED
        if (besoin) demande.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE) else lancer()
    }
    Page(
        titre = when {
            r == null -> "Rendre ${t.code}"
            r.refuse -> "Rendu refusé"
            else -> "Rendu écrit"
        },
        question = when {
            r == null -> "${t.nbNotees} sur ${t.placettes.size} placettes notées"
            r.refuse -> "Rien n'est écrit. Corrigez, puis rendez de nouveau."
            else -> "Dans Documents/Ramulus/"
        },
        pied = pied(t, etat.operateur),
        retour = { vm.enArriere { c.retour() } },
    ) {
        Erreur(etat.erreur)
        if (r == null) {
            if (t.nbNotees < t.placettes.size) AVerifier(listOf("Des placettes ne sont pas notées : vous pouvez rendre quand même."))
            GrosBouton("Rendre le .zip") { rendre() }
        } else {
            if (r.nomZip != null) Text(r.nomZip, fontSize = 26.sp, fontWeight = FontWeight.Bold)
            if (r.refuse) {
                for (m in r.motifs) Text(m, color = MaterialTheme.colorScheme.error, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
            } else if (r.motifs.isNotEmpty()) {
                Text("À vérifier avant l'import", style = MaterialTheme.typography.titleMedium)
                AVerifier(r.motifs)
            }
            for (m in r.messages) Text(m, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            GrosBouton(if (r.refuse) "Rendre de nouveau" else "Retour aux placettes", principal = !r.refuse) {
                if (r.refuse) rendre() else vm.enArriere { c.retour() }
            }
        }
    }
}

private fun un(v: Double) = String.format(Locale.FRANCE, "%.1f", v)

/** Mission 024 : deux grands boutons ; « Continuer » est le choix mis en avant, et celui du retour arrière. */
@Composable
private fun QuestionAbandon(continuer: () -> Unit, abandonner: () -> Unit) {
    AlertDialog(
        onDismissRequest = continuer,
        title = { Text("Abandonner l'arbre en cours et ses photos ?") },
        confirmButton = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(onClick = continuer, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) {
                    Text("Continuer cet arbre", fontSize = 18.sp)
                }
                OutlinedButton(onClick = abandonner, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) {
                    Text("Abandonner", fontSize = 18.sp)
                }
            }
        },
    )
}
