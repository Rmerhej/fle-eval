#!/usr/bin/env bash
# Inventaire du serveur, en LECTURE SEULE : ne modifie, n'arrête et ne supprime rien.
# Usage :  bash inventaire.sh > inventaire.txt 2>&1   puis envoyer inventaire.txt
s() { echo; echo "===== $*"; eval "$@" 2>&1 || true; }
s "hostnamectl | grep -E 'Operating|Kernel|Hostname'"
s "df -h / ; free -h"
s "docker --version; docker compose version"
s "docker ps -a --format 'table {{.Names}}\t{{.Image}}\t{{.Ports}}\t{{.Status}}'"
s "docker compose ls"
s "docker volume ls"
s "sudo ss -tlnp"
s "systemctl list-units --type=service --state=running --no-pager | grep -Ei 'nginx|caddy|apache|httpd|traefik|lulu|java|docker|mysql|maria|tailscale|wireguard'"
s "ls -la /etc/nginx/sites-enabled/ /etc/nginx/conf.d/"
s "sudo nginx -T 2>/dev/null | grep -E '^# configuration file|server_name|listen|proxy_pass|root '"
s "cat /etc/caddy/Caddyfile"
s "sudo ls /etc/letsencrypt/live/"
s "sudo certbot certificates"
s "sudo ufw status verbose"
s "sudo sshd -T | grep -E '^(port|permitrootlogin|passwordauthentication|pubkeyauthentication|kbdinteractiveauthentication) '"
s "ls -la /opt /srv ~ "
s "sudo find / -maxdepth 4 -iname '*lulu*' -not -path '/proc/*' 2>/dev/null | head -50"
s "crontab -l; sudo ls /etc/cron.d"
s "ip -brief addr"
