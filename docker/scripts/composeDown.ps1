Write-Host "Stopping containers..."
docker compose --env-file .\.env.prod -f ./docker/compose.yaml down