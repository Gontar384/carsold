#!/bin/bash
set -e

if [ "$(id -u)" -ne 0 ] || [ -z "$1" ]; then
  echo "Usage (as root): ./setup_vps.sh <letsencrypt-email>"
  exit 1
fi

ACME_EMAIL="$1"
DEPLOY_USER="deploy"
PROXY_DIR="/home/$DEPLOY_USER/proxy"

export DEBIAN_FRONTEND=noninteractive
export NEEDRESTART_MODE=a

echo "=== Creating user '$DEPLOY_USER' ==="
id "$DEPLOY_USER" &>/dev/null || adduser --disabled-password --gecos "" "$DEPLOY_USER"
mkdir -p /home/$DEPLOY_USER/.ssh
cp /root/.ssh/authorized_keys /home/$DEPLOY_USER/.ssh/authorized_keys
chown -R $DEPLOY_USER:$DEPLOY_USER /home/$DEPLOY_USER/.ssh
chmod 700 /home/$DEPLOY_USER/.ssh
chmod 600 /home/$DEPLOY_USER/.ssh/authorized_keys

if ! grep -qE '^(ssh|ecdsa|sk-)' /home/$DEPLOY_USER/.ssh/authorized_keys; then
  echo "No public key in authorized_keys - aborting before disabling password login."
  exit 1
fi

echo "=== Hardening SSH ==="
apt update
apt install -y fail2ban unattended-upgrades python3-systemd ca-certificates curl gnupg

cat > /etc/ssh/sshd_config.d/00-hardening.conf <<'EOF'
PasswordAuthentication no
KbdInteractiveAuthentication no
PermitEmptyPasswords no
PermitRootLogin prohibit-password
EOF
sshd -t
systemctl restart ssh

cat > /etc/fail2ban/jail.local <<'EOF'
[DEFAULT]
backend = systemd

[sshd]
enabled = true
maxretry = 5
bantime = 1h
findtime = 10m
EOF
systemctl enable fail2ban
systemctl restart fail2ban

cat > /etc/apt/apt.conf.d/20auto-upgrades <<'EOF'
APT::Periodic::Update-Package-Lists "1";
APT::Periodic::Unattended-Upgrade "1";
EOF

echo "=== Swap ==="
if [ ! -f /swapfile ]; then
  fallocate -l 2G /swapfile
  chmod 600 /swapfile
  mkswap /swapfile
  swapon /swapfile
  echo '/swapfile none swap sw 0 0' >> /etc/fstab
fi

echo "=== Installing Docker ==="
install -m 0755 -d /etc/apt/keyrings
curl -fsSL https://download.docker.com/linux/ubuntu/gpg | gpg --dearmor --yes -o /etc/apt/keyrings/docker.gpg
echo "deb [arch=$(dpkg --print-architecture) signed-by=/etc/apt/keyrings/docker.gpg] https://download.docker.com/linux/ubuntu $(. /etc/os-release && echo "$VERSION_CODENAME") stable" \
  > /etc/apt/sources.list.d/docker.list
apt update
apt install -y docker-ce docker-ce-cli containerd.io docker-buildx-plugin docker-compose-plugin
usermod -aG docker $DEPLOY_USER

echo "=== Reverse proxy ==="
docker network inspect proxy &>/dev/null || docker network create proxy
mkdir -p $PROXY_DIR

echo "client_max_body_size 1000m;" > $PROXY_DIR/client_max_body_size.conf
echo "ACME_EMAIL=$ACME_EMAIL" > $PROXY_DIR/.env

cat > $PROXY_DIR/docker-compose.yml <<'EOF'
x-logging: &logging
  driver: json-file
  options:
    max-size: "10m"
    max-file: "3"

services:
  nginx-proxy:
    image: nginxproxy/nginx-proxy:latest
    container_name: nginx-proxy
    restart: unless-stopped
    logging: *logging
    ports:
      - "80:80"
      - "443:443"
    volumes:
      - ./data/vhost.d:/etc/nginx/vhost.d
      - ./data/html:/usr/share/nginx/html
      - ./data/certs:/etc/nginx/certs
      - /var/run/docker.sock:/tmp/docker.sock:ro
      - ./client_max_body_size.conf:/etc/nginx/conf.d/client_max_body_size.conf:ro
    networks:
      - proxy

  acme-companion:
    image: nginxproxy/acme-companion:latest
    container_name: acme-companion
    restart: unless-stopped
    logging: *logging
    environment:
      DEFAULT_EMAIL: ${ACME_EMAIL}
      NGINX_PROXY_CONTAINER: nginx-proxy
    volumes:
      - ./data/vhost.d:/etc/nginx/vhost.d
      - ./data/html:/usr/share/nginx/html
      - ./data/certs:/etc/nginx/certs
      - ./data/acme:/etc/acme.sh
      - /var/run/docker.sock:/var/run/docker.sock:ro
    depends_on:
      - nginx-proxy
    networks:
      - proxy

networks:
  proxy:
    external: true
EOF

chown -R $DEPLOY_USER:$DEPLOY_USER $PROXY_DIR
docker compose -f $PROXY_DIR/docker-compose.yml up -d

echo "=== Done ==="
docker --version
docker compose version
docker ps
