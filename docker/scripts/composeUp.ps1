$envValues = @{}

Get-Content ".env" | ForEach-Object {
    if ($_ -match '^\s*([^#][^=]*)=(.*)$') {
        $envValues[$matches[1].Trim()] = $matches[2].Trim()
    }
}


Write-Host "Strating containers..."
docker compose --env-file .\.env -f ./docker/compose.yaml up -d