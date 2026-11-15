Write-Host "Starting Ibkr container..."
docker compose --env-file .\.env -f ./docker/ibkr/compose.yaml up -d