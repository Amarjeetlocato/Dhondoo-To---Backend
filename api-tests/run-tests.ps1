param(
    [ValidateSet("dev", "prod")]
    [string]$Env = "dev",

    [string]$Suite = "smoke",

    [string]$UserEmail = $env:USER_EMAIL,
    [string]$UserPassword = $env:USER_PASSWORD,
    [string]$BaseUrlOverride = $env:BASE_URL_OVERRIDE
)

$ErrorActionPreference = "Stop"

if ($Env -eq "prod" -and $Suite -ne "smoke") {
    Write-Error "SAFETY BLOCK: Only 'smoke' suite is permitted against production!"
    exit 1
}

if (-not (Get-Command newman -ErrorAction SilentlyContinue)) {
    Write-Error "Newman is not installed. Run: npm install -g newman newman-reporter-htmlextra"
    exit 1
}

if (-not (Get-Command node -ErrorAction SilentlyContinue)) {
    Write-Error "Node.js is required to run run-master.js."
    exit 1
}

$ScriptDir = Split-Path -Parent $MyInvocation.MyCommand.Path
$RunnerJs = Join-Path $ScriptDir "run-master.js"

$NodeArgs = @($RunnerJs, "--env", $Env, "--target", $Suite)
if ($UserEmail) { $NodeArgs += @("--user-email", $UserEmail) }
if ($UserPassword) { $NodeArgs += @("--user-password", $UserPassword) }
if ($BaseUrlOverride) { $NodeArgs += @("--base-url", $BaseUrlOverride) }

& node @NodeArgs
if ($LASTEXITCODE -ne 0) {
    exit $LASTEXITCODE
}
