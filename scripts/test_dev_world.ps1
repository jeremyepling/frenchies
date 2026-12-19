#Requires -Version 7.0
# Run Minecraft clients against fresh copies of a closed save. Each scenario has its own copy.
[CmdletBinding(DefaultParameterSetName = 'Selected')]
param(
    [ValidateSet('1.21.1', '26.1.2', '26.3', '26.4', '26.4.1')]
    [string]$Target = '26.1.2',
    [Parameter(ParameterSetName = 'Selected', Position = 0)]
    [ValidateSet('frenchie', 'frontpack', 'companions', 'delivery', 'weather', 'rest', 'adventure', 'adventureflight', 'adventurenether', 'adventureend', 'toycharge', 'ownermenu', 'backpack', 'workshop', 'kitchen', 'exercisewheel')]
    [string[]]$Scenario,
    [Parameter(ParameterSetName = 'Full')]
    [switch]$All,
    [string]$SourceWorld,
    [Alias('CuriosJar')][string[]]$AccessoryJar,
    [string]$CreateAssetsJar,
    [switch]$Offline
)

$ErrorActionPreference = 'Stop'
$PSNativeCommandUseErrorActionPreference = $false
if ($All) {
    $Scenario = @('frenchie', 'frontpack', 'companions', 'delivery', 'weather', 'rest', 'adventure', 'adventureflight', 'toycharge', 'ownermenu')
} elseif (!$Scenario) {
    throw 'Choose a client scenario, e.g. -Scenario delivery, or use -All for the full gameplay suite.'
}
$checkout = Split-Path $PSScriptRoot -Parent
if ($Target -eq '1.21.1') {
    if ($All) { $Scenario = @($Scenario | Where-Object { $_ -ne 'adventureflight' }) }
    elseif ('adventureflight' -in $Scenario) { throw 'The Happy Ghast flight scenario requires Minecraft 26.1.2 or later.' }
}
$targetDir = Join-Path $checkout "versions/${Target}-neoforge"
$project = ":${Target}-neoforge"
$runId = [guid]::NewGuid().ToString('N')
$runRoot = Join-Path $targetDir ".tmp/world-playtests/$runId"
$base = $null
if (!$SourceWorld -or $SourceWorld.EndsWith('.zip')) {
    $parent = Get-Item -LiteralPath $checkout
    while ($parent -and !(Test-Path -LiteralPath (Join-Path $parent.FullName 'workspace/tools/playtest/world_recipe.py'))) {
        $parent = $parent.Parent
    }
    if ($parent) {
        $workspace = Join-Path $parent.FullName 'workspace'
        $yard = Join-Path $workspace 'manual-playtests/frenchies-field-day'
        if (!$SourceWorld -and !$AccessoryJar -and !$CreateAssetsJar) {
            $base = Join-Path $yard "Base-$Target-neoforge.zip"
            if ($Target -eq '1.21.1' -and !(Test-Path -LiteralPath $base)) {
                $base = Join-Path $yard 'Base-1.21.1.zip'
            }
            if (Test-Path -LiteralPath $base) { $SourceWorld = $base }
        }
    }
    if ($SourceWorld) {
        if (!$parent) { throw 'Install minecraft-workspace to use Field Day archives.' }
        $source = Join-Path $runRoot 'baseline'
        python -B "$workspace/tools/playtest/world_recipe.py" $SourceWorld $source --minecraft $Target --loader neoforge
        if ($LASTEXITCODE) { throw "Cannot load Field Day archive $SourceWorld" }
        $receipt = Get-Content -Raw -LiteralPath "$source/world-recipe.json" | ConvertFrom-Json
        if (!$AccessoryJar -and $SourceWorld -eq $base -and $Target -eq '1.21.1') {
            $AccessoryJar = @(Get-ChildItem -LiteralPath "$yard/server/mods" -Filter '*.jar' -File |
                Where-Object { $_.Name -in $receipt.installedJars -and $_.Name -notlike 'frenchies-*' } |
                Select-Object -ExpandProperty FullName)
        }
        $provided = @($AccessoryJar | ForEach-Object { if ($_) { Split-Path $_ -Leaf } })
        foreach ($jar in $receipt.installedJars) {
            if ($jar -notlike 'frenchies-*' -and $jar -notin $provided) { throw "Supply $jar with -AccessoryJar for this baseline." }
        }
        $SourceWorld = $source
    }
}
if (!$SourceWorld) {
    $SourceWorld = Join-Path $targetDir "run/client-$(Split-Path $checkout -Leaf)/saves/dev"
}
$world = (Resolve-Path -LiteralPath $SourceWorld).Path
$accessories = @($AccessoryJar | Where-Object { $_ } | ForEach-Object { (Resolve-Path -LiteralPath $_).Path })
if ($Scenario -contains 'workshop' -or $Scenario -contains 'exercisewheel') {
    if (!$CreateAssetsJar) { throw 'The workshop scenario needs -CreateAssetsJar pointing to the official Create 1.21.1 asset jar.' }
    $CreateAssetsJar = (Resolve-Path -LiteralPath $CreateAssetsJar).Path
}
$level = Join-Path $world 'level.dat'
if (!(Test-Path -LiteralPath $level -PathType Leaf)) { throw "Missing level.dat in $world" }
if (@($Scenario | Sort-Object -Unique).Count -ne $Scenario.Count) { throw 'Select each scenario only once.' }
if ($runRoot.StartsWith($world + [IO.Path]::DirectorySeparatorChar, [StringComparison]::OrdinalIgnoreCase)) {
    throw 'The test output cannot be inside the source save.'
}
if ((Get-Item -LiteralPath $world).Attributes.HasFlag([IO.FileAttributes]::ReparsePoint) -or
        (Get-ChildItem -LiteralPath $world -Recurse -Force -Attributes ReparsePoint | Select-Object -First 1)) {
    throw 'Choose a self-contained save without symbolic links or junctions.'
}
$options = @('--console=plain')
if ($Offline) { $options += '--offline' }
$hash = (Get-FileHash -LiteralPath $level).Hash
Write-Host "Minecraft target: $Target"
Write-Host "Source save: $world"
Write-Host "Test worlds, logs and results: $runRoot"

Push-Location -LiteralPath $checkout
try {
    $lock = $null
    try {
        $lockPath = Join-Path $world 'session.lock'
        if (Test-Path -LiteralPath $lockPath) {
            try { $lock = [IO.File]::Open($lockPath, 'Open', 'Read', 'Read') }
            catch [IO.IOException] { throw "Close the source world before copying it: $world" }
        }
        foreach ($name in $Scenario) {
            $gameDir = Join-Path $runRoot $name
            $copy = Join-Path $gameDir 'saves/playtest'
            [IO.Directory]::CreateDirectory($copy) | Out-Null
            if ($accessories.Count) {
                $mods = [IO.Directory]::CreateDirectory((Join-Path $gameDir 'mods'))
                Copy-Item -LiteralPath $accessories -Destination $mods.FullName
            }
            if ($name -in 'workshop', 'exercisewheel') {
                $assets = [IO.Directory]::CreateDirectory((Join-Path $gameDir 'create_original'))
                Copy-Item -LiteralPath $CreateAssetsJar -Destination $assets.FullName
            }
            if (($accessories.Count -and $Target -eq '26.3') -or $name -in 'workshop', 'exercisewheel') {
                # Preserve provider warnings in the log while keeping Quick Play unattended.
                $config = [IO.Directory]::CreateDirectory((Join-Path $gameDir 'config'))
                Set-Content -LiteralPath (Join-Path $config.FullName 'neoforge-client.toml') -Value 'showLoadWarnings = false'
            }
            & robocopy $world $copy /E /XJ /XF session.lock /R:0 /W:0 /NFL /NDL /NJH /NJS /NP | Out-Null
            if ($LASTEXITCODE -ge 8) { throw "Could not copy $world into $copy (robocopy exit $LASTEXITCODE)." }
            if ((Get-FileHash -LiteralPath (Join-Path $copy 'level.dat')).Hash -ne $hash) {
                throw 'Source save changed during the copy.'
            }
            Set-Content -LiteralPath (Join-Path $gameDir '.frenchies-playtest') -Value $name
            $gameOptions = (Get-Content -LiteralPath 'dev/options-template.txt') -replace '^pauseOnLostFocus:.*','pauseOnLostFocus:false'
            $gameOptions | Set-Content -LiteralPath (Join-Path $gameDir 'options.txt')
        }
    } finally { if ($lock) { $lock.Dispose() } }

    $failed = @()
    foreach ($name in $Scenario) {
        $gameDir = Join-Path $runRoot $name
        $phases = if ($name -in 'frenchie', 'companions', 'weather', 'rest', 'adventure', 'adventureflight', 'adventurenether', 'adventureend', 'toycharge', 'ownermenu', 'backpack', 'kitchen') { @(1) } else { @(1, 2) }
        $scenarioOptions = @($options)
        if ($name -in 'backpack', 'workshop') {
            $scenarioOptions += '-PwithSophisticatedBackpacks'
        }
        if ($name -in 'workshop', 'exercisewheel') { $scenarioOptions += '-PwithCreate=true' }
        if ($name -eq 'kitchen') { $scenarioOptions += '-PfarmersDelight=true' }
        foreach ($phase in $phases) {
            Write-Host "Launching $name phase $phase ..."
            $log = Join-Path $gameDir "phase-$phase.log"
            & .\gradlew.bat @scenarioOptions "-PplaytestId=$runId" "-PplaytestScenario=$name" "-PplaytestPhase=$phase" "${project}:runWorldPlaytest" *> $log
            $exitCode = $LASTEXITCODE
            $resultPath = Join-Path $gameDir "phase-$phase.result"
            $result = if (Test-Path -LiteralPath $resultPath) { (Get-Content -Raw -LiteralPath $resultPath).Trim() } else { 'Missing client result' }
            Write-Host "$name phase $phase (Gradle $exitCode): $result  $log"
            if ($exitCode -ne 0 -or $result -ne 'PASS') {
                $failed += "$name phase $phase"
                break
            }
        }
    }
    if ($failed.Count) { throw "Failed playtests: $($failed -join ', '). Logs: $runRoot" }
} finally { Pop-Location }
