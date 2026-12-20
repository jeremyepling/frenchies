#Requires -Version 7.0
# Reopen one disposable, isolated 1.21.1 NeoForge world. No clients or desktop input.
param(
    [switch]$Offline,
    [ValidateRange(200, 72000)][int]$EnduranceTicks,
    [switch]$ExerciseCatchUp
)

$ErrorActionPreference = 'Stop'
if ($ExerciseCatchUp -and !$EnduranceTicks) { throw '-ExerciseCatchUp requires -EnduranceTicks' }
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
    'spawn-protection=0', 'view-distance=3', 'simulation-distance=3', 'max-players=2', 'white-list=true'
) | Set-Content -LiteralPath (Join-Path $server 'server.properties')

Push-Location -LiteralPath $checkout
try {
    Write-Host "Create cargo restart world and logs in $root"
    $options = @('--console=plain', '-PwithCreate=true', '-PmultiplayerScenario=cargo',
        "-PdeliveryTestId=$runId", "-PdeliveryTestPort=$port")
    if ($Offline) { $options += '--offline' }
    if ($EnduranceTicks) {
        $parent = Get-Item -LiteralPath $checkout
        while ($parent -and !(Test-Path -LiteralPath (Join-Path $parent.FullName 'workspace/tools/playtest/world_recipe.py'))) {
            $parent = $parent.Parent
        }
        if (!$parent) { throw 'Install minecraft-workspace to use Field Day archives.' }
        $workspace = Join-Path $parent.FullName 'workspace'
        $archive = Join-Path $workspace 'manual-playtests/frenchies-field-day/Base-1.21.1.zip'
        $world = Join-Path $server 'world'
        python -B "$workspace/tools/playtest/world_recipe.py" $archive $world --minecraft 1.21.1 --loader neoforge `
            --mods frenchies create sophisticatedbackpacks sophisticatedcore farmersdelight waystones balm
        if ($LASTEXITCODE) { throw "Could not copy Field Day from $archive" }
        $recipe = Get-Content -Raw "$world/world-recipe.json" | ConvertFrom-Json
        $yard = Get-Content -Raw "$PSScriptRoot/field_day/world.json" | ConvertFrom-Json
        $target = (Get-Content -Raw "$workspace/worlds/field-day.json" | ConvertFrom-Json).targets.'1.21.1'
        if ($recipe.id -ne $yard.id -or $recipe.loaderVersion -ne $target.neoforge -or
            $recipe.createSha512 -ne $target.createSha512) { throw 'Wrong Field Day recipe or Create build' }
        foreach ($jar in $yard.jars) {
            if (@($recipe.installedJars -like $jar).Count -ne 1) { throw "Expected $jar in Field Day" }
        }
        $options += '-PwithSophisticatedBackpacks=true', '-PwithWaystones=true', '-PfarmersDelight=true'
        Set-Content -LiteralPath "$root/endurance-ticks" -Value $EnduranceTicks
        if ($ExerciseCatchUp) { Set-Content -LiteralPath "$root/exercise-catch-up" -Value 1 }
        Set-Content -LiteralPath "$root/create-sha512" -Value $target.createSha512
        Write-Host "Field Day $($recipe.installedJars) with Frenchies replaced by checkout sources, $EnduranceTicks ticks per phase"
    }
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
