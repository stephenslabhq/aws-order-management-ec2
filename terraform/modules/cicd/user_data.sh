#!/bin/bash
set -Eeuo pipefail

exec > >(tee /var/log/cicd-bootstrap.log | logger -t cicd-bootstrap -s 2>/dev/console) 2>&1

echo "Starting CI/CD host bootstrap."

# Install the Docker Compose configuration supplied by Terraform.
mkdir -p /opt/cicd
chmod 700 /opt/cicd

echo "${COMPOSE_CONFIG_BASE64}" | base64 -d > /opt/cicd/docker-compose.yml
chmod 600 /opt/cicd/docker-compose.yml

# --------------------------------------------------
# 1. Install host dependencies
# --------------------------------------------------

dnf update -y

dnf install -y docker java-21-amazon-corretto fontconfig wget git jq unzip awscli-2 openssl

# --------------------------------------------------
# 2. Configure Docker
# --------------------------------------------------

systemctl enable --now docker

# Install Docker Compose plugin if not already present.
if ! docker compose version >/dev/null 2>&1; then
  mkdir -p /usr/local/lib/docker/cli-plugins

  COMPOSE_VERSION="v2.39.4"

  curl -fsSL \
    "https://github.com/docker/compose/releases/download/$${COMPOSE_VERSION}/docker-compose-linux-x86_64" \
    -o /usr/local/lib/docker/cli-plugins/docker-compose

  chmod +x /usr/local/lib/docker/cli-plugins/docker-compose
fi

# Jenkins requires Docker access for image builds.
usermod -aG docker jenkins 2>/dev/null || true

# --------------------------------------------------
# 3. Configure SonarQube host requirements
# --------------------------------------------------

cat > /etc/sysctl.d/99-sonarqube.conf <<'EOF'
vm.max_map_count=524288
fs.file-max=131072
EOF

sysctl --system

cat > /etc/security/limits.d/99-sonarqube.conf <<'EOF'
* soft nofile 131072
* hard nofile 131072
* soft nproc 8192
* hard nproc 8192
EOF

# --------------------------------------------------
# 4. Install Jenkins LTS
# --------------------------------------------------

wget -O /etc/yum.repos.d/jenkins.repo \
  https://pkg.jenkins.io/rpm-stable/jenkins.repo

rpm --import https://pkg.jenkins.io/rpm-stable/jenkins.io-2026.key

dnf install -y jenkins

# --------------------------------------------------
# 5. Install Trivy
# --------------------------------------------------

cat > /etc/yum.repos.d/trivy.repo <<'EOF'
[trivy]
name=Trivy repository
baseurl=https://aquasecurity.github.io/trivy-repo/rpm/releases/$releasever/$basearch/
enabled=1
gpgcheck=1
gpgkey=https://aquasecurity.github.io/trivy-repo/rpm/public.key
EOF

dnf install -y trivy

# --------------------------------------------------
# 6. Create CI/CD service configuration
# --------------------------------------------------

mkdir -p /opt/cicd
chmod 700 /opt/cicd

SONAR_DB_PASSWORD="$(openssl rand -hex 32)"

cat > /opt/cicd/.env <<EOF
SONAR_DB_PASSWORD=$${SONAR_DB_PASSWORD}
EOF

chmod 600 /opt/cicd/.env

# --------------------------------------------------
# 7. Configure Jenkins
# --------------------------------------------------

usermod -aG docker jenkins

systemctl daemon-reload
systemctl enable jenkins
systemctl restart jenkins

# --------------------------------------------------
# 8. Start supporting services
# --------------------------------------------------

cd /opt/cicd

docker compose up -d

# --------------------------------------------------
# 9. Verify initial service state
# --------------------------------------------------

docker compose ps

echo "CI/CD host bootstrap completed."