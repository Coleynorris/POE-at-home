# Runs the unit tests of the game's rules (test/unit/UnitTests.java): no window, no zone, a few seconds.
#   powershell -NoProfile -File tools/agent-loop/unit-tests.ps1 [-NoBuild]
# Exit code 0 = every check passed. smoke.ps1 runs this after its build.
param([switch]$NoBuild)

$ErrorActionPreference = 'Stop'
$repo = Resolve-Path (Join-Path $PSScriptRoot '..\..')
if (-not $NoBuild) {
    & powershell -NoProfile -File (Join-Path $PSScriptRoot 'build.ps1')
    if ($LASTEXITCODE -ne 0) { exit 1 }
}
$classpath = (Join-Path $repo 'out\agent') + ';' + (Join-Path $repo 'resources')
Push-Location $repo
try {
    & java '-Djava.awt.headless=true' '-Daudio.mute=true' '-Dexile.seed=1' '-cp' $classpath 'unit.UnitTests'
    $code = $LASTEXITCODE
} finally {
    Pop-Location
}
exit $code
