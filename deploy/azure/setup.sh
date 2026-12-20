#!/usr/bin/env bash
# One-off Azure set-up for the portfolio. Run it in Azure Cloud Shell (Bash):
#
#   curl -fsSL https://raw.githubusercontent.com/Buithienphuoc/my-portfolio/main/deploy/azure/setup.sh -o setup-portfolio.sh
#   bash setup-portfolio.sh
#
# The portfolio moves in next to the Service Scheduler (Keyloop-challenge-case-A): it reuses that
# project's resource group, Container Apps environment, container registry and PostgreSQL server,
# so it adds almost nothing to the bill. Run the Keyloop setup.sh first. This script adds:
#   - database "portfolio" on the existing PostgreSQL server
#   - portfolio-api  internal only, the Play backend (port 9000), 1 replica
#   - portfolio-web  public HTTPS, nginx serving the Angular site and forwarding /api to portfolio-api
#   - portfolio-ollama internal, the chatbot's model (Ollama on CPU), scales to zero
#   - a managed identity that GitHub Actions signs in as (OpenID Connect: no password stored)
#
# Ollama on CPU costs roughly 2 vCPU + 4 GiB while it runs, so it scales to zero when nobody chats.
# Keep it warm with OLLAMA_MIN_REPLICAS=1, or leave it out with WITH_OLLAMA=false (the assistant
# then answers with the best matching passages from the site).
#
# Each app gets its own https://<app>.<environment>.azurecontainerapps.io address: Container Apps
# routes by host name, so the apps never compete for a port. Safe to run again. Remove the portfolio
# (and nothing of the Service Scheduler) with:
#   for a in portfolio-web portfolio-api portfolio-ollama; do az containerapp delete -g rg-service-scheduler -n $a --yes; done
set -euo pipefail

RG="${RG:-rg-service-scheduler}"   # the Service Scheduler's resource group
CAE="${CAE:-scheduler-env}"        # its Container Apps environment
GITHUB_REPO="${GITHUB_REPO:-Buithienphuoc/my-portfolio}"
WITH_OLLAMA="${WITH_OLLAMA:-true}"
# 0 = scales to zero when nobody chats (cheap; the first question after a quiet spell waits for
# the model to load). 1 = always warm, about 2 vCPU + 4 GiB around the clock.
OLLAMA_MIN_REPLICAS="${OLLAMA_MIN_REPLICAS:-0}"
# Smaller than the local default (qwen2.5:3b) so CPU-only answers stay inside the timeout.
OLLAMA_CHAT_MODEL="${OLLAMA_CHAT_MODEL:-qwen2.5:1.5b}"
OLLAMA_EMBEDDING_MODEL="${OLLAMA_EMBEDDING_MODEL:-nomic-embed-text}"

STATE="$HOME/.portfolio-azure.env"
# shellcheck disable=SC1090
[ -f "$STATE" ] && source "$STATE"
APP_SECRET="${APP_SECRET:-$(openssl rand -hex 32)}"
ADMIN_TOKEN="${ADMIN_TOKEN:-$(openssl rand -hex 24)}"
printf 'APP_SECRET=%s\nADMIN_TOKEN=%s\n' "$APP_SECRET" "$ADMIN_TOKEN" > "$STATE"
chmod 600 "$STATE"

IDENTITY="portfolio-github"
PLACEHOLDER="mcr.microsoft.com/k8se/quickstart:latest"

step() { printf '\n\033[1;36m==> %s\033[0m\n' "$*"; }
exists() { "$@" --only-show-errors -o none >/dev/null 2>&1; }
fail() { printf '\033[1;31m%s\033[0m\n' "$*" >&2; exit 1; }

az extension add --name containerapp --upgrade --yes --only-show-errors

step "Service Scheduler resources in $RG"
exists az group show -n "$RG" || fail "Resource group $RG not found. Run the Keyloop-challenge-case-A deploy/azure/setup.sh first (or set RG=...)."
exists az containerapp env show -g "$RG" -n "$CAE" || fail "Container Apps environment $CAE not found in $RG."
LOCATION=$(az group show -n "$RG" --query location -o tsv)
ACR=$(az acr list -g "$RG" --query '[0].name' -o tsv)
PG=$(az postgres flexible-server list -g "$RG" --query '[0].name' -o tsv)
[ -n "$ACR" ] || fail "No container registry in $RG."
[ -n "$PG" ] || fail "No PostgreSQL server in $RG."
echo "    registry $ACR, database server $PG, environment $CAE ($LOCATION)"

ACR_SERVER=$(az acr show -g "$RG" -n "$ACR" --query loginServer -o tsv)
ACR_USER=$(az acr credential show -n "$ACR" --query username -o tsv)
ACR_PASSWORD=$(az acr credential show -n "$ACR" --query "passwords[0].value" -o tsv)
REGISTRY=(--registry-server "$ACR_SERVER" --registry-username "$ACR_USER" --registry-password "$ACR_PASSWORD")

step "Database portfolio on $PG"
exists az postgres flexible-server db show -g "$RG" -s "$PG" -n portfolio ||
  az postgres flexible-server db create -g "$RG" -s "$PG" -n portfolio -o none
# The server's admin sign-in lives only in the Service Scheduler API's secret: reuse it with the
# database name swapped. The backend accepts a JDBC URL as DATABASE_URL.
SCHEDULER_URL=$(az containerapp secret show -g "$RG" -n scheduler-api --secret-name database-url --query value -o tsv)
DATABASE_URL=$(sed -E 's#/scheduler(_prod)?(\?|$)#/portfolio\2#' <<< "$SCHEDULER_URL")
[ "$DATABASE_URL" != "$SCHEDULER_URL" ] || fail "Could not derive the portfolio database URL from scheduler-api's database-url."

if [ "$WITH_OLLAMA" = true ]; then
  step "Chatbot model app portfolio-ollama (internal, $OLLAMA_MIN_REPLICAS-1 replicas)"
  # Sent straight to the Azure Resource Manager API: the start-up command needs "sh -c", whose "-c"
  # the az containerapp flags would read as an option of their own, and its --yaml path rejects
  # this spec with a 400. No volume: the models are pulled again whenever a replica starts (a
  # minute or two); until then the assistant answers with matching passages.
  ENV_ID=$(az containerapp env show -g "$RG" -n "$CAE" --query id -o tsv)
  APP_ID="$(az group show -n "$RG" --query id -o tsv)/providers/Microsoft.App/containerApps/portfolio-ollama"
  OLLAMA_JSON=$(mktemp --suffix .json)
  cat > "$OLLAMA_JSON" <<JSON
{
  "location": "$LOCATION",
  "properties": {
    "managedEnvironmentId": "$ENV_ID",
    "configuration": {
      "ingress": { "external": false, "targetPort": 11434, "transport": "auto" }
    },
    "template": {
      "containers": [{
        "name": "ollama",
        "image": "docker.io/ollama/ollama:latest",
        "command": ["/bin/sh", "-c"],
        "args": ["ollama serve & until ollama list >/dev/null 2>&1; do sleep 1; done; ollama pull $OLLAMA_CHAT_MODEL; ollama pull $OLLAMA_EMBEDDING_MODEL; wait"],
        "env": [{ "name": "OLLAMA_KEEP_ALIVE", "value": "24h" }],
        "resources": { "cpu": 2.0, "memory": "4Gi" }
      }],
      "scale": {
        "minReplicas": $OLLAMA_MIN_REPLICAS,
        "maxReplicas": 1,
        "rules": [{ "name": "http-load", "http": { "metadata": { "concurrentRequests": "10" } } }]
      }
    }
  }
}
JSON
  az rest --method put --url "https://management.azure.com${APP_ID}?api-version=2024-03-01" \
    --body "@$OLLAMA_JSON" --headers Content-Type=application/json -o none
  rm -f "$OLLAMA_JSON"
  # Wait until Azure has finished creating it, so the API's next revision can reach it by name.
  for _ in $(seq 1 60); do
    state=$(az containerapp show -g "$RG" -n portfolio-ollama --query properties.provisioningState -o tsv 2>/dev/null || true)
    [ "$state" = Succeeded ] && break
    [ "$state" = Failed ] && fail "portfolio-ollama failed to provision."
    sleep 5
  done
  OLLAMA_ENV=(OLLAMA_BASE_URL=http://portfolio-ollama "OLLAMA_CHAT_MODEL=$OLLAMA_CHAT_MODEL" "OLLAMA_EMBEDDING_MODEL=$OLLAMA_EMBEDDING_MODEL")
else
  # Nothing listens there, so the assistant and the search fail over at once (matching passages,
  # full-text search) instead of waiting for a timeout.
  OLLAMA_ENV=(OLLAMA_BASE_URL=http://127.0.0.1:11434)
fi

step "API app portfolio-api (internal)"
if ! exists az containerapp show -g "$RG" -n portfolio-api; then
  # One replica: the chat and mailbox rate limits are kept in memory. A small pool leaves the
  # shared B1ms server's connections to the Service Scheduler.
  az containerapp create -g "$RG" -n portfolio-api --environment "$CAE" --image "$PLACEHOLDER" \
    --ingress internal --target-port 80 \
    --cpu 0.5 --memory 1.0Gi --min-replicas 1 --max-replicas 1 \
    "${REGISTRY[@]}" \
    --secrets "database-url=$DATABASE_URL" "app-secret=$APP_SECRET" "admin-token=$ADMIN_TOKEN" \
    --env-vars DATABASE_URL=secretref:database-url APP_SECRET=secretref:app-secret ADMIN_TOKEN=secretref:admin-token \
      DB_POOL_SIZE=3 "JAVA_OPTS=-Xms128m -Xmx640m" "${OLLAMA_ENV[@]}" \
    -o none
else
  az containerapp secret set -g "$RG" -n portfolio-api \
    --secrets "database-url=$DATABASE_URL" "app-secret=$APP_SECRET" "admin-token=$ADMIN_TOKEN" -o none
  az containerapp update -g "$RG" -n portfolio-api --set-env-vars "${OLLAMA_ENV[@]}" -o none
fi

step "Web app portfolio-web (public HTTPS)"
exists az containerapp show -g "$RG" -n portfolio-web ||
  az containerapp create -g "$RG" -n portfolio-web --environment "$CAE" --image "$PLACEHOLDER" \
    --ingress external --target-port 80 \
    --cpu 0.25 --memory 0.5Gi --min-replicas 1 --max-replicas 2 \
    "${REGISTRY[@]}" \
    --env-vars API_UPSTREAM=portfolio-api \
    -o none

step "Identity for GitHub Actions ($GITHUB_REPO)"
exists az identity show -g "$RG" -n "$IDENTITY" || az identity create -g "$RG" -n "$IDENTITY" -l "$LOCATION" -o none
CLIENT_ID=$(az identity show -g "$RG" -n "$IDENTITY" --query clientId -o tsv)
PRINCIPAL_ID=$(az identity show -g "$RG" -n "$IDENTITY" --query principalId -o tsv)
# GitHub may name the repository in its token as "owner/repo" or with numeric ids, so both forms.
GITHUB_REPO_IDS=$(curl -fsSL "https://api.github.com/repos/${GITHUB_REPO}" |
  jq -r '"\(.owner.login)@\(.owner.id)/\(.name)@\(.id)"')
for pair in "github-main:repo:${GITHUB_REPO}:ref:refs/heads/main" "github-production:repo:${GITHUB_REPO}:environment:production" \
  "github-main-ids:repo:${GITHUB_REPO_IDS}:ref:refs/heads/main" "github-production-ids:repo:${GITHUB_REPO_IDS}:environment:production"; do
  name="${pair%%:*}"
  exists az identity federated-credential show -g "$RG" --identity-name "$IDENTITY" -n "$name" ||
    az identity federated-credential create -g "$RG" --identity-name "$IDENTITY" -n "$name" \
      --issuer https://token.actions.githubusercontent.com --subject "${pair#*:}" \
      --audiences api://AzureADTokenExchange -o none
done
# Contributor on each portfolio app and the registry only: this pipeline cannot touch the
# Service Scheduler's apps or database. Reader on the group lets it look the apps up.
RG_ID=$(az group show -n "$RG" --query id -o tsv)
ACR_ID=$(az acr show -g "$RG" -n "$ACR" --query id -o tsv)
ENV_ID=$(az containerapp env show -g "$RG" -n "$CAE" --query id -o tsv)
assignments=("Reader|$RG_ID" "AcrPush|$ACR_ID" "Contributor|$ACR_ID" "Contributor|$ENV_ID")
for app in portfolio-api portfolio-web; do
  assignments+=("Contributor|$(az containerapp show -g "$RG" -n "$app" --query id -o tsv)")
done
for assignment in "${assignments[@]}"; do
  role="${assignment%%|*}"
  scope="${assignment#*|}"
  [ -n "$(az role assignment list --assignee "$PRINCIPAL_ID" --role "$role" --scope "$scope" --query '[0].id' -o tsv)" ] ||
    az role assignment create --assignee-object-id "$PRINCIPAL_ID" --assignee-principal-type ServicePrincipal \
      --role "$role" --scope "$scope" -o none
done

WEB_URL="https://$(az containerapp show -g "$RG" -n portfolio-web --query properties.configuration.ingress.fqdn -o tsv)"

step "Allow the web app's origin on the API"
# nginx forwards /api under the API's internal host name, so Play sees the browser's requests as
# cross-origin; the public web address must be on its CORS list.
[ "$(az containerapp show -g "$RG" -n portfolio-api --query "properties.template.containers[0].env[?name=='CORS_ORIGIN'].value | [0]" -o tsv)" = "$WEB_URL" ] ||
  az containerapp update -g "$RG" -n portfolio-api --set-env-vars "CORS_ORIGIN=$WEB_URL" -o none

cat <<DONE

$(printf '\033[1;32m')Azure is ready for the portfolio.$(printf '\033[0m')
Add these as GitHub repository VARIABLES (not secrets): https://github.com/${GITHUB_REPO}/settings/variables/actions

  AZURE_CLIENT_ID        ${CLIENT_ID}
  AZURE_TENANT_ID        $(az account show --query tenantId -o tsv)
  AZURE_SUBSCRIPTION_ID  $(az account show --query id -o tsv)
  AZURE_RESOURCE_GROUP   ${RG}
  AZURE_ACR              ${ACR}

Admin sign-in token for ${WEB_URL}/admin (also kept in ${STATE}):
  ${ADMIN_TOKEN}

Then push to main (or re-run the CI/CD workflow on main). The site will be at:
  ${WEB_URL}
DONE
