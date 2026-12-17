# Sécurité GitHub, CI/CD et déploiement

Ce guide se suit dans l'ordre. Les étapes 1 et 2 se font tout de suite ; les étapes 4 à 6 attendent
l'inventaire du serveur (étape 3), pour ne rien casser de ce qui tourne déjà (lulu-app).

## Vue d'ensemble

```
PC (clé SSH) ──git push──▶ GitHub ──PR──▶ Tests (mvn verify + build Docker)
                                   └─merge sur main──▶ Tests ▶ Image ghcr.io/rmerhej/fle-eval:<sha>
                                                               ▶ Déploiement (si DEPLOY_ENABLED=true)
                                                                   │ SSH, clé dédiée, commande forcée
                                                                   ▼
                                     Serveur : /opt/fle-eval/deploy.sh <sha>
                                       docker compose pull + up -d, contrôle /actuator/health,
                                       retour automatique à la version précédente en cas d'échec
```

Le serveur ne compile rien et ne détient aucun jeton GitHub permanent : à chaque déploiement, GitHub
lui passe un jeton en lecture seule valable quelques minutes. La clé SSH de déploiement ne peut lancer
que `deploy.sh` (pas de shell).

---

## 1. Sécuriser le compte et le poste (sur votre PC)

### 1.1 Double authentification GitHub
GitHub → photo de profil → **Settings → Password and authentication** : activer la 2FA
(application d'authentification ou, mieux, une **passkey**). Garder les codes de récupération en lieu sûr.

### 1.2 Clé SSH pour pousser le code
Dans **PowerShell** (Windows 10/11 ont OpenSSH) ou dans WSL/Git Bash :

```powershell
ssh-keygen -t ed25519 -C "pc-roland-github"
# Entrée pour l'emplacement par défaut, puis une phrase de passe (recommandé)
Get-Content $env:USERPROFILE\.ssh\id_ed25519.pub     # (WSL : cat ~/.ssh/id_ed25519.pub)
```

Copier la ligne affichée (`ssh-ed25519 AAAA… pc-roland-github`) dans GitHub →
**Settings → SSH and GPG keys → New SSH key** (type *Authentication key*). Puis :

```powershell
ssh -T git@github.com            # répondre « yes » ; attendu : « Hi Rmerhej! … »
cd <dossier fle-eval>
git remote set-url origin git@github.com:Rmerhej/fle-eval.git
git remote -v
```

Pour ne pas retaper la phrase de passe sous Windows (PowerShell administrateur) :
```powershell
Get-Service ssh-agent | Set-Service -StartupType Automatic; Start-Service ssh-agent
ssh-add $env:USERPROFILE\.ssh\id_ed25519
```

Facultatif : la même clé peut **signer les commits** (badge « Verified ») — ajouter la clé une seconde
fois avec le type *Signing key*, puis `git config --global gpg.format ssh`,
`git config --global user.signingkey ~/.ssh/id_ed25519.pub`, `git config --global commit.gpgsign true`.

Si d'anciens *Personal access tokens* traînent (Settings → Developer settings), supprimer ceux qui ne servent plus.

## 2. Protéger le dépôt (sur github.com, dépôt fle-eval)

### 2.1 Règle sur la branche main
**Settings → Rules → Rulesets → New branch ruleset** :
- Nom : `main` ; *Enforcement status* : **Active** ; *Target branches* : **Include default branch**.
- Cocher : **Restrict deletions**, **Block force pushes**, **Require a pull request before merging**
  (*Required approvals* : 0, puisque vous êtes seul), **Require status checks to pass** → ajouter `Tests`
  (le nom apparaît après le premier passage du workflow).
- *Bypass list* : vide (ou vous-même en « pull requests only » si besoin de dépanner).

Résultat : plus rien n'arrive sur main sans PR dont les tests sont verts.

### 2.2 Sécurité du code
**Settings → Advanced Security** (ou *Code security*) : activer
**Dependabot alerts**, **Dependabot security updates**, **Secret scanning** + **Push protection**
(bloque un push contenant un mot de passe ou une clé), et **CodeQL → Default setup**.
Le fichier `.github/dependabot.yml` propose en plus chaque semaine des PR de mise à jour
(Maven, image Docker, actions GitHub).

### 2.3 Actions
**Settings → Actions → General** : *Workflow permissions* = **Read repository contents** (le workflow
demande lui-même les droits dont il a besoin, job par job).

## 3. Inventaire du serveur (lecture seule)

Avant de toucher au serveur, on regarde ce qui y tourne. Le script `deploy/inventaire.sh` **ne modifie
rien** (il liste conteneurs, ports, proxy, certificats, pare-feu, réglages SSH) :

```bash
ssh ubuntu@fle-presence
curl -fsSL https://raw.githubusercontent.com/Rmerhej/fle-eval/main/deploy/inventaire.sh -o inventaire.sh   # si dépôt public
# sinon : copier le fichier depuis le PC :  scp deploy/inventaire.sh ubuntu@fle-presence:
bash inventaire.sh > inventaire.txt 2>&1
```
Puis récupérer `inventaire.txt` (`scp ubuntu@fle-presence:inventaire.txt .`) et l'envoyer dans le fil.

Questions à trancher avec l'inventaire :
- « À la place de lulu-app » : fle-eval reprend **le même domaine** (lulu-app arrêtée ensuite) ou
  s'installe **à côté** sur un autre sous-domaine ?
- Le port SSH du serveur est-il joignable depuis Internet ? Sinon (accès par VPN/Tailscale), le
  déploiement passera par un *runner* GitHub installé sur le serveur au lieu de SSH.

## 4. Préparer le serveur (après accord sur l'inventaire)

```bash
# Utilisateur dédié au déploiement, membre du groupe docker
sudo adduser --disabled-password --gecos "" deploy
sudo usermod -aG docker deploy
sudo mkdir -p /opt/fle-eval && sudo chown deploy:deploy /opt/fle-eval

# Fichiers (copiés depuis le dépôt)
sudo -u deploy cp compose.prod.yml /opt/fle-eval/compose.yml
sudo -u deploy cp deploy.sh /opt/fle-eval/deploy.sh && sudo chmod 750 /opt/fle-eval/deploy.sh
sudo -u deploy cp .env.example /opt/fle-eval/.env && sudo chmod 600 /opt/fle-eval/.env
sudo -u deploy nano /opt/fle-eval/.env     # mots de passe forts (openssl rand -base64 24), APP_DEMO=false,
                                           # APP_PORT=8082 (8081 est pris par plansecu)
```

Clé de déploiement (générée **sur votre PC**, sans phrase de passe, servant uniquement au déploiement) :
```powershell
ssh-keygen -t ed25519 -N '""' -C "github-actions-deploy-fle-eval" -f fle-eval-deploy
```
Sur le serveur, ajouter la clé publique **avec la commande forcée** (une seule ligne) :
```bash
sudo -u deploy mkdir -p -m 700 /home/deploy/.ssh
echo 'command="/opt/fle-eval/deploy.sh",no-port-forwarding,no-X11-forwarding,no-agent-forwarding,no-pty ssh-ed25519 AAAA…contenu de fle-eval-deploy.pub…' \
  | sudo -u deploy tee -a /home/deploy/.ssh/authorized_keys
sudo chmod 600 /home/deploy/.ssh/authorized_keys
```
Empreinte du serveur (à exécuter sur le PC) : `ssh-keyscan -t ed25519 fle-presence` → à mettre dans `DEPLOY_KNOWN_HOSTS`
(vérifier qu'elle correspond à `ssh-keygen -lf /etc/ssh/ssh_host_ed25519_key.pub` sur le serveur).

Durcissement SSH conseillé (si ce n'est pas déjà le cas d'après l'inventaire), **en gardant une session
ouverte pendant le test** : `PasswordAuthentication no`, `PermitRootLogin no` dans
`/etc/ssh/sshd_config.d/90-durcissement.conf`, puis `sudo sshd -t && sudo systemctl reload ssh`.

## 5. Brancher GitHub sur le serveur

Dépôt → **Settings → Environments → New environment** `production` (facultatif : *Required reviewers* =
vous, pour valider chaque mise en production d'un clic). Dans cet environnement, **secrets** :

| Secret | Valeur |
|---|---|
| `DEPLOY_HOST` | nom ou IP publique du serveur |
| `DEPLOY_USER` | `deploy` |
| `DEPLOY_PORT` | port SSH (si différent de 22) |
| `DEPLOY_SSH_KEY` | contenu **privé** de `fle-eval-deploy` |
| `DEPLOY_KNOWN_HOSTS` | ligne obtenue par `ssh-keyscan` |

Puis **Settings → Secrets and variables → Actions → Variables** : `DEPLOY_ENABLED` = `true`.
Supprimer ensuite le fichier `fle-eval-deploy` (privé) du PC.

Premier déploiement : relancer le workflow *CI/CD* sur main (**Actions → CI/CD → Run workflow**), ou
fusionner une PR. Sur le serveur, `tail /opt/fle-eval/deploy.log` montre l'historique.
Retour arrière manuel : `sudo -u deploy /opt/fle-eval/deploy.sh rollback`.

Si le dépôt est privé, l'image ghcr.io l'est aussi : rien à changer, le jeton éphémère suffit.

## 6. Mise en ligne derrière le Caddy existant

Le serveur a déjà un Caddy (projet `~/fle-presence`, ports 80/443, certificats automatiques). Le conteneur
`fle-eval-app` rejoint son réseau `fle-presence_default` (voir `compose.prod.yml`), comme plansecu.

1. Faire pointer le domaine choisi (ex. sous-domaine DuckDNS) vers `141.253.100.80`.
2. Ajouter au Caddyfile de fle-presence (sauvegarder le fichier avant) :
   ```
   <domaine-fle-eval> {
       encode zstd gzip
       reverse_proxy fle-eval-app:8080
   }
   ```
3. Recharger Caddy sans coupure : `docker exec fle-presence-caddy-1 caddy reload --config /etc/caddy/Caddyfile`
   (vérifier le chemin avec `docker inspect fle-presence-caddy-1 --format '{{json .Mounts}}'`).
4. Reporter la modification dans le dépôt fle-presence pour qu'un redéploiement ne l'efface pas.

Les restes de lulu-app (dossier, volume `lulu_lulu-mysql-data`) ne sont supprimés qu'avec votre accord ;
ses sauvegardes `~/lulu-sauvegardes` sont conservées.

Sauvegardes fle-eval à programmer (cron de l'utilisateur deploy) :
```bash
cd /opt/fle-eval && docker compose exec -T db sh -c 'mysqldump -u root -p"$MYSQL_ROOT_PASSWORD" evaluations' \
  | gzip > ~/sauvegardes/evaluations-$(date +%F).sql.gz
```
