#Requires -Version 7.0
# Run Minecraft clients against fresh copies of a closed save. Each scenario has its own copy.
[CmdletBinding(DefaultParameterSetName = 'Selected')]
param(
    [ValidateSet('1.21.1', '26.1.2', '26.3', '26.4.1')]
    [string]$Target = '26.3',
    [ValidateSet('fabric', 'neoforge')][string]$Loader = 'fabric',
    [switch]$PrepareOnly,
    [Parameter(ParameterSetName = 'Selected', Position = 0)]
    [ValidateSet('frenchie', 'frontpack', 'companions', 'delivery', 'weather', 'rest', 'adventure', 'adventureswim', 'adventurecarried', 'adventureflight', 'adventurenether', 'adventureend', 'outfitfit', 'outfitreview', 'scarfreview', 'toycharge', 'ownermenu', 'backpack', 'kitchen', 'mininglight', 'couriermedia')]
    [string[]]$Scenario,
    [Parameter(ParameterSetName = 'Full')]
    [switch]$All,
    [string]$SourceWorld,
    [Alias('CuriosJar')][string[]]$AccessoryJar,
    [string[]]$AccessoryProvider,
    [switch]$Offline,
    [switch]$WithSodium,
    [ValidatePattern('^[a-f0-9]{32}$')][string]$RunId = [guid]::NewGuid().ToString('N')
)

$ErrorActionPreference = 'Stop'
$PSNativeCommandUseErrorActionPreference = $false
if ($IsWindows -and !$PrepareOnly -and (
        $env:MINECRAFT_PLAYTEST_INPUT -cne 'hidden' -or $env:ALSOFT_DRIVERS -cne 'null' -or
        $env:JAVA_TOOL_OPTIONS -cnotmatch '(?:^|\s)"-javaagent:[^"]+[\\/]mouse\.jar=hidden"(?:\s|$)')) {
    throw 'Run through workspace/Invoke-MinecraftCheck.ps1 -Kind ScriptedClient with the hidden input and audio guard.'
}
if ($All) {
    $Scenario = @('frenchie', 'frontpack', 'companions', 'delivery', 'weather', 'rest', 'adventure', 'adventureswim', 'adventurecarried', 'adventureflight', 'toycharge', 'ownermenu')
} elseif (!$Scenario) {
    throw 'Choose a client scenario, e.g. -Scenario delivery, or use -All for the full gameplay suite.'
}
$checkout = Split-Path $PSScriptRoot -Parent
# Keep the existing Create yard, accessory profiles and Sophisticated Backpacks on NeoForge.
if (!$PSBoundParameters.ContainsKey('Loader') -and ($AccessoryJar -or 'curios' -in $AccessoryProvider -or 'baubles' -in $AccessoryProvider -or 'backpack' -in $Scenario -or ($Target -eq '1.21.1' -and 'trinkets' -notin $AccessoryProvider))) {
    $Loader = 'neoforge'
}
$Loader = $Loader.ToLowerInvariant()
if ($WithSodium -and ($Scenario.Count -ne 1 -or $Scenario[0] -ne 'mininglight')) {
    throw 'Select only mininglight with -WithSodium.'
}
if ('couriermedia' -in $Scenario -and ($Target -ne '26.3' -or $Loader -ne 'fabric')) {
    throw 'The courier recording uses Minecraft 26.3 Fabric.'
}
if ('outfitreview' -in $Scenario -and ($Target -ne '26.3' -or $Loader -ne 'fabric')) {
    throw 'The outfit review scenario uses Minecraft 26.3 Fabric.'
}
if ('scarfreview' -in $Scenario -and ($Target -ne '26.3' -or $Loader -ne 'fabric')) {
    throw 'The scarf review scenario uses Minecraft 26.3 Fabric.'
}
if ($AccessoryProvider -and 'frontpack' -notin $Scenario) { throw 'Select frontpack to test accessory providers.' }
function Get-ScenarioProviders([string]$Name, [string[]]$Jars) {
    $arguments = @()
    foreach ($id in $AccessoryProvider) { $arguments += '--provider', $id }
    foreach ($jar in $Jars) { $arguments += '--jar', $jar }
    $json = python -B "$PSScriptRoot/provider_matrix.py" client "$Target-$Loader" $Name @arguments
    if ($LASTEXITCODE) { throw "Cannot run $Name on $Target $Loader with the selected providers." }
    $json | ConvertFrom-Json
}
$plans = @{}
foreach ($name in $Scenario) { $plans[$name] = Get-ScenarioProviders $name }
if ($Target -eq '1.21.1') {
    if ($All) { $Scenario = @($Scenario | Where-Object { $_ -ne 'adventureflight' }) }
    elseif ('adventureflight' -in $Scenario) { throw 'The Happy Ghast flight scenario requires Minecraft 26.1.2 or later.' }
}
$targetDir = Join-Path $checkout "versions/$Target-$Loader"
$project = ":$Target-$Loader"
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
        if (!$SourceWorld -and !$AccessoryJar) {
            $base = Join-Path $yard "Base-$Target-$Loader-frenchies.zip"
            if (!(Test-Path -LiteralPath $base)) {
                $base = Join-Path $yard "Base-$Target-$Loader.zip"
            }
            if ($Target -eq '1.21.1' -and $Loader -eq 'neoforge' -and !(Test-Path -LiteralPath $base)) {
                $base = Join-Path $yard 'Base-1.21.1.zip'
            }
            if (Test-Path -LiteralPath $base) { $SourceWorld = $base }
        }
    }
    if ($SourceWorld) {
        if (!$parent) { throw 'Install minecraft-workspace to use Field Day archives.' }
        $source = Join-Path $runRoot 'baseline'
        $modFilter = @()
        if (!$AccessoryJar -and (Split-Path $SourceWorld -Leaf) -eq "Base-$Target-$Loader-frenchies.zip") {
            $modFilter = @('--mods', 'frenchies')
        }
        python -B "$workspace/tools/playtest/world_recipe.py" $SourceWorld $source --minecraft $Target --loader $Loader @modFilter
        if ($LASTEXITCODE) { throw "Cannot load Field Day archive $SourceWorld" }
        $receipt = Get-Content -Raw -LiteralPath "$source/world-recipe.json" | ConvertFrom-Json
        if (!$AccessoryJar -and $SourceWorld -eq $base -and $Target -eq '1.21.1' -and $Loader -eq 'neoforge') {
            $AccessoryJar = @(Get-ChildItem -LiteralPath "$yard/server/mods" -Filter '*.jar' -File |
                Where-Object { $_.Name -in $receipt.installedJars -and $_.Name -notlike 'frenchies-*' } |
                Select-Object -ExpandProperty FullName)
        }
        $provided = @($AccessoryJar | ForEach-Object { if ($_) { Split-Path $_ -Leaf } })
        foreach ($jar in $receipt.installedJars) {
            if ($Loader -eq 'fabric' -and $jar -like 'fabric-api-*.jar') { continue }
            if ($jar -notlike 'frenchies-*' -and $jar -notin $provided) { throw "Supply $jar with -AccessoryJar for this baseline." }
        }
        $SourceWorld = $source
    }
}
if (!$SourceWorld) {
    $client = if ($Loader -eq 'fabric') { 'client' } else { "client-$(Split-Path $checkout -Leaf)" }
    $SourceWorld = Join-Path $targetDir "run/$client/saves/dev"
}
$world = (Resolve-Path -LiteralPath $SourceWorld).Path
$accessories = @($AccessoryJar | Where-Object { $_ } | ForEach-Object { (Resolve-Path -LiteralPath $_).Path })
if ($accessories.Count) {
    foreach ($name in $Scenario) { $plans[$name] = Get-ScenarioProviders $name $accessories }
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
Write-Host "Minecraft target: $Target $Loader"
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
            if ($accessories.Count -and $Target -eq '26.3' -and $Loader -eq 'neoforge') {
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

    if ($PrepareOnly) {
        foreach ($name in $Scenario) { Join-Path $runRoot "$name/saves/playtest" }
        return
    }
    $failed = @()
    foreach ($name in $Scenario) {
        $gameDir = Join-Path $runRoot $name
        $phases = if ($name -in 'frenchie', 'companions', 'weather', 'rest', 'adventure', 'adventureswim', 'adventurecarried', 'adventureflight', 'adventurenether', 'adventureend', 'outfitfit', 'outfitreview', 'scarfreview', 'toycharge', 'ownermenu', 'backpack', 'kitchen', 'mininglight', 'couriermedia') { @(1) } else { @(1, 2) }
        $scenarioOptions = @($options) + $plans[$name].flags
        if ($WithSodium) { $scenarioOptions += '-PwithSodium=true', "-PclientProviderTarget=$Target-$Loader" }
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
        foreach ($provider in $plans[$name].markers) {
            $marker = Join-Path $gameDir "tested-$provider"
            if (!(Test-Path -LiteralPath $marker) -or (Get-Content -Raw -LiteralPath $marker).Trim() -ne 'PASS') {
                $failed += "$name did not exercise $provider"
            }
        }
    }
    if ($failed.Count) { throw "Failed playtests: $($failed -join ', '). Logs: $runRoot" }
} finally { Pop-Location }
