# Compiles the game (src/) and its capture scenarios and unit tests (test/) into out/agent
# (separate from IntelliJ's output).
# Usage: powershell -NoProfile -File tools/agent-loop/build.ps1
# Exit code 0 = compiled. Errors are printed as javac reports them; a failure of the script itself
# (the output folder locked by a game still running, javac missing) is printed too, never silent.
$ErrorActionPreference = 'Stop'
try {
    $repo = (Resolve-Path (Join-Path $PSScriptRoot '..\..')).Path
    $out = Join-Path $repo 'out\agent'
    # A game that is still closing keeps its class files open for a moment: try a few times.
    for ($try = 1; (Test-Path $out) -and $try -le 6; $try++) {
        try { Remove-Item -Recurse -Force $out }
        catch {
            if ($try -eq 6) { throw "could not clear $out (is a game from out\agent still running?): $($_.Exception.Message)" }
            Start-Sleep -Seconds 2
        }
    }
    New-Item -ItemType Directory -Force $out | Out-Null

    $sources = Get-ChildItem -Recurse -Filter *.java (Join-Path $repo 'src'), (Join-Path $repo 'test') | ForEach-Object { '"' + ($_.FullName -replace '\\', '/') + '"' }
    $argFile = Join-Path $out 'sources.txt'
    [IO.File]::WriteAllLines($argFile, $sources)

    if (-not (Get-Command javac -ErrorAction SilentlyContinue)) { throw 'javac is not on PATH' }
    $ErrorActionPreference = 'Continue'   # javac's warnings on stderr are not a failure
    & javac -encoding UTF-8 -Xlint:none -d $out "@$argFile" 2>&1 | ForEach-Object { "$_" }
    $code = $LASTEXITCODE
} catch {
    Write-Host "BUILD FAILED: $($_.Exception.Message)"
    exit 1
}
if ($code -ne 0) {
    Write-Host "BUILD FAILED"
    exit 1
}
Write-Host "BUILD OK"
exit 0
