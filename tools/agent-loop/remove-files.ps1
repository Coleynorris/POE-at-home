# Deletes files of the repo (e.g. pictures or code a feature no longer uses). The implementer may run
# this, not rm: it refuses anything outside the repo, under .git or tools/agent-loop, folders, and
# wildcards, so a mistake can't reach the extraction workspace or the loop itself.
# Usage: powershell -NoProfile -ExecutionPolicy Bypass -File tools/agent-loop/remove-files.ps1 <file> [<file> ...]
$repo = (Resolve-Path (Join-Path $PSScriptRoot '..\..')).Path
if ($args.Count -eq 0) { Write-Host 'Usage: remove-files.ps1 <file in the repo> [...]'; exit 2 }
$failed = 0
foreach ($arg in $args) {
    $name = "$arg"
    if ($name -match '[*?\[\]]') { Write-Host "refused (wildcard): $name"; $failed++; continue }
    $full = [IO.Path]::GetFullPath($(if ([IO.Path]::IsPathRooted($name)) { $name } else { Join-Path $repo $name }))
    $relative = $full.Substring([Math]::Min($repo.Length, $full.Length)).TrimStart('\', '/') -replace '\\', '/'
    if (-not $full.StartsWith($repo + '\', [StringComparison]::OrdinalIgnoreCase)) { Write-Host "refused (outside the repo): $name"; $failed++; continue }
    if ($relative -match '^(\.git|tools/agent-loop)(/|$)') { Write-Host "refused (protected folder): $relative"; $failed++; continue }
    if (-not (Test-Path -LiteralPath $full -PathType Leaf)) { Write-Host "refused (not a file): $relative"; $failed++; continue }
    Remove-Item -LiteralPath $full -Force
    Write-Host "removed: $relative"
}
exit $(if ($failed) { 1 } else { 0 })
