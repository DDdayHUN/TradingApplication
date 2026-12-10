$isStaging = $args -contains "--STAGING"
$withIBKR = $args -contains "--IBKR"
$envDev = @("--env-file", ".\trading-core\.env.dev")
$envProd = @("--env-file", ".\trading-core\.env.staging")
$composeBase = @("-f", "./docker/compose.yaml")
$composeDev = $composeBase
$composeProd = $composeBase + @("-f", "./docker/compose-staging.yaml")

foreach ($arg in $args) {
    switch ($arg) {
        "--CLEAN_TRADING_DB" {
            Write-Host "Removing DB volume..." -ForegroundColor Yellow
            docker compose $envDev $composeDev down -v trading-db
        }

        "--DOWN" {
            if ($isStaging) {
                Write-Host "Stopping production containers..." -ForegroundColor Yellow
                docker compose $envDev $composeProd down
            }
            else {
                Write-Host "Stopping development containers..." -ForegroundColor Yellow
                docker compose $envDev $composeDev down
            }
        }

        "--UP" {
            if ($isStaging) {
                Write-Host "Starting production containers..." -ForegroundColor Cyan
                docker compose $envProd $composeProd up -d --build
            }
            elseif ($withIBKR) {
                Write-Host "Starting development containers with IBKR..." -ForegroundColor Cyan
                & {
                    $env:IBKR_HOST="localhost"
                    $env:IBKR_PAPER_PORT = "4004"
                    $env:IBKR_LIVE_PORT = "4003"
                    docker compose $envDev $composeDev up -d trading-db keycloak-db keycloak ib-gateway
                }
            }
            else {
                Write-Host "Starting development containers..." -ForegroundColor Cyan
                docker compose $envDev $composeDev up -d trading-db keycloak-db keycloak
            }
        }

        "--EXPORT_KEYCLOAK_REALM" {
            Write-Host "Stopping keycloak container..."
            docker compose $envDev $composeDev stop keycloak

            Write-Host "Exporting realm..."
            docker compose $envDev $composeDev run --rm keycloak export --realm trading --dir /opt/keycloak/data/import

            Write-Host "Restarting keycloak conatiner..."
            docker compose $envDev $composeDev up -d keycloak
        }
    }
}