#!/usr/bin/env bash
# Install or update the SPL registration site.   Usage:  sudo bash install.sh spl.yourdomain.in
# Runs beside other sites on the same server and leaves them alone. Running it again updates the pages and keeps all data.
set -euo pipefail
[ "$(id -u)" = 0 ] || { echo "Run with sudo:  sudo bash $0 spl.yourdomain.in"; exit 1; }
DOMAIN="${1:-}"
[[ "$DOMAIN" =~ ^[a-z0-9]([a-z0-9.-]*[a-z0-9])?\.[a-z]{2,}$ ]] || { echo "Usage: sudo bash $0 spl.yourdomain.in"; exit 1; }
SRC="$(cd "$(dirname "$0")" && pwd)"; NAME=spl-registration; APP=/opt/$NAME; DATA=/var/lib/$NAME; UNIT=/etc/systemd/system/$NAME.service
say() { printf '\n\033[1;33m==> %s\033[0m\n' "$*"; }
for f in server.js index.html admin.html; do [ -f "$SRC/$f" ] || { echo "Missing $f next to install.sh"; exit 1; }; done

NODE="$(command -v node || true)"
if [ -z "$NODE" ]; then say "Installing Node.js"; apt-get update -q && apt-get install -y nodejs; NODE="$(command -v node)"; fi
[ "$("$NODE" -p 'process.versions.node.split(".")[0]')" -ge 18 ] || { echo "Node.js 18 or newer is needed, and this server has $("$NODE" -v). It was not changed, because other sites may use it."; exit 1; }

say "Copying the site"
id spl >/dev/null 2>&1 || useradd -r -s /usr/sbin/nologin -d "$DATA" spl
mkdir -p "$APP" "$DATA" "$DATA-backups"
install -m 644 "$SRC/server.js" "$SRC/index.html" "$SRC/admin.html" "$APP/"
chown -R spl:spl "$DATA"; chmod 700 "$DATA" "$DATA-backups"

PORT="$(sed -n 's/^Environment=PORT=//p' "$UNIT" 2>/dev/null || true)"
if [ -z "$PORT" ]; then
  for P in 8870 8871 8872 8873 8874 8875 8876 8877; do ss -ltnH "( sport = :$P )" | grep -q . || { PORT=$P; break; }; done
fi
[ -n "$PORT" ] || { echo "No free port between 8870 and 8877."; exit 1; }

cat > "$UNIT" <<EOF
[Unit]
Description=SPL registration site
After=network-online.target
Wants=network-online.target

[Service]
User=spl
Group=spl
WorkingDirectory=$APP
Environment=PORT=$PORT
Environment=HOST=127.0.0.1
Environment=DATA_DIR=$DATA
EnvironmentFile=-/etc/spl-registration.env
ExecStart=$NODE server.js
Restart=always
RestartSec=3
NoNewPrivileges=yes
ProtectSystem=strict
ProtectHome=yes
ReadWritePaths=$DATA
PrivateTmp=yes
PrivateDevices=yes
CapabilityBoundingSet=
UMask=0077

[Install]
WantedBy=multi-user.target
EOF

# every night: one archive of all registrations and pictures, the last 14 kept
cat > /etc/systemd/system/$NAME-backup.service <<EOF
[Unit]
Description=Back up SPL registrations

[Service]
Type=oneshot
UMask=0077
ExecStart=/bin/sh -c 'tar -czf $DATA-backups/spl-\$\$(date +%%F-%%H%%M).tar.gz -C /var/lib $NAME && ls -1t $DATA-backups/spl-*.tar.gz | tail -n +15 | xargs -r rm --'
EOF
cat > /etc/systemd/system/$NAME-backup.timer <<EOF
[Unit]
Description=Nightly SPL registration backup

[Timer]
OnCalendar=*-*-* 03:10:00
Persistent=true

[Install]
WantedBy=timers.target
EOF

PASS=""
asspl() { runuser -u spl -- env DATA_DIR="$DATA" "$NODE" "$APP/server.js" "$1"; }
# printed at the very end, even if a later step stops the install
tell() { if [ -n "$PASS" ]; then printf '\nAdmin password (shown only now, save it):  %s\n' "$PASS"; else echo "Admin password: unchanged. For a new one:  sudo spl-new-password"; fi; }
trap tell EXIT
asspl has-password || PASS="$(asspl new-password)"
cat > /usr/local/bin/spl-new-password <<EOF
#!/bin/sh
# New admin password. The old one stops working and everyone is signed out.
[ "\$(id -u)" = 0 ] || { echo "Run with sudo"; exit 1; }
echo "New admin password: \$(runuser -u spl -- env DATA_DIR=$DATA $NODE $APP/server.js new-password)"
EOF
chmod 755 /usr/local/bin/spl-new-password

systemctl daemon-reload
systemctl enable $NAME $NAME-backup.timer >/dev/null 2>&1
systemctl restart $NAME; systemctl start $NAME-backup.timer
curl -fsS --max-time 5 --retry 8 --retry-connrefused --retry-delay 1 "http://127.0.0.1:$PORT/health" >/dev/null || { echo "The site didn't start. See:  sudo journalctl -u $NAME -n 40"; exit 1; }
echo "Running on this server (port $PORT, not open to the internet)."

say "Connecting $DOMAIN"
if systemctl is-active --quiet nginx; then
  SITE=/etc/nginx/sites-available/$NAME
  if grep -qs "server_name $DOMAIN;" "$SITE"; then echo "nginx already knows this site."
  else
    if grep -rqsE "server_name[^;]*[[:space:]]$DOMAIN[ ;]" /etc/nginx/sites-enabled /etc/nginx/conf.d; then echo "✗ Another site on this server already uses $DOMAIN. Choose another name."; exit 1; fi
    cat > "$SITE" <<EOF
server {
    listen 80;
    listen [::]:80;
    server_name $DOMAIN;
    client_max_body_size 14m;
    server_tokens off;
    location / {
        proxy_pass http://127.0.0.1:$PORT;
        proxy_set_header Host \$host;
        proxy_set_header X-Forwarded-For \$proxy_add_x_forwarded_for;
        proxy_read_timeout 180s;
    }
}
EOF
    ln -sf "$SITE" "/etc/nginx/sites-enabled/$NAME"
    if ! nginx -t 2>/dev/null; then rm -f "/etc/nginx/sites-enabled/$NAME"; echo "✗ nginx refused the new site, so it was removed. Your other sites are unchanged."; exit 1; fi
    systemctl reload nginx
  fi
  if ! grep -q 'listen.*443' "$SITE"; then
    command -v certbot >/dev/null || apt-get install -y certbot python3-certbot-nginx
    certbot --nginx -d "$DOMAIN" --redirect --non-interactive --agree-tos --register-unsafely-without-email || HTTPS_FAILED=1
  fi
else
  if ! systemctl is-active --quiet caddy; then
    if ss -ltnH '( sport = :80 or sport = :443 )' | grep -q .; then echo "✗ Another web server is using ports 80 and 443. Point $DOMAIN in it to 127.0.0.1:$PORT."; exit 1; fi
    command -v caddy >/dev/null || { apt-get update -q; apt-get install -y caddy; }
  fi
  C=/etc/caddy/Caddyfile; mkdir -p /etc/caddy; touch "$C"
  if grep -qE "(^|[[:space:],])${DOMAIN//./\\.} \{" "$C"; then echo "Caddy already knows this site."
  else
    cp "$C" "$C.before-spl"
    printf '\n%s {\n\trequest_body {\n\t\tmax_size 14MB\n\t}\n\treverse_proxy 127.0.0.1:%s\n}\n' "$DOMAIN" "$PORT" >> "$C"
    if ! caddy validate --adapter caddyfile --config "$C" >/dev/null 2>&1; then cp "$C.before-spl" "$C"; echo "✗ Caddy refused the new site, so it was removed. Your other sites are unchanged."; exit 1; fi
    systemctl enable caddy >/dev/null 2>&1 || true
    systemctl reload caddy 2>/dev/null || systemctl restart caddy
  fi
  if command -v ufw >/dev/null && ufw status | grep -q "Status: active"; then ufw allow 80/tcp >/dev/null; ufw allow 443/tcp >/dev/null; fi
fi

# sign-up codes, accounts and the 3 quiz questions come from Shastrarth on this same server
if [ -f "$SRC/shastrarth/connect.sh" ]; then say "Connecting Shastrarth"; bash "$SRC/shastrarth/connect.sh" || QUIZ_LATER=1; fi

OK=""; for _ in $(seq 1 "${SPL_WAIT:-15}"); do curl -fsS --max-time 5 "https://$DOMAIN/health" >/dev/null 2>&1 && { OK=1; break; }; sleep 2; done
if [ -n "$OK" ]; then
  say "Live"; echo "Registration page:  https://$DOMAIN"; echo "Admin page:         https://$DOMAIN/admin"
else
  echo "✗ https://$DOMAIN doesn't answer yet. Check that $DOMAIN points to this server's IP address, wait a few minutes, then run this command again."
fi
[ -z "${QUIZ_LATER:-}" ] || echo "The quiz questions are not connected yet (see above). Registration works without them."
[ -n "$OK" ] && [ -z "${HTTPS_FAILED:-}" ]
