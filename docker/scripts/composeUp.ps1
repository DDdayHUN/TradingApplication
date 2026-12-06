$isProd = $args -contains "--PROD"
$withIBKR = $args -contains "--IBKR"

$composeArgs = @(
    "--env-file", ".\.env.dev",
    "-f", "./docker/compose.yaml"
)

if ($isProd) {
    Write-Host "Starting production containers..." -ForegroundColor Cyan

    docker compose @composeArgs up -d --build
} elseif($withIBKR){
    Write-Host "Starting development containers with IBKR..." -ForegroundColor Cyan

    docker compose @composeArgs up -d trading-db keycloak-db keycloak ib-gateway

}
else {
    Write-Host "Starting development containers..." -ForegroundColor Cyan

    docker compose @composeArgs up -d trading-db keycloak-db keycloak
}