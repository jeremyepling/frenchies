#Requires -Version 7.0
# NeoForge only. Two offline development clients observe playful Frenchie poses on a disposable loopback server.
param([switch]$Offline, [ValidateSet('1.21.1', '26.1.2', '26.3', '26.4', '26.4.1')][string]$Target = '26.3')

& (Join-Path $PSScriptRoot 'test_delivery_multiplayer.ps1') -Scenario playful @PSBoundParameters
