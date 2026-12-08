#!/usr/bin/env bash
set -euo pipefail

MADAGA_HOME="$(pwd)"
SPRING_PROFILES_ACTIVE="${SPRING_PROFILES_ACTIVE:-dev}"

# 僅建置 csp-portal-web 及其必要相依模組（只執行 1 次 Vite 建置，跳過獨立模組 csp-portal-web-ui）
mvn clean install -pl csp/csp-portal-web -am -DskipTests -DdependencyCheck.skip=true -Dproguard.skip=true

# 預設以 dev profile 啟動（啟用管理員限定 Swagger），可透過 SPRING_PROFILES_ACTIVE=prod 覆蓋
# 加上 -Dskip.npm 避免 spring-boot:run 重複執行 npm ci / vite build
cd csp/csp-portal-web
mvn spring-boot:run \
  -Dskip.npm \
  -Dspring-boot.run.profiles="$SPRING_PROFILES_ACTIVE" \
  -Dspring-boot.run.jvmArguments="-Dmadaga.home=$MADAGA_HOME" \
  -DdependencyCheck.skip=true \
  -Dproguard.skip=true \
  "$@"
