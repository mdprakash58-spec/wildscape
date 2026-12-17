$ErrorActionPreference = 'Stop'
$project = (Resolve-Path -LiteralPath $PSScriptRoot).Path
$url = 'http://127.0.0.1:8080/'
$healthUrl = 'http://127.0.0.1:8080/api/health'

function Test-WildScapeUp {
    try {
        $resp = Invoke-WebRequest -Uri $healthUrl -UseBasicParsing -TimeoutSec 2
        return ($resp.StatusCode -eq 200)
    } catch {
        return $false
    }
}

function Open-InChrome([string]$targetUrl) {
    $chromePaths = @(
        'C:\Program Files\Google\Chrome\Application\chrome.exe',
        'C:\Program Files (x86)\Google\Chrome\Application\chrome.exe',
        (Join-Path $env:LOCALAPPDATA 'Google\Chrome\Application\chrome.exe')
    )
    $chrome = $chromePaths | Where-Object { Test-Path -LiteralPath $_ } | Select-Object -First 1
    if ($chrome) {
        Start-Process -FilePath $chrome -ArgumentList $targetUrl
    } else {
        Start-Process $targetUrl
    }
}

$envFile = Join-Path $project '.env'
if (-not (Test-Path -LiteralPath $envFile)) {
    Write-Host 'First-time setup: configuring MySQL database (.env)...' -ForegroundColor Yellow
    & powershell.exe -NoProfile -ExecutionPolicy Bypass -File (Join-Path $project 'setup-mysql.ps1')
    if (-not (Test-Path -LiteralPath $envFile)) {
        throw 'Database setup did not complete (.env not created).'
    }
}

if (-not (Test-WildScapeUp)) {
    Write-Host 'Starting WildScape Spring Boot server...' -ForegroundColor Cyan
    $runScript = Join-Path $project 'run-wildscape.ps1'
    Start-Process -FilePath 'powershell.exe' -ArgumentList @(
        '-NoExit', '-NoProfile', '-ExecutionPolicy', 'Bypass', '-File', $runScript
    ) -WorkingDirectory $project

    $ready = $false
    for ($i = 0; $i -lt 60; $i++) {
        Start-Sleep -Seconds 1
        if (Test-WildScapeUp) {
            $ready = $true
            break
        }
    }
    if (-not $ready) {
        throw 'Timed out waiting for WildScape server on http://127.0.0.1:8080/. Check the WildScape server window for errors.'
    }
}

Write-Host "Opening $url in Google Chrome..." -ForegroundColor Green
Open-InChrome $url
