# ============================================================================= #
# Constant(s)
# ============================================================================= #

$composeBase = @("-f", "./docker/compose.yaml")

# ============================================================================= #
# Function(s)
# ============================================================================= #

function InvokeValidateArgs {
    param(
        [Parameter(Mandatory)]
        [AllowNull()]
        [AllowEmptyCollection()]
        [object[]]$Args,

        [Parameter(Mandatory)]
        [object[]]$AllowedArgs,

        [switch]$AllowEmptyArgs
    )

    # We joint them so we get from: "arg1", "arg2" ==>> "'arg1', 'arg2'"
    $allowedArgsAsFormattedString = ($AllowedArgs | ForEach-Object { "'$_'" }) -join ", "

    if(-not $AllowEmptyArgs) {
        if($args.Count -le 0) {
            throw "Invalid argument provided: '$arg'. Expected: $allowedArgsAsFormattedString"
        }
    }

    # Validate
    $errorLines = [System.Collections.Generic.List[string]]::new()
    $errorState = $false
    foreach ($arg in $Args) {
        if ($arg -notin $AllowedArgs) {
            $errorLines.Add("Invalid argument provided: '$arg'. Expected: $allowedArgsAsFormattedString")
            $errorState = $true
        }
    }

    if($errorState) {
        $errorMsg = $errorLines -join "`n"
        throw $errorMsg
    }
}

# ============================================================================= #
# Export
# ============================================================================= #

Export-ModuleMember -Function "InvokeValidateArgs" -Variable "composeBase"