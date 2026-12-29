# Évaluations FLE

Application web pour faire passer des évaluations en ligne à des apprenants adultes de français langue étrangère,
avec correction automatique et résultats enregistrés.

**Stack** : Java 21 · Spring Boot 4.2 (Web MVC, Security, Data JPA) · MySQL 8.4 · Thymeleaf · Bootstrap 5.3 (webjar, aucun CDN) · Docker / Docker Compose.

## Conception

### Rôles
- **Administrateur (formateur)** : crée les évaluations, les exercices et les questions, gère les comptes apprenants,
  consulte et exporte les résultats, corrige les productions écrites.
- **Apprenant** : voit les évaluations ouvertes pour lui, les passe, consulte sa note et la correction.

### Modèle de données
```
Utilisateur (identifiant, mot de passe BCrypt, prénom, nom, rôle, niveau CECRL, groupe, actif)
Evaluation  (titre, description, niveau, durée, passages autorisés, ouverture/fermeture, groupe,
             publiée, afficher la correction, tolérance accents)
 └─ Exercice (type, compétence, consigne, texte support, audio support, écoutes max, ordre)
     └─ Item  (énoncé, options, réponse attendue, audio, points, ordre)
Tentative   (apprenant, évaluation, début, fin, score, score max, hors délai, correction en attente)
 └─ Reponse  (item, valeur saisie, points, points max, correction, en attente, commentaire du formateur)
```

### Types d'exercices et correction automatique
| Type | Saisie par le formateur | Correction |
|---|---|---|
| Texte à trous | `Hier, je [suis allé\|suis allée] au marché.` | par trou, plusieurs réponses acceptées |
| Dictée audio | fichier audio + transcription | distance mot à mot (mot faux, manquant ou en trop = 1 erreur) ; note = points × (1 − erreurs / nb mots) ; détail des fautes |
| QCM | une option par ligne, `*` devant les bonnes | simple : tout ou rien ; multiple : bonnes − mauvaises cochées |
| Vrai / Faux | `vrai` ou `faux` | tout ou rien |
| Réponse courte | `sommes\|nous sommes` | réponses acceptées |
| Remettre dans l'ordre | la phrase correcte (mélangée à l'affichage) | phrase exacte |
| Association | gauche → droite | par paire |
| Image → écrire le nom | une image (png, jpg, webp, gif) + `une pomme\|la pomme` | réponses acceptées |
| Production écrite libre | le sujet | **manuelle** par le formateur (note + commentaire) |

Normalisation commune : majuscules, espaces, apostrophes typographiques (’ → '), ponctuation finale ignorées.
**Tolérance accents** (option par évaluation) : une réponse juste à un accent près vaut la moitié des points.

### Côté apprenant
- Chronomètre basé sur l'heure de début côté serveur (un rechargement ne remet pas le temps à zéro), envoi automatique à la fin ;
  les envois tardifs sont marqués « hors délai ».
- Réponses sauvegardées dans le navigateur au fil de la saisie (rechargement, coupure réseau).
- **Clavier d'accents** à l'écran (é è à ç œ « » …) pour les claviers non français.
- Limite du nombre d'écoutes des audios (dictée, compréhension orale).
- Résultat sur 20, détail **par compétence** (CO, CE, PE, grammaire, vocabulaire, orthographe) et correction détaillée
  (désactivable par évaluation).

### Côté formateur
- Création d'évaluations, aperçu « comme un apprenant », publication, duplication, ouverture/fermeture programmées,
  réservation à un groupe, nombre de passages.
- Comptes apprenants : créés par lot **sous un code** (`fle-7k3m`), sans nom ; la liste code ↔ personne reste hors de l'application.
  Mot de passe provisoire à changer à la première connexion ; compte bloqué 15 minutes après 10 erreurs.
- Fiche apprenant : remplacer le nom d'un ancien compte par un code, supprimer le compte avec toutes ses copies.
- Page publique « Mes données personnelles » (`/confidentialite`), à compléter dans `application.yml` (`app.confidentialite`).
- Résultats : tableau, moyenne, **taux de réussite par question** (repérer les points mal acquis), **export CSV** (Excel),
  copie détaillée de chaque apprenant, ajustement manuel de n'importe quelle note, suppression d'une tentative pour autoriser un nouveau passage.

## Lancer en local
```bash
cp .env.example .env        # puis modifier les mots de passe
docker compose up -d --build
# http://localhost:8080  (admin / valeur de ADMIN_MOT_DE_PASSE)
```
`APP_DEMO=true` crée un apprenant `apprenant / apprenant` et une évaluation d'exemple avec tous les types d'exercices.

Sans Docker : MySQL local, puis `mvn spring-boot:run` (variables `DB_URL`, `DB_USER`, `DB_PASSWORD`).
Tests : `mvn test` (H2 en mémoire).

## Déploiement sur le serveur Ubuntu
Déploiement automatique (GitHub Actions → ghcr.io → serveur) et sécurisation du dépôt :
voir [docs/SECURITE-ET-DEPLOIEMENT.md](docs/SECURITE-ET-DEPLOIEMENT.md).

Déploiement manuel (sans CI) :
```bash
git clone <dépôt> evaluations && cd evaluations
cp .env.example .env && nano .env     # mots de passe forts, APP_DEMO=false
docker compose up -d --build
```
Ensuite, placer un reverse proxy (Nginx ou Caddy) devant le port 8080 avec HTTPS (Let's Encrypt).
Données persistantes : volumes Docker `db-data` (MySQL) et `media` (audios). Sauvegarde conseillée :
`docker compose exec db mysqldump -u root -p evaluations > sauvegarde.sql` + copie du volume `media`.

## Pistes pour la suite
- Migrations de schéma avec Flyway (aujourd'hui `ddl-auto: update`).
- Banque d'exercices réutilisables entre évaluations, étiquetés par niveau et compétence.
- Production orale : enregistrement au micro dans le navigateur, écoute et notation par le formateur.
- Test de positionnement adaptatif (questions de plus en plus difficiles, niveau CECRL proposé à la fin).
- Images comme support (lecture de documents authentiques : affiches, tickets, horaires).
- Attestation / bulletin PDF par apprenant, suivi de progression dans le temps.
- Comptes partagés avec FFB (authentification unique) si les mêmes apprenants utilisent les deux applications.
- Mode « entraînement » (correction immédiate question par question, sans note enregistrée).

## Crédits
Illustrations des modèles en images (A1 vocabulaire, Restauration, Au magasin, Les transports, Eval-G-1) : [Twemoji](https://github.com/jdecked/twemoji), CC BY 4.0 (voir `src/main/resources/modeles/images/LICENCE.txt`).
