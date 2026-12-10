# ============================================================================= #
# Import(s)
# ============================================================================= #

Import-Module (Join-Path $PSScriptRoot "composeModule.psm1") -Force

# ============================================================================= #
# Constant(s)
# ============================================================================= #

$env = @("--env-file", ".\trading-core\.env.dev")
$compose = $composeBase

$allowedArgs = @("--CLEAN_TRADING_DB", "--DOWN", "--UP", "--UP-WITHOUT-IBKR", "--EXPORT_KEYCLOAK_REALM")

# ============================================================================= #
# ============================================================================= #

try {
    InvokeValidateArgs -Args $args -AllowedArgs $allowedArgs
}
catch {
    Write-Host $_ -ForegroundColor Red
    exit 1
}

foreach($arg in $args) {
    switch ($arg) {
        "--CLEAN_TRADING_DB" {
            Write-Host "Removing developer trading-db volume..." -ForegroundColor Yellow
            docker compose $env $compose down -v trading-db
        }

        "--DOWN" {
            Write-Host "Stopping development containers..." -ForegroundColor Yellow
            docker compose $env $compose down
        }

        "--UP" {
            Write-Host "Starting development containers with IBKR..." -ForegroundColor Cyan
            & {
                $env:IBKR_HOST="localhost"
                $env:IBKR_PAPER_PORT = "4004"
                $env:IBKR_LIVE_PORT = "4003"
                docker compose $env $compose up -d trading-db keycloak-db keycloak ib-gateway
            }
        }

        "--UP-WITHOUT-IBKR" {
            Write-Host "Starting development containers without IBKR..." -ForegroundColor Cyan
            docker compose $env $compose up -d trading-db keycloak-db keycloak
        }

        "--EXPORT_KEYCLOAK_REALM" {
            Write-Host "Stopping development keycloak container..."
            docker compose $env $compose stop keycloak

            Write-Host "Exporting development realm..."
            docker compose $env $compose run --rm keycloak export --realm trading --dir /opt/keycloak/data/import

            Write-Host "Restarting development keycloak conatiner..."
            docker compose $env $compose up -d keycloak
        }
    }
}