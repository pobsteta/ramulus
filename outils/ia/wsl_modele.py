"""Mission 408 : apprendre à voir sur les photos suisses, puis sortir vecteurs et modèle LiteRT.

    ~/dev/donnees-ramulus/venv-408/bin/python outils/ia/wsl_modele.py [--echantillon N]

Étapes, chacune reprise où elle s'est arrêtée : images réduites, apprentissage (un point de reprise par époque),
prédictions du contrôle, vecteurs DSF avant (a) et après (b) ajustement, export LiteRT. Tout sous wsl-408/, hors
dépôt. Réglages fixés avant la mesure : le contrôle suisse ne sert à aucun choix (ni époques, ni arrêt).
"""
from __future__ import annotations

import csv
import json
import os
import sys
import time

import numpy as np

from sources import DSF, MODELES, PHOTOS
from vecteurs import TAILLE, fiches_a_trace_incruste, pretraiter
from wsl import SORTIE, chemins_images, decouper, deja_vues, lire_tout

os.environ.setdefault("KERAS_HOME", str(MODELES / "keras"))
EPOQUES_TETE, EPOQUES_FINES = 3, 12
COUCHES_AJUSTEES = 60        # dernières couches de l'extracteur ajustées ; les normalisations restent gelées
LOT, COEURS, GRAINE = 32, 4, 408


def reduire(chemins: list) -> np.ndarray:
    from PIL import Image
    out = np.empty((len(chemins), TAILLE, TAILLE, 3), dtype=np.uint8)
    for i, c in enumerate(chemins):
        with Image.open(c) as im:
            out[i] = np.asarray(im.convert("RGB").resize((TAILLE, TAILLE), Image.Resampling.BILINEAR))
    return out


def images_suisses(photos) -> np.ndarray:
    """Images réduites une fois, gardées sur disque avec la liste des noms qui les a produites."""
    f, liste = SORTIE / "images.npy", SORTIE / "images.json"
    noms = [p.nom for p in photos]
    if f.exists() and liste.exists() and json.loads(liste.read_text()) == noms:
        return np.load(f)
    chemins = chemins_images()
    x = reduire([chemins[n] for n in noms])
    np.save(f, x)
    liste.write_text(json.dumps(noms))
    return x


def construire():
    import keras
    base = keras.applications.MobileNetV3Large(input_shape=(TAILLE, TAILLE, 3), include_top=False,
                                                weights="imagenet", pooling="avg")
    entree = keras.Input((TAILLE, TAILLE, 3))
    vec = base(entree, training=False)          # normalisations en mode inférence, même à l'ajustement
    perte = keras.layers.Dense(1, name="perte")(keras.layers.Dropout(0.3)(vec))
    return base, keras.Model(entree, [vec, perte])


def augmenter(x, y):
    import tensorflow as tf
    x = tf.cast(x, tf.float32)
    x = tf.image.random_flip_left_right(x)
    x = tf.image.random_brightness(x, 30.0)
    x = tf.image.random_contrast(x, 0.8, 1.2)
    x = tf.image.resize_with_crop_or_pad(x, TAILLE + 16, TAILLE + 16)
    x = tf.image.random_crop(x, (TAILLE, TAILLE, 3))
    return tf.clip_by_value(x, 0.0, 255.0), y


def apprendre(x: np.ndarray, y: np.ndarray) -> None:
    import keras
    import tensorflow as tf
    base, modele = construire()
    poids, etat = SORTIE / "modele.weights.h5", SORTIE / "etat.json"
    fait = json.loads(etat.read_text())["epoques"] if etat.exists() else 0
    if fait:
        modele.load_weights(poids)
    for epoque in range(fait, EPOQUES_TETE + EPOQUES_FINES):
        fine = epoque >= EPOQUES_TETE
        base.trainable = fine
        if fine:
            for c in base.layers[:-COUCHES_AJUSTEES]:
                c.trainable = False
            for c in base.layers:
                if isinstance(c, keras.layers.BatchNormalization):
                    c.trainable = False
        # sortie 1 (vecteur) sans perte ; sortie 2 : perte de feuillage / 100
        # Optimiseur neuf à chaque époque (compile dans la boucle) : ses moments AdamW repartent de zéro, avec ou
        # sans coupure ; le point de reprise ne garde que les poids. C'est ce qui a produit le modèle mesuré.
        modele.compile(optimizer=keras.optimizers.AdamW(1e-4 if fine else 1e-3, weight_decay=1e-4),
                       loss=[None, keras.losses.Huber(delta=0.1)])
        keras.utils.set_random_seed(GRAINE + epoque)
        jeu = (tf.data.Dataset.from_tensor_slices((x, y)).shuffle(len(y), seed=GRAINE + epoque)
               .map(augmenter, num_parallel_calls=COEURS).map(lambda a, b: (a, (b, b))).batch(LOT))
        t = time.time()
        h = modele.fit(jeu, epochs=1, verbose=0)
        modele.save_weights(SORTIE / "tmp.weights.h5")
        (SORTIE / "tmp.weights.h5").replace(poids)
        etat.write_text(json.dumps({"epoques": epoque + 1}))
        print(f"époque {epoque + 1}/{EPOQUES_TETE + EPOQUES_FINES} : perte {h.history['loss'][0]:.4f}, "
              f"{time.time() - t:.0f} s", flush=True)


def vecteurs_dsf() -> tuple[list[str], np.ndarray]:
    """Images DSF avec le prétraitement de la 026 (rotation, masquage des tracés incrustés), en 0..255."""
    with open(DSF / "manifeste.csv", encoding="utf-8") as f:
        man = list(csv.DictReader(f))
    incruste = fiches_a_trace_incruste(man)
    x = [pretraiter(PHOTOS / l["fichier"], int(l["rotation"]), l["pdf_source"] in incruste)[0][0] * 255.0
         for l in man]
    return [l["id"] for l in man], np.stack(x)


def inferer(modele, x: np.ndarray) -> tuple[np.ndarray, np.ndarray]:
    v, p = modele.predict(x.astype(np.float32), batch_size=LOT, verbose=0)
    return v, p[:, 0] * 100.0


def exporter(modele, x: np.ndarray, attendu: np.ndarray) -> None:
    import tensorflow as tf
    from ai_edge_litert.interpreter import Interpreter
    dossier = SORTIE / "export-keras"
    modele.export(dossier, format="tf_saved_model", verbose=False,
                  input_signature=[tf.TensorSpec((1, TAILLE, TAILLE, 3), tf.float32)])
    octets = tf.lite.TFLiteConverter.from_saved_model(str(dossier)).convert()
    cible = SORTIE / "houppier.tflite"
    cible.write_bytes(octets)
    it = Interpreter(model_path=str(cible))
    it.allocate_tensors()
    it.set_tensor(it.get_input_details()[0]["index"], x[:1].astype(np.float32))
    it.invoke()
    perte = [it.get_tensor(s["index"]) for s in it.get_output_details() if it.get_tensor(s["index"]).size == 1]
    ecart = abs(float(perte[0].ravel()[0]) * 100.0 - float(attendu[0]))
    print(f"LiteRT : {len(octets) / 1e6:.1f} Mo, écart avec Keras {ecart:.3f} point de perte", flush=True)


def main(echantillon: int = 0) -> None:
    import keras
    import tensorflow as tf
    global SORTIE, EPOQUES_TETE, EPOQUES_FINES
    tf.config.threading.set_intra_op_parallelism_threads(COEURS)
    if echantillon:
        SORTIE = SORTIE / "echantillon"
        EPOQUES_TETE, EPOQUES_FINES = 1, 2
    SORTIE.mkdir(parents=True, exist_ok=True)
    keras.utils.set_random_seed(GRAINE)
    photos = lire_tout()
    if echantillon:
        photos = photos[:: max(1, len(photos) // echantillon)]
    app, ctl = decouper(photos)
    t = time.time()
    x = images_suisses(app + ctl)
    print(f"{len(app)} photos d'apprentissage, {len(ctl)} de contrôle ; images en {time.time() - t:.0f} s", flush=True)
    ids, dsf = vecteurs_dsf()
    if not (SORTIE / "dsf-gele.npz").exists():
        v, _ = inferer(construire()[1], dsf)
        np.savez(SORTIE / "dsf-gele.npz", ids=np.array(ids), vecteurs=v)
    apprendre(x[:len(app)], np.array([p.perte / 100.0 for p in app], dtype=np.float32))
    _, modele = construire()
    modele.load_weights(SORTIE / "modele.weights.h5")
    _, pred = inferer(modele, x[len(app):])
    np.savez(SORTIE / "controle.npz", pred=pred, vrai=np.array([p.perte for p in ctl]),
             essence=np.array([p.essence for p in ctl]), lot=np.array([p.lot for p in ctl]),
             groupe=np.array([p.groupe for p in ctl]), essence_app=np.array([p.essence for p in app]),
             vrai_app=np.array([p.perte for p in app]), vu=np.array(deja_vues(x[:len(app)], x[len(app):])))
    v, p = inferer(modele, dsf)
    np.savez(SORTIE / "dsf-ajuste.npz", ids=np.array(ids), vecteurs=v, perte=p)
    exporter(modele, dsf, p)
    print("fini", flush=True)


if __name__ == "__main__":
    main(int(sys.argv[2]) if sys.argv[1:2] == ["--echantillon"] else 0)
