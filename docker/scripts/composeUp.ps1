$envValues = @{}

Get-Content ".env.dev" | ForEach-Object {
    if ($_ -match '^\s*([^#][^=]*)=(.*)$') {
        $envValues[$matches[1].Trim()] = $matches[2].Trim()
    }
}


Write-Host "Strating containers..."
docker compose --env-file .\.env.dev -f ./docker/compose.yaml up -d