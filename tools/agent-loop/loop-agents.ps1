# How the loop runs its agents (the `claude` command): each call in its own process tree, with a time
# limit, a check of how it ended, and small copies of big pictures. Kept apart from run-loop.ps1 (which
# dot-sources it) so test-gate.ps1 and test-loop.ps1 can check it without running the real loop.

# The agent command. Tests put a script here that plays Claude's part (test-loop.ps1); nothing else sets it.
$agentCommand = $(if ($env:AGENT_LOOP_CLAUDE) { $env:AGENT_LOOP_CLAUDE } else { 'claude' })
$loopDirForAgents = $PSScriptRoot

# A CLI that ran out of its plan's usage prints a message and quits without doing the work
# ("You've hit your 5-hour limit · resets 5:30pm"). That isn't a failed attempt: the loop stops and waits.
$quotaPatterns = @("hit your .*limit", 'usage limit', 'rate limit', 'quota', 'out of credits',
    'insufficient (credits|balance)', 'exceeded your', 'resource.?exhausted')
# A dropped connection, a server error, or a call the loop itself stopped for taking too long.
$networkPatterns = @('ECONNRESET', 'ETIMEDOUT', 'ECONNREFUSED', 'ENOTFOUND', 'EAI_AGAIN', 'socket hang up',
    'Connection (dropped|error|reset)', 'API Error: (5\d\d|Overloaded)', 'overloaded_error', 'Request timed out',
    'fetch failed', 'AGENT TIMEOUT')

# A login that expired or a missing key: nothing a retry of the feature can fix, and nothing the feature
# did wrong. Handled like a usage stop: the loop stops, run-forever tries again every 20 minutes, and
# STOPPED.txt shows what Claude printed, until someone logs in.
$authPatterns = @('Invalid API key', 'Please run /login', 'authentication_error', 'OAuth token (has )?expired', 'Not logged in')

# Only the end of a log counts: an agent's own answer further up may use the same words
# (a finished implementer once wrote "before the usage limit" and was read as out of usage).
function Get-LogTail($logFile, $lines = 15) {
    if (-not $logFile -or -not (Test-Path $logFile)) { return @() }
    return @(Get-Content $logFile -Tail $lines -ErrorAction SilentlyContinue | Where-Object { $_ })
}
function Test-NetworkError($logFile) {
    return [bool](@(Get-LogTail $logFile) | Select-String -Quiet -Pattern $networkPatterns)
}
function Test-OutOfQuota($logFile) {
    return [bool](@(Get-LogTail $logFile) | Select-String -Quiet -Pattern ($quotaPatterns + $authPatterns))
}

# The files Claude Code keeps for a session (its transcript, and its helper agents' transcripts): their
# size says how big each request of a continued session is, their last write says whether it is alive.
function Get-SessionFiles($sessionId) {
    if (-not $sessionId) { return @() }
    $root = $(if ($env:CLAUDE_CONFIG_DIR) { $env:CLAUDE_CONFIG_DIR } else { Join-Path $env:USERPROFILE '.claude' })
    $found = @()
    foreach ($project in @(Get-ChildItem (Join-Path $root 'projects') -Directory -ErrorAction SilentlyContinue)) {
        foreach ($item in @(Get-ChildItem $project.FullName -Filter "$sessionId*" -ErrorAction SilentlyContinue)) {
            if ($item.PSIsContainer) { $found += @(Get-ChildItem $item.FullName -Recurse -File -ErrorAction SilentlyContinue) }
            else { $found += $item }
        }
    }
    return $found
}
function Get-SessionMegabytes($sessionId) {
    $main = @(Get-SessionFiles $sessionId | Where-Object { $_.Name -eq "$sessionId.jsonl" })
    if (-not $main.Count) { return 0.0 }
    return [Math]::Round(($main | Measure-Object Length -Sum).Sum / 1MB, 1)
}
function Get-SessionLastWrite($sessionId) {
    $files = @(Get-SessionFiles $sessionId)
    if (-not $files.Count) { return $null }
    return ($files | Sort-Object LastWriteTime | Select-Object -Last 1).LastWriteTime
}

# Starts one agent call in a background job and returns its handle. The job is its own process, so
# the loop can end the whole tree (the CLI, and anything it started) when the call runs too long.
function Start-Agent($cliArgs, $logFile, $sessionId = '', $name = 'agent') {
    $pidFile = "$logFile.pid"
    Remove-Item $logFile, $pidFile -ErrorAction SilentlyContinue
    $job = Start-Job -ArgumentList $agentCommand, @($cliArgs), $logFile, (Get-Location).Path, $pidFile -ScriptBlock {
        param($exe, $cliArgs, $logFile, $dir, $pidFile)
        Set-Location $dir
        [IO.File]::WriteAllText($pidFile, "$PID")
        try { [Console]::OutputEncoding = [Text.Encoding]::UTF8 } catch { }
        $ErrorActionPreference = 'Continue'   # the CLI's stderr must not end the job
        $global:LASTEXITCODE = 0
        $cliArgs = @($cliArgs | ForEach-Object { "$_" })
        & $exe @cliArgs 2>&1 | ForEach-Object { "$_" } | Out-File -FilePath $logFile -Encoding UTF8
        "AGENT-EXIT:$LASTEXITCODE"
    }
    return [pscustomobject]@{ Name = $name; Job = $job; Log = $logFile; PidFile = $pidFile; SessionId = $sessionId
        Started = (Get-Date); ExitCode = $null; TimedOut = ''; Done = $false }
}

function Complete-Agent($agent) {
    $output = @(Receive-Job $agent.Job -ErrorAction SilentlyContinue | ForEach-Object { "$_" })
    Remove-Job $agent.Job -Force -ErrorAction SilentlyContinue
    $exit = @($output | Where-Object { $_ -match '^AGENT-EXIT:(-?\d*)$' } | Select-Object -Last 1)
    $agent.ExitCode = $(if ($exit.Count -and $exit[0] -match '^AGENT-EXIT:(-?\d+)$') { [int]$Matches[1] } elseif ($exit.Count) { 0 } else { 1 })
    $agent.Done = $true
    Remove-Item $agent.PidFile -ErrorAction SilentlyContinue
    Show-AgentLog $agent
}

# Ends an agent that ran too long: its whole process tree, then a line in its log that the loop reads
# as a lost connection (the call is run again after a wait; nothing it did is counted against the feature).
function Stop-Agent($agent, $why) {
    $jobPid = $(if (Test-Path $agent.PidFile) { (Get-Content $agent.PidFile -Raw).Trim() } else { '' })
    if ($jobPid -match '^\d+$') { & taskkill /PID $jobPid /T /F 2>&1 | Out-Null }
    # The job's process is gone: PowerShell may already have disposed of the job, and says so by throwing.
    try { Stop-Job $agent.Job -ErrorAction SilentlyContinue } catch { }
    try { Remove-Job $agent.Job -Force -ErrorAction SilentlyContinue } catch { }
    Remove-Item $agent.PidFile -ErrorAction SilentlyContinue
    Add-Content -Path $agent.Log -Encoding UTF8 -Value "AGENT TIMEOUT: $($agent.Name) $why; the loop stopped it."
    $agent.ExitCode = 124; $agent.TimedOut = $why; $agent.Done = $true
    Show-AgentLog $agent
}

function Show-AgentLog($agent) {
    $minutes = [Math]::Round(((Get-Date) - $agent.Started).TotalMinutes, 1)
    Write-Host "--- $($agent.Name): ended after $minutes min (exit code $($agent.ExitCode))" -ForegroundColor DarkGray
    Get-Content $agent.Log -Tail 60 -ErrorAction SilentlyContinue | Out-Host
}

# Waits for every agent. One that runs longer than $limitMinutes, or whose session has written nothing
# for $idleMinutes (a hung request: the CLI itself only gives up after 20 minutes or more), is stopped.
function Wait-Agents($agents, $limitMinutes, $idleMinutes = 0) {
    $agents = @($agents)
    while (@($agents | Where-Object { -not $_.Done }).Count) {
        Start-Sleep -Milliseconds 1500
        foreach ($agent in @($agents | Where-Object { -not $_.Done })) {
            if ($agent.Job.State -notin 'Running', 'NotStarted') { Complete-Agent $agent; continue }
            $minutes = ((Get-Date) - $agent.Started).TotalMinutes
            if ($limitMinutes -gt 0 -and $minutes -gt $limitMinutes) {
                Stop-Agent $agent "ran over its time limit of $limitMinutes min"
            } elseif ($idleMinutes -gt 0 -and $minutes -gt $idleMinutes) {
                $last = Get-SessionLastWrite $agent.SessionId
                if ($last -and ((Get-Date) - $last).TotalMinutes -gt $idleMinutes) {
                    Stop-Agent $agent "wrote nothing to its session for $idleMinutes min"
                }
            }
        }
    }
}

# How an agent's call ended. $product is the file the call had to write (the implementer's summary,
# a reviewer's verdict): when it is there the call did its work, whatever its last words were.
#   'ok'       the product is there
#   'quota'    out of usage: stop the loop and wait for the reset
#   'network'  a dropped connection, a server error or a time limit: wait and run it again
#   'error'    anything else (it ended without the product)
function Get-AgentOutcome($agent, $product) {
    if ($product -and (Test-Path $product)) { return 'ok' }
    if ($agent.TimedOut) { return 'network' }
    if (Test-OutOfQuota $agent.Log) { return 'quota' }
    if (Test-NetworkError $agent.Log) { return 'network' }
    return 'error'
}

# Small JPEG copies (at most 1568 px wide) of the pictures over 1 MB among $paths, written to $outDir.
# Returns one path per input, in order: the copy's, or the input itself for anything small or not a picture.
# Sessions open the copies: a few multi-MB PNGs in one request stall the connection until it drops.
function Get-SmallCopies($paths, $outDir) {
    $paths = @($paths | Where-Object { $_ })
    if (-not $paths.Count) { return @() }
    $big = @($paths | Where-Object { $_ -match '\.(png|bmp|jpe?g)$' -and (Test-Path $_) -and (Get-Item $_).Length -gt 1MB })
    if (-not $big.Count) { return $paths }
    $previous = $ErrorActionPreference; $ErrorActionPreference = 'Continue'
    try { $copies = @(& python -X utf8 (Join-Path $loopDirForAgents 'read-guard.py') copy --to $outDir @big 2>$null | ForEach-Object { "$_".Trim() }) }
    finally { $ErrorActionPreference = $previous }
    if ($copies.Count -ne $big.Count) { return $paths }   # the copy failed: better the big picture than none
    $map = @{}
    for ($i = 0; $i -lt $big.Count; $i++) { $map[$big[$i]] = $copies[$i] }
    return @($paths | ForEach-Object { if ($map.ContainsKey($_)) { $map[$_] } else { $_ } })
}

# The settings file every agent call gets: a hook on the Read tool that refuses a picture over 1 MB and
# points to a small copy (read-guard.py). The prompts say the same; the hook is what enforces it.
function Write-AgentSettings($path) {
    $guard = (Join-Path $loopDirForAgents 'read-guard.py') -replace '\\', '/'
    $settings = @{ hooks = @{ PreToolUse = @(@{ matcher = 'Read'; hooks = @(@{ type = 'command'; command = "python -X utf8 `"$guard`"" }) }) } }
    [IO.File]::WriteAllText($path, ($settings | ConvertTo-Json -Depth 8), (New-Object Text.UTF8Encoding $false))
    return $path
}

# Ends game processes left behind from this repo's out\agent build (a capture the implementer started
# and never stopped): they hold files of out\agent open, and the next build then fails to clear it.
function Stop-StrayGames($repo) {
    $marker = [regex]::Escape((Join-Path $repo 'out\agent'))
    $stray = @(Get-CimInstance Win32_Process -Filter "Name='java.exe' OR Name='javaw.exe'" -ErrorAction SilentlyContinue |
        Where-Object { $_.CommandLine -match $marker })
    foreach ($process in $stray) { & taskkill /PID $process.ProcessId /T /F 2>&1 | Out-Null }
    return $stray.Count
}
