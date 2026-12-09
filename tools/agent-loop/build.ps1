# Compiles the game (src/) and its capture scenarios and unit tests (test/) into out/agent
# (separate from IntelliJ's output).
# Usage: powershell -NoProfile -File tools/agent-loop/build.ps1
# Exit code 0 = compiled. Errors are printed as javac reports them.
$ErrorActionPreference = 'Stop'
$repo = (Resolve-Path (Join-Path $PSScriptRoot '..\..')).Path
$out = Join-Path $repo 'out\agent'
if (Test-Path $out) { Remove-Item -Recurse -Force $out }
New-Item -ItemType Directory -Force $out | Out-Null

$sources = Get-ChildItem -Recurse -Filter *.java (Join-Path $repo 'src'), (Join-Path $repo 'test') | ForEach-Object { '"' + ($_.FullName -replace '\\', '/') + '"' }
$argFile = Join-Path $out 'sources.txt'
[IO.File]::WriteAllLines($argFile, $sources)

& javac -encoding UTF-8 -Xlint:none -d $out "@$argFile"
if ($LASTEXITCODE -ne 0) {
    Write-Host "BUILD FAILED"
    exit 1
}
Write-Host "BUILD OK"
exit 0
