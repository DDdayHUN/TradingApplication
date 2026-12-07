$isProd = $args -contains "--PROD"
$withIBKR = $args -contains "--IBKR"

if ($isProd) {
    Write-Host "Starting production containers..." -ForegroundColor Cyan

    docker compose --env-file .\.env.prod -f ./docker/compose.yaml up -d --build
} elseif($withIBKR){
    Write-Host "Starting development containers with IBKR..." -ForegroundColor Cyan

    docker compose --env-file .\.env.prod -f ./docker/compose.yaml up -d trading-db keycloak-db keycloak ib-gateway

}
else {
    Write-Host "Starting development containers..." -ForegroundColor Cyan

    docker compose --env-file .\.env.prod -f ./docker/compose.yaml up -d trading-db keycloak-db keycloak
}