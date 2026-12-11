#Requires -Version 7.0
[CmdletBinding()]
param(
    [Parameter(Mandatory)][string]$SourceWorld,
    [Parameter(Mandatory)][string]$CreateAssetsJar,
    [switch]$Offline
)

$ErrorActionPreference = 'Stop'
$PSNativeCommandUseErrorActionPreference = $false
$checkout = Split-Path $PSScriptRoot -Parent
$source = (Resolve-Path -LiteralPath $SourceWorld).Path
$assets = (Resolve-Path -LiteralPath $CreateAssetsJar).Path
$sourceLevel = Join-Path $source 'level.dat'
if (!(Test-Path -LiteralPath $sourceLevel -PathType Leaf)) { throw "Missing level.dat in $source" }
if ((Get-Item -LiteralPath $source).Attributes.HasFlag([IO.FileAttributes]::ReparsePoint) -or
        (Get-ChildItem -LiteralPath $source -Recurse -Force -Attributes ReparsePoint | Select-Object -First 1)) {
    throw 'Choose a self-contained closed save without links or junctions.'
}

$id = [guid]::NewGuid().ToString('N')
$run = Join-Path $checkout "versions/26.3-neoforge/.tmp/create-conductor-capture/$id"
if ($run.StartsWith($source + [IO.Path]::DirectorySeparatorChar, [StringComparison]::OrdinalIgnoreCase)) {
    throw 'The capture directory cannot be inside the source save.'
}
$world = Join-Path $run 'saves/playtest'
[IO.Directory]::CreateDirectory($world) | Out-Null
$lock = $null
try {
    $sourceLock = Join-Path $source 'session.lock'
    if (Test-Path -LiteralPath $sourceLock) {
        try { $lock = [IO.File]::Open($sourceLock, 'Open', 'Read', 'Read') }
        catch [IO.IOException] { throw "Close the source world before copying it: $source" }
    }
    $originalHash = (Get-FileHash -LiteralPath $sourceLevel).Hash
    & robocopy $source $world /E /XJ /XF session.lock /R:0 /W:0 /NFL /NDL /NJH /NJS /NP | Out-Null
    if ($LASTEXITCODE -ge 8) { throw "Could not copy $source into $world (robocopy exit $LASTEXITCODE)." }
    if ((Get-FileHash -LiteralPath (Join-Path $world 'level.dat')).Hash -ne $originalHash) {
        throw 'The source save changed during the copy.'
    }
} finally {
    if ($lock) { $lock.Dispose() }
}
$providerDirectory = [IO.Directory]::CreateDirectory((Join-Path $run 'create_original'))
Copy-Item -LiteralPath $assets -Destination $providerDirectory.FullName
$configDirectory = [IO.Directory]::CreateDirectory((Join-Path $run 'config'))
Set-Content -LiteralPath (Join-Path $configDirectory.FullName 'neoforge-client.toml') -Value 'showLoadWarnings = false'
(Get-Content -LiteralPath (Join-Path $checkout 'dev/options-template.txt')) -replace
    '^pauseOnLostFocus:.*','pauseOnLostFocus:false' | Set-Content -LiteralPath (Join-Path $run 'options.txt')

$log = Join-Path $run 'capture.log'
Write-Host "Create conductor capture directory $run"
$options = @('--console=plain')
if ($Offline) { $options += '--offline' }
Push-Location -LiteralPath $checkout
try {
    & .\gradlew.bat @options -PwithCreate=true "-PcreateConductorCaptureId=$id" ':26.3-neoforge:runCreateConductorCapture' *> $log
    $resultPath = Join-Path $run 'capture.result'
    $result = if (Test-Path -LiteralPath $resultPath) { (Get-Content -Raw -LiteralPath $resultPath).Trim() } else { 'Missing client result' }
    if ($LASTEXITCODE -ne 0 -or $result -ne 'CAPTURED') {
        throw "Create conductor capture failed ($result). See $log"
    }
    Write-Host "Captured wolf and Frenchie frames before, during, and after a schedule in $(Join-Path $run 'screenshots')"
} finally { Pop-Location }
