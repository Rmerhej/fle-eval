#!/usr/bin/env bash
# Script de déploiement exécuté sur le serveur, dans /opt/fle-eval.
# Appelé uniquement via la commande forcée de la clé SSH de déploiement (authorized_keys) :
#   - la version (SHA du commit) arrive dans SSH_ORIGINAL_COMMAND ;
#   - l'identifiant et le jeton ghcr.io (lecture seule, éphémère) arrivent sur l'entrée standard.
# Utilisable aussi à la main :  ./deploy.sh <sha>   (ou ./deploy.sh rollback)
set -euo pipefail

DIR=/opt/fle-eval
cd "$DIR"
LOG="$DIR/deploy.log"
exec > >(tee -a "$LOG") 2>&1

TAG="${SSH_ORIGINAL_COMMAND:-${1:-}}"
PREV_FILE="$DIR/.version-precedente"
CUR_FILE="$DIR/.version-courante"

if [[ "$TAG" == "rollback" ]]; then
  TAG="$(cat "$PREV_FILE")"
elif [[ ! "$TAG" =~ ^[0-9a-f]{7,40}$ ]]; then
  echo "Version refusée : « $TAG » (SHA de commit attendu)"; exit 2
fi

echo "=== $(date -Is) déploiement de $TAG"

# Connexion temporaire à ghcr.io si un jeton est fourni (configuration Docker jetable)
export DOCKER_CONFIG
DOCKER_CONFIG="$(mktemp -d)"
trap 'rm -rf "$DOCKER_CONFIG"' EXIT
if [[ ! -t 0 ]] && read -r GH_USER && read -r GH_TOKEN; then
  printf '%s' "$GH_TOKEN" | docker login ghcr.io -u "$GH_USER" --password-stdin >/dev/null
fi

ANCIENNE="$(cat "$CUR_FILE" 2>/dev/null || echo latest)"

IMAGE_TAG="$TAG" docker compose pull evaluations
IMAGE_TAG="$TAG" docker compose up -d --remove-orphans

PORT="$(grep -E '^APP_PORT=' .env | cut -d= -f2 || true)"; PORT="${PORT:-8082}"
for i in $(seq 1 30); do
  if curl -fsS "http://127.0.0.1:$PORT/actuator/health" | grep -q '"UP"'; then
    echo "$ANCIENNE" > "$PREV_FILE"
    echo "$TAG" > "$CUR_FILE"
    echo "OK : $TAG en ligne"
    docker image prune -f >/dev/null
    exit 0
  fi
  sleep 5
done

echo "ÉCHEC : l'application ne répond pas, retour à $ANCIENNE"
docker compose logs --tail=80 evaluations || true
IMAGE_TAG="$ANCIENNE" docker compose up -d
exit 1
