# ============================================================================= #
# Import(s)
# ============================================================================= #

Import-Module (Join-Path $PSScriptRoot "composeModule.psm1") -Force

# ============================================================================= #
# Constant(s)
# ============================================================================= #

$env = @("--env-file", ".\trading-core\.env.staging")
$compose = @("-p", "trading-staging") + $composeBase + @("-f", "./docker/compose-staging.yaml")

$allowedArgs = @("--CLEAN_TRADING_DB", "--DOWN", "--UP", "--EXPORT_KEYCLOAK_REALM", "--INIT_IBKR", "--CLEAN_KEYCLOAK_DB")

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
        "--INIT_IBKR" {
            Write-Host "Initializing IB Gateway volume permissions..." -ForegroundColor Cyan
            docker compose $env $compose run --rm --no-deps --user root --entrypoint chown ib-gateway -R 1000:1000 /home/ibgateway/tws_settings
        }

        "--CLEAN_TRADING_DB" {
            Write-Host "Removing staging trading-db volume..." -ForegroundColor Yellow
            docker compose $env $compose down -v trading-db --timeout 60
        }

        "--CLEAN_KEYCLOAK_DB" {
            Write-Host "Removing staging keycloak volume..." -ForegroundColor Yellow
            docker compose $env $compose down -v keycloak --timeout 60
        }

        "--DOWN" {
            Write-Host "Stopping staging containers..." -ForegroundColor Yellow
            docker compose $env $compose down --timeout 60
        }

        "--UP" {
            Write-Host "Starting staging containers..." -ForegroundColor Cyan
            docker compose $env $compose up -d --build
        }

        "--EXPORT_KEYCLOAK_REALM" {
            Write-Host "Stopping staging keycloak container..."
            docker compose $env $compose stop keycloak

            Write-Host "Exporting staging realm..."
            docker compose $env $compose run --rm keycloak export --realm trading --dir /opt/keycloak/data/import

            Write-Host "Restarting staging keycloak conatiner..."
            docker compose $env $compose up -d keycloak
        }
    }
}