#Requires -Version 7.0
# Reopen one disposable, isolated 1.21.1 NeoForge world. No clients or desktop input.
param([switch]$Offline)

$ErrorActionPreference = 'Stop'
$checkout = Split-Path $PSScriptRoot -Parent
$runId = [guid]::NewGuid().ToString('N')
$root = Join-Path $checkout "versions/1.21.1-neoforge/.tmp/cargo-multiplayer/$runId"
$server = Join-Path $root 'server'
[IO.Directory]::CreateDirectory($server) | Out-Null
$listener = [Net.Sockets.TcpListener]::new([Net.IPAddress]::Loopback, 0)
$listener.Start()
$port = $listener.LocalEndpoint.Port
$listener.Stop()
@(
    'server-ip=127.0.0.1', "server-port=$port", 'online-mode=false', 'enforce-secure-profile=false',
    'level-name=world', 'level-type=minecraft:flat', 'level-seed=1234', 'generate-structures=false',
    'difficulty=peaceful', 'spawn-monsters=false', 'gamemode=survival',
    'spawn-protection=0', 'view-distance=3', 'simulation-distance=3', 'max-players=1', 'white-list=true'
) | Set-Content -LiteralPath (Join-Path $server 'server.properties')

Push-Location -LiteralPath $checkout
try {
    Write-Host "Create cargo restart world and logs in $root"
    $options = @('--console=plain', '-PwithCreate=true', '-PmultiplayerScenario=cargo',
        "-PdeliveryTestId=$runId", "-PdeliveryTestPort=$port")
    if ($Offline) { $options += '--offline' }
    foreach ($phase in 1, 2) {
        Set-Content -LiteralPath (Join-Path $root 'phase') -Value $phase
        $log = Join-Path $root "phase-$phase.log"
        $result = Join-Path $root "phase-$phase.result"
        & .\gradlew.bat @options ':1.21.1-neoforge:runDeliveryServer' *> $log
        if ($LASTEXITCODE -ne 0 -or !(Test-Path -LiteralPath $result)) {
            throw "Cargo phase $phase did not complete. See $log"
        }
        $outcome = Get-Content -Raw -LiteralPath $result
        if (!$outcome.StartsWith('PASS ')) { throw "$outcome. See $log" }
        Write-Host $outcome
    }
} finally {
    Pop-Location
}
