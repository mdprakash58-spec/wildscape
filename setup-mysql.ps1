$ErrorActionPreference = 'Stop'

$project = (Resolve-Path -LiteralPath $PSScriptRoot).Path
$envFile = Join-Path $project '.env'
if (Test-Path -LiteralPath $envFile) {
    throw '.env already exists. Refusing to replace existing database credentials.'
}

$adminEmail = Read-Host 'Email address that should receive the WildScape admin role'
if ($adminEmail -notmatch '^[^\s@]+@[^\s@]+\.[^\s@]+$') {
    throw 'Enter a valid admin email address.'
}

$mysqlExe = 'C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe'
if (-not (Test-Path -LiteralPath $mysqlExe)) {
    throw "MySQL client not found at $mysqlExe. Install MySQL Server 8.0 client tools."
}
$service = Get-Service -Name 'MySQL80' -ErrorAction Stop
if ($service.Status -ne 'Running') {
    throw 'Start the MySQL80 service in Windows Services and run this script again.'
}

$bytes = New-Object byte[] 48
$rng = [System.Security.Cryptography.RandomNumberGenerator]::Create()
$rng.GetBytes($bytes)
$appPassword = [Convert]::ToBase64String($bytes).TrimEnd('=').Replace('+', '-').Replace('/', '_')
$secretBytes = New-Object byte[] 64
$rng.GetBytes($secretBytes)
$sessionSecret = [Convert]::ToBase64String($secretBytes).TrimEnd('=').Replace('+', '-').Replace('/', '_')
$rng.Dispose()

$toolDir = Join-Path $project '.tools'
New-Item -ItemType Directory -Force -Path $toolDir | Out-Null
$sqlPath = Join-Path $toolDir 'initialize-wildscape.sql'
$sql = @"
CREATE DATABASE IF NOT EXISTS wildscape CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE USER IF NOT EXISTS 'wildscape_app'@'127.0.0.1' IDENTIFIED BY '$appPassword';
ALTER USER 'wildscape_app'@'127.0.0.1' IDENTIFIED BY '$appPassword';
GRANT ALL PRIVILEGES ON wildscape.* TO 'wildscape_app'@'127.0.0.1';
CREATE USER IF NOT EXISTS 'wildscape_app'@'localhost' IDENTIFIED BY '$appPassword';
ALTER USER 'wildscape_app'@'localhost' IDENTIFIED BY '$appPassword';
GRANT ALL PRIVILEGES ON wildscape.* TO 'wildscape_app'@'localhost';
FLUSH PRIVILEGES;
"@
[System.IO.File]::WriteAllText($sqlPath, $sql, [System.Text.UTF8Encoding]::new($false))

try {
    $sourcePath = $sqlPath.Replace('\', '/')
    & $mysqlExe --protocol=TCP --host=127.0.0.1 --user=root --password "--execute=source $sourcePath"
    if ($LASTEXITCODE -ne 0) {
        throw 'MySQL initialization failed. Confirm the root password and re-run this script.'
    }

    $config = @(
        'MYSQL_HOST=127.0.0.1',
        'MYSQL_PORT=3306',
        'MYSQL_DATABASE=wildscape',
        'MYSQL_URL=jdbc:mysql://127.0.0.1:3306/wildscape?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC',
        'MYSQL_USER=wildscape_app',
        "MYSQL_PASSWORD=$appPassword",
        "ADMIN_EMAIL=$($adminEmail.Trim().ToLowerInvariant())",
        "FLASK_SECRET_KEY=$sessionSecret",
        'COOKIE_SECURE=false'
    ) -join "`n"
    [System.IO.File]::WriteAllText($envFile, "$config`n", [System.Text.UTF8Encoding]::new($false))
    Write-Output 'WildScape database created, app account configured, and .env saved.'
    Write-Output 'Register the configured ADMIN_EMAIL on the WildScape website to create its admin account.'
}
finally {
    if (Test-Path -LiteralPath $sqlPath) { Remove-Item -LiteralPath $sqlPath -Force }
}
