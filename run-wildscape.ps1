$ErrorActionPreference = 'Stop'
$project = (Resolve-Path -LiteralPath $PSScriptRoot).Path
$envFile = Join-Path $project '.env'
if (-not (Test-Path -LiteralPath $envFile)) {
    throw 'Database setup is required first. Run: powershell -ExecutionPolicy Bypass -File .\setup-mysql.ps1'
}

function Resolve-JdkHome {
    $candidates = New-Object System.Collections.Generic.List[string]
    if ($env:JAVA_HOME) {
        $candidates.Add($env:JAVA_HOME.Trim().TrimEnd('\', '/'))
    }
    $searchRoots = @(
        (Join-Path $env:LOCALAPPDATA 'Programs\Eclipse Adoptium'),
        'C:\Program Files\Eclipse Adoptium',
        'C:\Program Files\Java'
    )
    foreach ($root in $searchRoots) {
        if (Test-Path -LiteralPath $root) {
            Get-ChildItem -LiteralPath $root -Directory -ErrorAction SilentlyContinue |
                Where-Object { $_.Name -match 'jdk-?(21|22|23|24|25|26|27)' } |
                Sort-Object Name -Descending |
                ForEach-Object { $candidates.Add($_.FullName.TrimEnd('\', '/')) }
        }
    }
    foreach ($dir in $candidates) {
        if ($dir -and (Test-Path -LiteralPath (Join-Path $dir 'bin\javac.exe'))) {
            return $dir
        }
    }
    return $null
}

$jdkHome = Resolve-JdkHome
if (-not $jdkHome) {
    throw 'Java 21+ JDK was not found. Install Eclipse Adoptium JDK 21 or set JAVA_HOME to a valid JDK folder.'
}

$env:JAVA_HOME = $jdkHome
$env:Path = (Join-Path $jdkHome 'bin') + ';' + $env:Path

$localMaven = Join-Path $project '.tools\apache-maven-3.9.16\bin\mvn.cmd'
$wrapperMaven = Join-Path $project 'mvnw.cmd'
$mavenCmd = if (Test-Path -LiteralPath $localMaven) { $localMaven } elseif (Test-Path -LiteralPath $wrapperMaven) { $wrapperMaven } else { throw 'Neither Maven nor mvnw.cmd was found.' }

$localRepo = Join-Path $project '.tools\m2repo'
$repoArg = if (Test-Path -LiteralPath $localRepo) { "-Dmaven.repo.local=$localRepo" } else { "-Dmaven.repo.local=$(Join-Path $env:USERPROFILE '.m2\repository')" }

if (Test-Path -LiteralPath (Join-Path $project '.tools')) {
    $env:MAVEN_USER_HOME = Join-Path $project '.tools\maven-user-home'
}

Push-Location $project
try {
    Write-Host "Using JAVA_HOME=$jdkHome"
    Write-Host "Starting WildScape on http://127.0.0.1:8080/ ..."
    & $mavenCmd $repoArg 'spring-boot:run'
    if ($LASTEXITCODE -ne 0) { throw "WildScape did not start (Maven exit code $LASTEXITCODE)." }
}
finally { Pop-Location }
