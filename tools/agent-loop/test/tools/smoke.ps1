# Stand-in for smoke.ps1 in the loop's end-to-end tests: "replays" the old scenarios.
param([string]$OutDir, [switch]$NoBuild)
$repo = (Get-Location).Path
New-Item -ItemType Directory -Force $OutDir | Out-Null
Start-Sleep -Milliseconds 500
if ((Get-Content (Join-Path $repo 'src\Game.java') -Raw) -match 'SMOKEFAIL') { Write-Host 'FAIL  zone_start  (exit 1)'; Write-Host 'SMOKE FAILED: zone_start'; exit 1 }
Write-Host 'ok    zone_start'
Write-Host 'SMOKE OK'
exit 0
