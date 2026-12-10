# ============================================================================= #
# Import(s)
# ============================================================================= #

Import-Module (Join-Path $PSScriptRoot "composeModule.psm1") -Force

# TODO : Add this later somewhere, for setup. Also docker desktop needs to be running for this command.
# docker compose run --rm --no-deps --user root --entrypoint chown ib-gateway -R 1000:1000 /home/ibgateway/tws_settings

# ============================================================================= #
# ============================================================================= #

$firstArg = if ($args.Count -gt 0) { $args[0] } else { $null }
try {
    InvokeValidateArgs -Args @($firstArg) -AllowedArgs @("--DEV", "--STAGING")
}
catch {
    Write-Host $_ -ForegroundColor Red
    exit 1
}

$delegateToScript = $null
switch ($firstArg) {
    "--DEV" {
        $delegateToScript = Join-Path $PSScriptRoot "compose-dev.ps1"
    }

    "--STAGING" {
        $delegateToScript = Join-Path $PSScriptRoot "compose-staging.ps1"
    }
}

$restArgs = if($args.Count -gt 1) { $args[1..($args.Count - 1)] } else { @() }
& $delegateToScript $restArgs