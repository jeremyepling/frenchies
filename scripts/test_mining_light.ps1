#Requires -Version 7
[CmdletBinding()]
param(
    [Parameter(Mandatory)][ValidateSet('1.21.1', '26.1.2', '26.3', '26.4.1')][string]$Target,
    [Parameter(Mandatory)][ValidateSet('fabric', 'neoforge')][string]$Loader,
    [Parameter(Mandatory)][string]$Evidence,
    [ValidateSet('sodium')][string]$Renderer,
    [string]$RendererJar,
    [switch]$Offline
)

$ErrorActionPreference = 'Stop'
$checkout = Split-Path $PSScriptRoot -Parent
$parent = Get-Item -LiteralPath $checkout
while ($parent -and !(Test-Path -LiteralPath (Join-Path $parent.FullName 'workspace/Invoke-MinecraftCheck.ps1'))) {
    $parent = $parent.Parent
}
if (!$parent) { throw 'Install the shared Minecraft workspace to run the protected mining-light client.' }
$guard = Join-Path $parent.FullName 'workspace/Invoke-MinecraftCheck.ps1'
$targetDir = Join-Path $checkout "versions/$Target-$Loader"
$serverDir = if ($Loader -eq 'fabric') { 'gameTestServer' } else { "gameTestServer-$(Split-Path $checkout -Leaf)" }
$worldDir = if ($Loader -eq 'neoforge' -and $Target -ne '1.21.1') { 'gametestserver/gametestworld' } else { 'world' }
$world = Join-Path $targetDir "run/$serverDir/$worldDir"
$runId = [guid]::NewGuid().ToString('N')
$gameDir = Join-Path $targetDir ".tmp/world-playtests/$runId/mininglight"
$options = @('--console=plain')
if ($Offline) { $options += '--offline' }

# Keep the checkout locked between creating the exact-version save and opening its disposable copy.
& $guard -Kind ScriptedClient -Checkout $checkout -Run {
    .\gradlew.bat @options "-PskipPlaytestSync" "-PgameTestFilter=frenchies:dog_treat_registration" ":${Target}-${Loader}:runGameTestServer"
    if ($LASTEXITCODE) { throw 'Could not prepare the native mining-light fixture world.' }
    try {
        $extra = @{}
        if ($RendererJar) {
            $extra.AccessoryJar = $RendererJar
            $env:FRENCHIES_TEST_RENDERER = 'sodium'
        } elseif ($Renderer) {
            $extra.WithSodium = $true
            $env:FRENCHIES_TEST_RENDERER = $Renderer
        }
        & "$PSScriptRoot/test_dev_world.ps1" -Scenario mininglight -RunId $runId -Target $Target -Loader $Loader -SourceWorld $world -Offline:$Offline @extra
    } finally {
        foreach ($name in @('phase-1.log', 'phase-1.result', 'logs/latest.log', 'screenshots')) {
            $path = Join-Path $gameDir $name
            if (Test-Path -LiteralPath $path) { Copy-Item -LiteralPath $path -Destination $Evidence -Recurse }
        }
    }
}
