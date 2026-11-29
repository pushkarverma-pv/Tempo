param(
    [string]$TomcatHome = 'C:\tomcat',
    [int]$Port = 8080
)

$ErrorActionPreference = 'Stop'
$ProjectRoot = Split-Path -Parent $PSScriptRoot
$WarFile = Join-Path $ProjectRoot 'target\tempo.war'
$Webapps = Join-Path $TomcatHome 'webapps'
$ShutdownBat = Join-Path $TomcatHome 'bin\shutdown.bat'
$StartupBat = Join-Path $TomcatHome 'bin\startup.bat'
$AppUrl = "http://localhost:$Port/tempo/"

if (-not (Test-Path $StartupBat)) {
    throw "Tomcat startup script not found: $StartupBat"
}
$env:CATALINA_HOME = $TomcatHome
$env:CATALINA_BASE = $TomcatHome

Push-Location $ProjectRoot
try {
    Write-Host 'Building Tempo...'
    & mvn clean package
    if ($LASTEXITCODE -ne 0) {
        throw "Maven package failed with exit code $LASTEXITCODE"
    }
    if (-not (Test-Path $WarFile)) {
        throw "Expected WAR was not created: $WarFile"
    }

    $listener = Get-NetTCPConnection -LocalPort $Port -State Listen -ErrorAction SilentlyContinue
    if ($listener) {
        if (Test-Path $ShutdownBat) {
            Write-Host "Stopping Tomcat before redeployment on port $Port..."
            & $ShutdownBat
            $stopDeadline = (Get-Date).AddSeconds(30)
            do {
                Start-Sleep -Seconds 1
                $listener = Get-NetTCPConnection -LocalPort $Port -State Listen -ErrorAction SilentlyContinue
            } while ($listener -and (Get-Date) -lt $stopDeadline)
        }
        if ($listener) {
            $owners = $listener | ForEach-Object {
                $process = Get-CimInstance Win32_Process -Filter "ProcessId = $($_.OwningProcess)" -ErrorAction SilentlyContinue
                "PID $($_.OwningProcess): $($process.Name) $($process.CommandLine)"
            }
            throw "Port $Port is still occupied; refusing to overwrite the running service. $($owners -join '; ')"
        }
    }

    foreach ($oldDeployment in @((Join-Path $Webapps 'tempo'), (Join-Path $Webapps 'tempo.war'))) {
        if (Test-Path $oldDeployment) {
            Remove-Item -LiteralPath $oldDeployment -Recurse -Force
        }
    }
    Copy-Item -LiteralPath $WarFile -Destination $Webapps

    Write-Host 'Starting Tomcat...'
    & $StartupBat

    Write-Host "Waiting up to 60 seconds for $AppUrl ..."
    $deadline = (Get-Date).AddSeconds(60)
    $ready = $false
    while ((Get-Date) -lt $deadline) {
        try {
            $response = Invoke-WebRequest -Uri $AppUrl -UseBasicParsing -TimeoutSec 5
            if ($response.StatusCode -eq 200) {
                $ready = $true
                break
            }
        } catch {
            Start-Sleep -Seconds 2
        }
    }

    if (-not $ready) {
        Write-Host "Tempo did not return HTTP 200 within 60 seconds. Recent Tomcat logs:"
        $logs = Get-ChildItem (Join-Path $TomcatHome 'logs') -File -ErrorAction SilentlyContinue |
            Where-Object { $_.Name -match '^(catalina|localhost)\..*\.log$' } |
            Sort-Object LastWriteTime -Descending |
            Select-Object -First 4
        foreach ($logFile in $logs) {
            Write-Host "`n--- $($logFile.FullName) ---"
            Get-Content -LiteralPath $logFile.FullName -Tail 100
        }
        throw "Tempo is unavailable at $AppUrl"
    }

    Write-Host "Tempo is ready: $AppUrl"
    Start-Process $AppUrl
} finally {
    Pop-Location
}
