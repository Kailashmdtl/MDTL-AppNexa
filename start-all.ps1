<#
.SYNOPSIS
  Starts every MDTL AppForge backend service (each in its own window) and the Angular frontend.

.EXAMPLE
  .\start-all.ps1                                  # all services + frontend
  .\start-all.ps1 -Services identity,application   # only some services (+ frontend)
  .\start-all.ps1 -SkipFrontend                    # backend only
  .\start-all.ps1 -SpringProfile default                 # full security (needs APPFORGE_JWT_SECRET)

  .\start-all.ps1 -UseMssql                        # SQL Server instead of the local H2 files

  Stop everything with .\stop-all.ps1

  Secrets are never stored in this repository. If an environment variable is missing, the script asks for it
  (password input is hidden) and keeps it only for this window. The encryption key is generated once and kept in
  %USERPROFILE%\.appforge\encryption.key so saved datasource / connector secrets stay readable after restarts.
#>
param(
    [string[]]$Services = @('gateway', 'identity', 'tenant', 'application', 'designer', 'datasource',
                            'workflow', 'runtime', 'template', 'integration', 'reporting',
                            'commerce', 'booking'),
    [string]$SpringProfile = 'local',
    [switch]$SkipFrontend,
    [switch]$UseMssql,   # off by default: the local profile uses H2
    [int]$HealthTimeoutSeconds = 240
)

$ErrorActionPreference = 'Stop'
$Root = $PSScriptRoot

$Ports = [ordered]@{
    gateway = 8080; identity = 8081; tenant = 8082; application = 8083; designer = 8084; datasource = 8085
    workflow = 8086; runtime = 8087; template = 8088; integration = 8089; reporting = 8090
    commerce = 8091; booking = 8092
}

function Read-Secret([string]$Prompt) {
    $secure = Read-Host -Prompt $Prompt -AsSecureString
    $ptr = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($secure)
    try { [Runtime.InteropServices.Marshal]::PtrToStringBSTR($ptr) }
    finally { [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($ptr) }
}

function Test-PortInUse([int]$Port) {
    [bool](Get-NetTCPConnection -LocalPort $Port -State Listen -ErrorAction SilentlyContinue)
}

# ---------- 1. Check tools ----------
Write-Host "`n== MDTL AppForge: starting ==" -ForegroundColor Cyan
if (-not (Get-Command java -ErrorAction SilentlyContinue)) { throw 'Java 17+ is not on PATH.' }
if (-not $SkipFrontend -and -not (Get-Command npm -ErrorAction SilentlyContinue)) { throw 'Node.js / npm is not on PATH.' }

$unknown = $Services | Where-Object { -not $Ports.Contains($_) }
if ($unknown) { throw "Unknown service(s): $($unknown -join ', '). Valid: $($Ports.Keys -join ', ')" }

# ---------- 2. Environment (asked once, kept for this window only) ----------
# H2 is only configured in the 'local' profile; every other profile needs SQL Server.
if ($UseMssql -or $SpringProfile -ne 'local') {
    if (-not $env:APPFORGE_DB_URL) {
        $server = Read-Host 'SQL Server host [172.29.57.35]'
        if (-not $server) { $server = '172.29.57.35' }
        $db = Read-Host 'Database name [MDTL_APPFORGE]'
        if (-not $db) { $db = 'MDTL_APPFORGE' }
        $env:APPFORGE_DB_URL = "jdbc:sqlserver://${server}:1433;databaseName=$db;encrypt=true;trustServerCertificate=true"
    }
    if (-not $env:APPFORGE_DB_USERNAME) {
        $u = Read-Host 'DB username [empro_trainee]'
        $env:APPFORGE_DB_USERNAME = if ($u) { $u } else { 'empro_trainee' }
    }
    if (-not $env:APPFORGE_DB_PASSWORD) { $env:APPFORGE_DB_PASSWORD = Read-Secret 'DB password' }
} else {
    Write-Host 'Database: local H2 files (SQL Server is off; use -UseMssql to switch back).'
}
$ActiveProfiles = if ($UseMssql -and $SpringProfile -eq 'local') { 'local,mssql' } else { $SpringProfile }

if ($Services -contains 'identity' -and -not $env:APPFORGE_ADMIN_PASSWORD) {
    Write-Host 'First run only: an "admin" user is created if tenant "default" has no users.' -ForegroundColor DarkGray
    $env:APPFORGE_ADMIN_PASSWORD = Read-Secret 'Admin password to create (8+ chars, letters and digits; Enter to skip)'
}

if (-not $env:APPFORGE_ENCRYPTION_KEY) {
    $keyDir = Join-Path $env:USERPROFILE '.appforge'
    $keyFile = Join-Path $keyDir 'encryption.key'
    if (-not (Test-Path $keyFile)) {
        New-Item -ItemType Directory -Force $keyDir | Out-Null
        $bytes = New-Object byte[] 32
        [Security.Cryptography.RandomNumberGenerator]::Create().GetBytes($bytes)
        Set-Content -Path $keyFile -Value ([Convert]::ToBase64String($bytes)) -Encoding ascii -NoNewline
        Write-Host "Generated encryption key at $keyFile (keep it; back it up)." -ForegroundColor Yellow
    }
    $env:APPFORGE_ENCRYPTION_KEY = (Get-Content $keyFile -Raw).Trim()
}

# The gateway and identity-service must share one JWT secret; locally it is generated once, outside the repository.
if ($SpringProfile -eq 'local' -and -not $env:APPFORGE_JWT_SECRET) {
    $jwtFile = Join-Path $env:USERPROFILE '.appforge/jwt.secret'
    if (-not (Test-Path $jwtFile)) {
        New-Item -ItemType Directory -Force (Split-Path $jwtFile) | Out-Null
        $bytes = New-Object byte[] 48
        [Security.Cryptography.RandomNumberGenerator]::Create().GetBytes($bytes)
        Set-Content -Path $jwtFile -Value ([Convert]::ToBase64String($bytes)) -Encoding ascii -NoNewline
    }
    $env:APPFORGE_JWT_SECRET = (Get-Content $jwtFile -Raw).Trim()
}

if ($SpringProfile -ne 'local' -and -not $env:APPFORGE_JWT_SECRET) {
    $env:APPFORGE_JWT_SECRET = Read-Secret 'JWT secret (min 32 chars, same for all services)'
    if ($env:APPFORGE_JWT_SECRET.Length -lt 32) { throw 'JWT secret must be at least 32 characters.' }
}

# ---------- 3. Start backend services ----------
$started = @()
foreach ($svc in $Services) {
    $port = $Ports[$svc]
    $dir = Join-Path $Root "backend\$svc-service\$svc-service"
    if (-not (Test-Path (Join-Path $dir 'mvnw.cmd'))) { Write-Warning "$svc-service not found at $dir, skipped."; continue }
    if (Test-PortInUse $port) { Write-Warning "Port $port already in use, $svc-service seems to be running. Skipped."; continue }

    $cmd = "`$host.UI.RawUI.WindowTitle = 'AppForge $svc :$port'; Set-Location -LiteralPath '$dir'; " +
           "& .\mvnw.cmd spring-boot:run '-Dspring-boot.run.profiles=$ActiveProfiles'"
    Start-Process powershell -ArgumentList '-NoExit', '-NoProfile', '-Command', $cmd -WorkingDirectory $dir | Out-Null
    Write-Host ("  started  {0,-12} http://localhost:{1}" -f $svc, $port)
    $started += $svc
}

# ---------- 4. Wait for health ----------
if ($started) {
    Write-Host "`nWaiting for services to report UP (first run downloads dependencies and can take several minutes)..." -ForegroundColor Cyan
    $pending = [System.Collections.Generic.List[string]]::new()
    $started | ForEach-Object { $pending.Add($_) }
    $deadline = (Get-Date).AddSeconds($HealthTimeoutSeconds)
    while ($pending.Count -gt 0 -and (Get-Date) -lt $deadline) {
        foreach ($svc in @($pending)) {
            try {
                $h = Invoke-RestMethod -Uri "http://localhost:$($Ports[$svc])/actuator/health" -TimeoutSec 3
                if ($h.status -eq 'UP') {
                    Write-Host ("  UP       {0,-12} http://localhost:{1}/swagger-ui.html" -f $svc, $Ports[$svc]) -ForegroundColor Green
                    $pending.Remove($svc) | Out-Null
                }
            } catch { }
        }
        if ($pending.Count -gt 0) { Start-Sleep -Seconds 5 }
    }
    foreach ($svc in $pending) {
        Write-Warning "$svc-service is not UP after $HealthTimeoutSeconds s. Check its window (DB connection? port?)."
    }
}

# ---------- 5. Frontend ----------
if (-not $SkipFrontend) {
    $fe = Join-Path $Root 'frontend'
    if (Test-PortInUse 4200) {
        Write-Warning 'Port 4200 already in use, frontend seems to be running.'
    } else {
        $install = if (-not (Test-Path (Join-Path $fe 'node_modules'))) { 'npm install; ' } else { '' }
        $cmd = "`$host.UI.RawUI.WindowTitle = 'AppForge frontend :4200'; Set-Location -LiteralPath '$fe'; ${install}npm start"
        Start-Process powershell -ArgumentList '-NoExit', '-NoProfile', '-Command', $cmd -WorkingDirectory $fe | Out-Null
        Write-Host "`nFrontend starting on http://localhost:4200 ..." -ForegroundColor Cyan
        $deadline = (Get-Date).AddSeconds(180)
        while ((Get-Date) -lt $deadline -and -not (Test-PortInUse 4200)) { Start-Sleep -Seconds 3 }
        if (Test-PortInUse 4200) { Start-Process 'http://localhost:4200' }
        else { Write-Warning 'Frontend did not open port 4200 yet; check its window.' }
    }
}

Write-Host "`nDone. Log in at http://localhost:4200 as 'admin' (tenant 'default'). Stop everything with .\stop-all.ps1`n" -ForegroundColor Cyan

