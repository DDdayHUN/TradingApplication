Write-Host "Stopping containers..."
docker compose --env-file .\.env.dev -f ./docker/compose.yaml down