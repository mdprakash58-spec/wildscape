$ErrorActionPreference = 'Stop'
$baseUrl = if ($env:WILDSCAPE_BASE_URL) { $env:WILDSCAPE_BASE_URL } else { 'http://127.0.0.1:8080' }
$baseUri = [Uri]$baseUrl
$project = (Resolve-Path -LiteralPath $PSScriptRoot).Path
$envPath = Join-Path $project '.env'
if (-not (Test-Path -LiteralPath $envPath)) { throw 'Run setup-mysql.ps1 first; .env is missing.' }

$settings = @{}
Get-Content -LiteralPath $envPath | ForEach-Object {
    if ($_ -match '^([^#=]+)=(.*)$') { $settings[$Matches[1]] = $Matches[2] }
}
$mysqlExe = 'C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe'
$dbUser = $settings['MYSQL_USER']
$dbName = $settings['MYSQL_DATABASE']
$email = 'smoke-' + [Guid]::NewGuid().ToString('N') + '@wildscape.test'
$password = 'Smoke-Test-Password-2026!'
$hotelName = 'WildScape Smoke Hotel ' + [Guid]::NewGuid().ToString('N')
$session = New-Object Microsoft.PowerShell.Commands.WebRequestSession
$checks = [System.Collections.Generic.List[string]]::new()
$testUserId = $null

function Assert-That([bool]$condition, [string]$message) {
    if (-not $condition) { throw "FAILED: $message" }
    $script:checks.Add($message)
}

function Get-CsrfToken([Microsoft.PowerShell.Commands.WebRequestSession]$webSession) {
    Invoke-RestMethod -Uri "$baseUrl/api/auth/csrf" -WebSession $webSession | Out-Null
    $cookie = $webSession.Cookies.GetCookies($baseUri)['XSRF-TOKEN']
    if (-not $cookie) { throw 'CSRF cookie was not returned by Spring Security.' }
    return [Uri]::UnescapeDataString($cookie.Value)
}

function Invoke-JsonApi([string]$method, [string]$path, $body, [Microsoft.PowerShell.Commands.WebRequestSession]$webSession) {
    $token = Get-CsrfToken $webSession
    $headers = @{ 'X-XSRF-TOKEN' = $token }
    $json = ConvertTo-Json -InputObject $body -Depth 8 -Compress
    return Invoke-RestMethod -Uri "$baseUrl$path" -Method $method -WebSession $webSession -Headers $headers -ContentType 'application/json' -Body $json
}

function Promote-TestUser {
    if (-not (Test-Path -LiteralPath $mysqlExe)) { throw 'MySQL client executable is missing.' }
    $env:MYSQL_PWD = $settings['MYSQL_PASSWORD']
    try {
        $sql = "UPDATE users SET user_role='ADMIN' WHERE email='$email'; SELECT ROW_COUNT();"
        $result = & $mysqlExe --protocol=TCP --host=127.0.0.1 "--user=$dbUser" "--database=$dbName" --batch --skip-column-names "--execute=$sql"
        if ($LASTEXITCODE -ne 0 -or [int]($result | Select-Object -Last 1) -ne 1) { throw 'Could not grant the temporary smoke-test user admin access.' }
    }
    finally { Remove-Item Env:MYSQL_PWD -ErrorAction SilentlyContinue }
}

function Remove-TestData {
    if (-not $testUserId -or -not (Test-Path -LiteralPath $mysqlExe)) { return }
    $env:MYSQL_PWD = $settings['MYSQL_PASSWORD']
    try {
        $sql = @"
DELETE FROM payments WHERE user_id=$testUserId;
DELETE FROM favorites WHERE user_id=$testUserId;
DELETE FROM hotel_reservations WHERE user_id=$testUserId;
DELETE FROM bookings WHERE user_id=$testUserId;
DELETE FROM contact_messages WHERE email='$email';
DELETE FROM hotels WHERE name='$hotelName';
DELETE FROM users WHERE id=$testUserId;
"@
        & $mysqlExe --protocol=TCP --host=127.0.0.1 "--user=$dbUser" "--database=$dbName" "--execute=$sql" | Out-Null
        if ($LASTEXITCODE -ne 0) { Write-Warning 'Could not remove all temporary smoke-test data.' }
    }
    finally { Remove-Item Env:MYSQL_PWD -ErrorAction SilentlyContinue }
}

try {
    $health = Invoke-RestMethod -Uri "$baseUrl/api/health"
    Assert-That ($health.database -eq 'connected') 'Spring Boot and MySQL health endpoint'

    $parks = Invoke-RestMethod -Uri "$baseUrl/api/parks"
    Assert-That ($parks.Count -ge 20) 'Park records are served from MySQL'
    $park = $parks[0]

    $registered = Invoke-JsonApi 'POST' '/api/auth/register' @{
        name = 'WildScape Smoke Test'; email = $email; phone = '9876543210'; password = $password
    } $session
    Assert-That ($registered.status -eq 'success') 'Registration persists a user'

    $env:MYSQL_PWD = $settings['MYSQL_PASSWORD']
    try {
        $testUserId = & $mysqlExe --protocol=TCP --host=127.0.0.1 "--user=$dbUser" "--database=$dbName" --batch --skip-column-names "--execute=SELECT id FROM users WHERE email='$email'"
        if ($LASTEXITCODE -ne 0 -or -not $testUserId) { throw 'Could not find the newly registered smoke-test user.' }
    }
    finally { Remove-Item Env:MYSQL_PWD -ErrorAction SilentlyContinue }
    Promote-TestUser

    $loginSession = New-Object Microsoft.PowerShell.Commands.WebRequestSession
    $loginToken = Get-CsrfToken $loginSession
    $loginBody = @{ email = $email; password = $password }
    $login = Invoke-RestMethod -Uri "$baseUrl/api/auth/login" -Method POST -WebSession $loginSession `
        -Headers @{ 'X-XSRF-TOKEN' = $loginToken } -ContentType 'application/x-www-form-urlencoded' -Body $loginBody
    Assert-That ($login.status -eq 'success') 'Login creates a Spring Security session'
    $me = Invoke-RestMethod -Uri "$baseUrl/api/auth/me" -WebSession $loginSession
    Assert-That ($me.role -eq 'ADMIN') 'Session authentication and admin role'

    Invoke-JsonApi 'POST' "/api/favorites/$($park.id)" @{} $loginSession | Out-Null
    $favorites = Invoke-RestMethod -Uri "$baseUrl/api/favorites" -WebSession $loginSession
    Assert-That (@($favorites | Where-Object { [long]$_.id -eq [long]$park.id }).Count -eq 1) 'Favorites are stored per account'
    Invoke-JsonApi 'DELETE' "/api/favorites/$($park.id)" $null $loginSession | Out-Null

    $travelDate = (Get-Date).Date.AddDays(2).ToString('yyyy-MM-dd')
    $booking = Invoke-JsonApi 'POST' '/api/bookings' @{
        name = 'WildScape Smoke Test'; district = $park.district; travelDate = $travelDate
        visitors = 2; hotelRequired = $true; selectedPark = $park.name
    } $loginSession
    $confirmation = Invoke-RestMethod -Uri "$baseUrl/api/bookings/confirmation/$($booking.code)" -WebSession $loginSession
    Assert-That ($confirmation.code -eq $booking.code) 'Booking is persisted and confirmation can retrieve it'
    $adminBookings = Invoke-RestMethod -Uri "$baseUrl/api/admin/bookings" -WebSession $loginSession
    Assert-That (@($adminBookings | Where-Object { $_.code -eq $booking.code }).Count -eq 1) 'Admin dashboard lists trip bookings'
    Invoke-JsonApi 'PUT' "/api/admin/bookings/$($booking.id)/status" @{ status = 'CONFIRMED' } $loginSession | Out-Null

    $checkin = (Get-Date).Date.AddDays(3).ToString('yyyy-MM-dd')
    $checkout = (Get-Date).Date.AddDays(4).ToString('yyyy-MM-dd')
    $hotelQuery = "district=$([Uri]::EscapeDataString($park.district))&checkin=$checkin&checkout=$checkout&rooms=1&guests=2&sort=distance"
    $availableHotels = Invoke-RestMethod -Uri "$baseUrl/api/hotels/search?$hotelQuery"
    Assert-That ($availableHotels.Count -ge 3) 'Hotel search returns sorted availability for all districts'
    $reservation = Invoke-JsonApi 'POST' "/api/hotels/$($availableHotels[0].id)/reservations" @{
        checkIn = $checkin; checkOut = $checkout; rooms = 1; tripBookingId = $booking.id; destination = $park.name
    } $loginSession
    $paySummary = Invoke-RestMethod -Uri "$baseUrl/api/payments/reservation/$($reservation.reservationId)" -WebSession $loginSession
    Assert-That ($paySummary.upiId -eq '7760939288-z969@ybl' -and $paySummary.paymentStatus -eq 'UNPAID') 'Payment summary shows unpaid status and configured UPI ID'
    $qrRes = Invoke-JsonApi 'POST' '/api/payments/qr' @{
        reservationId = $reservation.reservationId; recipientConfirmed = $true; confirmedUpiId = '7760939288-z969@ybl'
    } $loginSession
    Assert-That ($qrRes.qrDataUrl.StartsWith('data:image/png;base64,')) 'Authorized UPI QR code PNG generated'
    $utr = 'WSUTR' + ([Guid]::NewGuid().ToString('N').Substring(0, 10)).ToUpper()
    $paymentSub = Invoke-JsonApi 'POST' '/api/payments/submit' @{
        reservationId = $reservation.reservationId; recipientConfirmed = $true; utrNumber = $utr
    } $loginSession
    Assert-That ($paymentSub.status -eq 'PENDING_VERIFICATION') 'Submitted payment enters PENDING_VERIFICATION'
    $adminPayments = Invoke-RestMethod -Uri "$baseUrl/api/admin/payments" -WebSession $loginSession
    Assert-That (@($adminPayments | Where-Object { [long]$_.id -eq [long]$paymentSub.id }).Count -eq 1) 'Admin dashboard lists payment submission'
    $verifiedPay = Invoke-JsonApi 'PUT' "/api/admin/payments/$($paymentSub.id)/verify" @{ adminNotes = 'Smoke verified' } $loginSession
    Assert-That ($verifiedPay.status -eq 'VERIFIED') 'Admin verifies payment and updates booking status'
    $tripPlans = Invoke-RestMethod -Uri "$baseUrl/api/trip-plans" -WebSession $loginSession
    Assert-That ($tripPlans.tripPlans.Count -ge 1 -and $tripPlans.hotelBookings[0].paymentStatus -eq 'VERIFIED') 'Your Trip Plans returns user trip and verified hotel booking'
    $adminReservations = Invoke-RestMethod -Uri "$baseUrl/api/admin/hotel-reservations" -WebSession $loginSession
    Assert-That (@($adminReservations | Where-Object { [long]$_.id -eq [long]$reservation.reservationId }).Count -eq 1) 'Admin dashboard lists hotel requests'
    Invoke-JsonApi 'PUT' "/api/admin/hotel-reservations/$($reservation.reservationId)/status" @{ status = 'CONFIRMED' } $loginSession | Out-Null

    $hotel = Invoke-JsonApi 'POST' '/api/admin/hotels' @{
        name = $hotelName; district = $park.district; address = 'Smoke Test Address'; rooms = 3; pricePerNight = 1500
    } $loginSession
    $contact = Invoke-JsonApi 'POST' '/api/contact' @{
        name = 'WildScape Smoke Test'; email = $email; phone = '9876543210'; message = 'Automated integration test.'
    } $loginSession
    $adminContacts = Invoke-RestMethod -Uri "$baseUrl/api/admin/contacts" -WebSession $loginSession
    Assert-That (@($adminContacts | Where-Object { $_.email -eq $email }).Count -eq 1) 'Contact form messages persist and appear for admins'
    Assert-That ($hotel.status -eq 'success' -and $contact.status -eq 'success') 'Admin hotel entry and contact submission'

    Write-Output ("PASS: " + ($checks -join '; '))
}
finally { Remove-TestData }
