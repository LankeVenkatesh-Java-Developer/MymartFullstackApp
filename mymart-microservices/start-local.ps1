# Start all MyMart services locally (infra via docker-compose must be running:
#   docker compose up -d mysql kafka zookeeper)
# Usage:  powershell -File start-local.ps1
# Logs:   logs/<service>.log   PIDs: logs/<service>.pid

$ErrorActionPreference = "Stop"
$root = $PSScriptRoot
Set-Location $root

$java = "C:\Program Files\Java\jdk-25.0.5.1\bin\java.exe"
if (-not (Test-Path $java)) { $java = "java" }

New-Item -ItemType Directory -Force -Path "$root\logs" | Out-Null

# ---- Shared env ----
$env:DB_PASSWORD = "root"
$env:JWT_SECRET = "dev-only-jwt-secret-0123456789abcdef0123456789abcdef0123456789abcdef"
$env:INTERNAL_SERVICE_TOKEN = "dev-internal-token-0123456789abcdef"
$env:CORS_ALLOWED_ORIGINS = "http://localhost:5173"
$env:FRONTEND_URL = "http://localhost:5173"
$env:ADMIN_INIT_EMAIL = "admin@mymart.com"
$env:ADMIN_INIT_PASSWORD = "admin123"
$env:PAYMENT_DEFAULT_GATEWAY = "sandbox"
$env:KAFKA_BOOTSTRAP_SERVERS = "localhost:9092"

function Start-Service([string]$name, [string]$db) {
    $jar = "$root\$name\target\$name-1.0.0.jar"
    if (-not (Test-Path $jar)) { Write-Host "SKIP $name - jar not found"; return }
    if ($db) { $env:DB_URL = "jdbc:mysql://localhost:3307/$db`?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC&createDatabaseIfNotExist=true" }
    else { Remove-Item Env:DB_URL -ErrorAction SilentlyContinue }
    $out = "$root\logs\$name.log"
    $err = "$root\logs\$name.err.log"
    $p = Start-Process -FilePath $java -ArgumentList "-jar `"$jar`"" `
        -RedirectStandardOutput $out -RedirectStandardError $err `
        -WindowStyle Hidden -PassThru
    $p.Id | Out-File "$root\logs\$name.pid"
    Write-Host "STARTED $name (pid $($p.Id))"
}

function Wait-For([string]$url, [int]$timeoutSec = 120) {
    $deadline = (Get-Date).AddSeconds($timeoutSec)
    while ((Get-Date) -lt $deadline) {
        try { if ((Invoke-WebRequest -Uri $url -UseBasicParsing -TimeoutSec 3).StatusCode -eq 200) { return $true } }
        catch { Start-Sleep -Seconds 3 }
    }
    Write-Host "TIMEOUT waiting for $url"
    return $false
}

# ---- Phase 1: registry + config ----
Start-Service "service-registry" $null
if (-not (Wait-For "http://localhost:8761/actuator/health" 120)) { exit 1 }
Start-Service "config-server" $null
if (-not (Wait-For "http://localhost:8888/actuator/health" 60)) { Write-Host "config-server slow, continuing anyway" }

# ---- Phase 2: gateway + consolidated business services ----
Start-Service "api-gateway" $null
Start-Service "identity-service" "mymart_identity_db"
Start-Service "catalog-service" "mymart_catalog_db"
Start-Service "commerce-service" "mymart_commerce_db"
Start-Service "platform-service" "mymart_platform_db"

Write-Host "`nAll services launched. Gateway: http://localhost:8080  Eureka: http://localhost:8761"
Write-Host "Check logs in $root\logs"
