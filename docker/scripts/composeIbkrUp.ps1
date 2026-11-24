Write-Host "Starting Ibkr container..."
docker compose --env-file .\.env.dev -f ./docker/ibkr/compose.yaml up -d