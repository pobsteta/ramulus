#!/bin/sh
# Calcul complet de la mission 408, reprenable : apprentissage puis mesure.
set -e
cd "$(dirname "$0")"
PY="$HOME/dev/donnees-ramulus/venv-408/bin/python"
"$PY" wsl_modele.py
"$PY" wsl_mesure.py
