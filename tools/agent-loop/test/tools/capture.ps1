# Stand-in for capture.ps1 in the loop's end-to-end tests: "plays" one scenario.
param([string]$Scenario, [string]$OutDir, [switch]$NoCopies)
$repo = (Get-Location).Path
New-Item -ItemType Directory -Force $OutDir | Out-Null
if ((Get-Content (Join-Path $repo 'src\Game.java') -Raw) -match 'CAPFAIL') { Write-Host "CAPTURE FAILED: game exited with code 1 (scenario $Scenario)"; exit 1 }
[IO.File]::WriteAllBytes((Join-Path $OutDir "$Scenario.png"), [byte[]](137, 80, 78, 71, 13, 10, 26, 10))
Add-Content -Path (Join-Path $OutDir 'notes.txt') -Value "[frame 1] $Scenario value = 3"
Write-Host "CAPTURE OK: 1 screenshot(s) in $OutDir"
exit 0
