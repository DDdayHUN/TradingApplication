# ============================================================================= #
# Import(s)
# ============================================================================= #

Import-Module (Join-Path $PSScriptRoot "composeModule.psm1") -Force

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

$restArgs = @($args | Select-Object -Skip 1)

& $delegateToScript @restArgs