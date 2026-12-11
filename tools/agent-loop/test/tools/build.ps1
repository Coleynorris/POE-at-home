# Stand-in for build.ps1 in the loop's end-to-end tests: "compiles" src/Game.java.
$repo = (Get-Location).Path
if ((Get-Content (Join-Path $repo 'src\Game.java') -Raw) -match 'BROKEN') { Write-Host 'Game.java:3: error: BROKEN'; Write-Host 'BUILD FAILED'; exit 1 }
Write-Host 'BUILD OK'
exit 0
