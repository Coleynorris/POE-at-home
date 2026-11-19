# Agent loop: builds the game one feature at a time.
#
#   for each spec in specs/ that isn't done or blocked (state.json):
#     branch agent/<id> from the test branch (never master)
#     repeat up to -MaxAttempts:
#       Claude (fresh session) implements the spec        -> prompts/implementer.md
#       the script builds and runs every capture scenario  -> screenshots + notes
#       Antigravity reviews the spec + look (agy CLI)      -> prompts/reviewer-antigravity.md
#       Copilot CLI reviews the code + game data           -> prompts/reviewer-copilot.md
#       DeepSeek reviews the look and gameplay through its API -> prompts/reviewer-deepseek.md
#       (all three get the shared rules of prompts/reviewer-charter.md)
#       weighted vote (DeepSeek 2, the others 1 each): passing weight > half the total
#                  -> commit, fast-forward the test branch, tick the loop's TODO.md copy there
#       otherwise  -> their findings go back to Claude for the next attempt
#       (without DEEPSEEK_API_KEY, or with -NoDeepSeek, both other reviewers must pass)
#     still failing -> WIP commit kept on the branch, spec marked blocked
#   no spec left -> Claude writes the next one from TODO.md (prompts/planner.md)
#
# Usage (from the repo root):
#   powershell -NoProfile -ExecutionPolicy Bypass -File tools/agent-loop/run-loop.ps1
#   ... -MaxFeatures 1                  stop after one feature
#   ... -AntigravityMode session        hand reviews to an open Antigravity session instead of the agy CLI
#   ... -AntigravityMode gemini-cli     use the gemini CLI instead
#   ... -DeepSeekModel <id>              DeepSeek model (default deepseek-flash, which takes images)
#   ... -DeepSeekWeight 2               how much DeepSeek's vote counts (Antigravity and Copilot: 1)
#   ... -NoDeepSeek                     review with Antigravity and Copilot only
#   ... -NoPlanner                    stop when the specs run out instead of writing new ones
#   ... -Push                           push the test branch after each accepted feature
#   ... -BaseBranch test                the branch the loop works on (master/main are refused)
param(
    [int]$MaxFeatures = 0,
    [int]$MaxAttempts = 3,
    [ValidateSet('agy', 'session', 'gemini-cli')][string]$AntigravityMode = 'agy',
    [string]$AntigravityModel = 'gemini-3.8-flash-high',
    [int]$ReviewTimeoutMin = 45,
    [string]$ImplementerModel = 'opus',
    [string]$CopilotModel = '',
    [string]$GeminiModel = '',
    [string]$DeepSeekModel = 'deepseek-flash',   # the DeepSeek model that takes images
    [int]$DeepSeekWeight = 2,     # Antigravity and Copilot count 1 each
    [switch]$NoDeepSeek,
    [switch]$NoPlanner,
    [switch]$Push,
    [string]$BaseBranch = 'test',
    [switch]$Unattended   # Claude runs with --dangerously-skip-permissions instead of an allowlist
)
$ErrorActionPreference = 'Stop'
$repo = (Resolve-Path (Join-Path $PSScriptRoot '..\..')).Path
$loop = $PSScriptRoot
Set-Location $repo

$specsDir = Join-Path $loop 'specs'
$refsDir = Join-Path $loop 'references'
$promptsDir = Join-Path $loop 'prompts'
$runsDir = Join-Path $loop 'runs'
$queueDir = Join-Path $loop 'queue\antigravity'
$statePath = Join-Path $loop 'state.json'
$todoPath = Join-Path $repo 'TODO.md'
[Console]::OutputEncoding = [Text.Encoding]::UTF8   # git output (TODO.md) is UTF-8
$utf8 = New-Object Text.UTF8Encoding $false

# ---------------------------------------------------------------- helpers

function Write-Step($text) { Write-Host ""; Write-Host "== $text" -ForegroundColor Cyan }
function Write-Text($path, $text) { [IO.File]::WriteAllText($path, $text, $utf8) }
function Read-Text($path) { [IO.File]::ReadAllText($path, $utf8) }

# Windows PowerShell 5.1 turns a native command's stderr into errors when it is redirected,
# and with $ErrorActionPreference = 'Stop' a harmless git warning ("LF will be replaced by
# CRLF") would end the loop. Git runs with 'Continue'; only its exit code counts.
function Invoke-GitRaw {
    $previous = $ErrorActionPreference
    $ErrorActionPreference = 'Continue'
    try { $output = @(& git @args 2>&1 | ForEach-Object { "$_" }) }
    finally { $ErrorActionPreference = $previous }
    return $output
}

# Runs an agent CLI, showing its output and saving it to a log. Its stderr must not stop
# the loop (same Windows PowerShell 5.1 issue as git above).
function Invoke-Native($exe, $cliArgs, $logFile, [switch]$Append) {
    $previous = $ErrorActionPreference
    $ErrorActionPreference = 'Continue'
    try { & $exe @cliArgs 2>&1 | ForEach-Object { "$_" } | Tee-Object -FilePath $logFile -Append:$Append | Out-Host }
    finally { $ErrorActionPreference = $previous }
}

# A CLI that ran out of its plan's usage prints a message and quits without doing the work.
# That isn't a failed attempt, so the loop stops instead of burning attempts on it.
function Test-OutOfQuota($logFile) {
    if (-not (Test-Path $logFile)) { return $false }
    return [bool](Select-String -Path $logFile -Quiet -Pattern @(
        "hit your .*limit", 'usage limit', 'rate limit', 'quota', 'out of credits',
        'insufficient credits', 'exceeded your', 'resource.?exhausted'))
}

function Stop-OutOfQuota($tool, $logFile) {
    Write-Step "$tool is out of usage (see $logFile). Stopping; nothing was committed."
    Write-Host "Run the loop again once its limit resets. Work so far is left uncommitted on $(Invoke-Git rev-parse --abbrev-ref HEAD)." -ForegroundColor Yellow
    exit 3
}

function Invoke-Git {
    $output = Invoke-GitRaw @args
    if ($LASTEXITCODE -ne 0) { throw "git $($args -join ' ') failed:`n$($output -join "`n")" }
    return $output
}

function Get-State {
    if (Test-Path $statePath) { return (Read-Text $statePath | ConvertFrom-Json) }
    return New-Object PSObject
}

function Set-SpecState($id, $status, $note) {
    $state = Get-State
    $entry = [pscustomobject]@{ status = $status; note = $note; date = (Get-Date -Format 's') }
    $state | Add-Member -NotePropertyName $id -NotePropertyValue $entry -Force
    Write-Text $statePath ($state | ConvertTo-Json -Depth 5)
}

# Front matter between the first two '---' lines: "key: value", '#' starts a comment.
function Read-Spec($path) {
    $text = Read-Text $path
    $spec = @{ path = $path; text = $text }
    if ($text -match '(?s)^\s*---\s*\r?\n(.*?)\r?\n---') {
        foreach ($line in ($Matches[1] -split '\r?\n')) {
            if ($line -match '^\s*([A-Za-z_]+)\s*:\s*(.*?)\s*$') {
                $spec[$Matches[1]] = ($Matches[2] -replace '\s+#.*$', '').Trim()
            }
        }
    }
    foreach ($key in 'id', 'title', 'reference', 'scenarios') {
        if (-not $spec[$key]) { throw "Spec $path has no '$key' in its front matter" }
    }
    $spec.scenarioList = @($spec.scenarios -split '[,\s]+' | Where-Object { $_ })
    if (-not $spec.min_fidelity) { $spec.min_fidelity = '7' }
    return $spec
}

function Get-NextSpec {
    $state = Get-State
    foreach ($file in (Get-ChildItem $specsDir -Filter *.md | Sort-Object Name)) {
        $spec = Read-Spec $file.FullName
        $entry = $state.($spec.id)
        if ($spec.status -eq 'skip') { continue }
        if ($entry -and ($entry.status -eq 'done' -or $entry.status -eq 'blocked')) { continue }
        return $spec
    }
    return $null
}

# Fills {{NAME}} placeholders of a prompt template and writes the result to $outPath.
function New-Prompt($template, $values, $outPath) {
    $text = Read-Text (Join-Path $promptsDir $template)
    foreach ($key in $values.Keys) { $text = $text.Replace("{{$key}}", [string]$values[$key]) }
    Write-Text $outPath $text
    return $outPath
}

# What the implementer (and planner) may run without asking. On Windows, Claude often uses
# its PowerShell tool instead of Bash. That tool refuses to start a nested `powershell`
# process, so there the scripts are called directly (`tools/agent-loop/build.ps1`).
$implementerTools = @('Read', 'Edit', 'Write', 'Glob', 'Grep', 'WebSearch', 'WebFetch',
    'Bash(powershell -NoProfile -ExecutionPolicy Bypass -File tools/agent-loop/build.ps1:*)',
    'Bash(powershell -NoProfile -ExecutionPolicy Bypass -File tools/agent-loop/capture.ps1:*)')
foreach ($script in 'build.ps1', 'capture.ps1') {
    foreach ($form in "tools/agent-loop/$script", "./tools/agent-loop/$script", "& tools/agent-loop/$script", "& ./tools/agent-loop/$script") {
        $implementerTools += "PowerShell(${form}:*)"
    }
}
foreach ($shell in 'Bash', 'PowerShell') {
    $implementerTools += @(
        "${shell}(python -X utf8 C:/Projects/poe-extract/scripts/lookup.py:*)",
        "${shell}(python -X utf8 C:/Projects/poe-extract/scripts/cut_ui_piece.py:*)",
        "${shell}(git status:*)", "${shell}(git diff:*)", "${shell}(git log:*)", "${shell}(git show:*)")
}
$implementerTools += @('Bash(ls:*)', 'Bash(cat:*)', 'PowerShell(Get-ChildItem:*)', 'PowerShell(Get-Content:*)')

function Invoke-Claude($promptFile, $logFile) {
    $cliArgs = @('-p', "Read the file $promptFile and follow its instructions exactly.",
              '--model', $ImplementerModel)
    if ($Unattended) {
        $cliArgs += '--dangerously-skip-permissions'
    } else {
        $cliArgs += @('--permission-mode', 'acceptEdits', '--allowedTools', ($implementerTools -join ','))
    }
    Invoke-Native 'claude' $cliArgs $logFile
}

function Invoke-Build($logFile) {
    Invoke-Native 'powershell' @('-NoProfile', '-ExecutionPolicy', 'Bypass', '-File', (Join-Path $loop 'build.ps1')) $logFile
    return ($LASTEXITCODE -eq 0)
}

function Invoke-Captures($spec, $shotsDir, $logFile) {
    $ok = $true
    foreach ($scenario in $spec.scenarioList) {
        Invoke-Native 'powershell' @('-NoProfile', '-ExecutionPolicy', 'Bypass', '-File', (Join-Path $loop 'capture.ps1'),
            '-Scenario', $scenario, '-OutDir', $shotsDir) $logFile -Append
        if ($LASTEXITCODE -ne 0) { $ok = $false }
    }
    return $ok
}

# Reads the JSON a reviewer wrote (tolerates text or ``` fences around it).
function Read-Verdict($path, $reviewer) {
    if (-not (Test-Path $path)) {
        return [pscustomobject]@{ reviewer = $reviewer; verdict = 'fail'; fidelity = 0;
            bugs = @("$reviewer wrote no verdict file"); fixes = @(); summary = 'no verdict' }
    }
    $text = Read-Text $path
    $start = $text.IndexOf('{'); $end = $text.LastIndexOf('}')
    try {
        $verdict = $text.Substring($start, $end - $start + 1) | ConvertFrom-Json
    } catch {
        return [pscustomobject]@{ reviewer = $reviewer; verdict = 'fail'; fidelity = 0;
            bugs = @("$reviewer verdict is not valid JSON"); fixes = @(); summary = $text }
    }
    $verdict | Add-Member -NotePropertyName reviewer -NotePropertyValue $reviewer -Force
    return $verdict
}

function Test-Pass($verdict, $spec) {
    return ($verdict.verdict -eq 'pass') -and ([double]$verdict.fidelity -ge [double]$spec.min_fidelity) -and
           (@($verdict.bugs | Where-Object { $_ }).Count -eq 0)
}

function Get-TreeFingerprint {
    return ((& git status --porcelain) + (& git diff) -join "`n").GetHashCode()
}

# The Antigravity CLI. Its installer adds it to PATH, but shells opened before that don't see it.
function Get-Agy {
    $command = Get-Command agy -ErrorAction SilentlyContinue
    if ($command) { return $command.Source }
    $path = Join-Path $env:LOCALAPPDATA 'agyingy.exe'
    if (Test-Path $path) { return $path }
    return $null
}

function Invoke-AntigravityReview($request, $verdictPath) {
    if ($AntigravityMode -eq 'agy') {
        # Headless: file edits are auto-approved (it writes only the verdict; the loop checks
        # the tree). Terminal commands are refused: agy's print mode denies anything that
        # needs a confirmation, and its allow rules (settings permissions.allow) aren't
        # applied there (tested with agy 1.5.11), so the prompt tells it not to run any.
        $cliArgs = @('-p', "Read the file $($request.prompt) and follow its instructions exactly.",
                  '--model', $AntigravityModel, '--add-dir', $repo, '--mode', 'accept-edits',
                  '--print-timeout', "$($ReviewTimeoutMin)m")
        Invoke-Native (Get-Agy) $cliArgs (Join-Path $request.attemptDir 'antigravity.log')
        return
    }
    if ($AntigravityMode -eq 'gemini-cli') {
        $cliArgs = @('-p', "Read the file $($request.prompt) and follow its instructions exactly.", '--yolo')
        if ($GeminiModel) { $cliArgs += @('-m', $GeminiModel) }
        Invoke-Native 'gemini' $cliArgs (Join-Path $request.attemptDir 'antigravity.log')
        return
    }
    # Session mode: drop the request in the queue; the Antigravity session picks it up with
    # antigravity-wait.ps1, reviews, and writes the verdict file.
    New-Item -ItemType Directory -Force $queueDir | Out-Null
    $queueFile = Join-Path $queueDir "$($request.id).json"
    Write-Text $queueFile ($request | ConvertTo-Json -Depth 5)
    Write-Host "Waiting for the Antigravity session (request $queueFile, up to $ReviewTimeoutMin min)..." -ForegroundColor Yellow
    $deadline = (Get-Date).AddMinutes($ReviewTimeoutMin)
    while (-not (Test-Path $verdictPath) -and (Get-Date) -lt $deadline) { Start-Sleep -Seconds 5 }
    Start-Sleep -Seconds 2   # let the writer finish the file
    Remove-Item $queueFile -ErrorAction SilentlyContinue
}

function Invoke-CopilotReview($request) {
    # Writing files (its verdict) and read-only commands only; the loop checks the tree.
    $cliArgs = @('-p', "Read the file $($request.prompt) and follow its instructions exactly.",
              '--add-dir', $repo, '--allow-tool', 'write',
              '--allow-tool', 'shell(git status:*)', '--allow-tool', 'shell(git diff:*)',
              '--allow-tool', 'shell(git log:*)', '--allow-tool', 'shell(git show:*)',
              '--allow-tool', 'shell(python -X utf8 C:/Projects/poe-extract/scripts/lookup.py:*)',
              '--deny-tool', 'shell(git push)', '--deny-tool', 'shell(git commit)')
    foreach ($shot in $request.screenshots) { $cliArgs += @('--attachment', $shot) }
    if ($CopilotModel) { $cliArgs += @('--model', $CopilotModel) }
    Invoke-Native 'copilot' $cliArgs (Join-Path $request.attemptDir 'copilot.log')
}

# On automatic model selection Copilot can't name its model in the verdict ("Auto mode"),
# but its log says which one it picked: "Copilot Fusion selected GPT-5.6 Luna because ...".
# The name goes into the verdict file too, so the run's record shows it.
function Set-CopilotModel($verdict, $logFile, $verdictPath) {
    if (-not (Test-Path $logFile) -or -not (Test-Path $verdictPath)) { return }
    $line = Select-String -Path $logFile -Pattern 'selected (.+?) because' | Select-Object -First 1
    if (-not $line) { return }
    $picked = $line.Matches[0].Groups[1].Value
    if (-not $verdict.model -or $verdict.model -match '(?i)auto|unknown') {
        $verdict | Add-Member -NotePropertyName model -NotePropertyValue "$picked (automatic selection)" -Force
        Write-Text $verdictPath ($verdict | ConvertTo-Json -Depth 8)
    }
}

# DeepSeek has no CLI: deepseek-review.py calls its API with the screenshots attached and
# read-only tools (web search, web pages and pictures, zoom into a screenshot, read a repo
# file), and writes the verdict the model returns. It reviews the look and the gameplay;
# Copilot checks the numbers against the game data.
function Invoke-DeepSeekReview($request) {
    $cliArgs = @('-X', 'utf8', (Join-Path $loop 'deepseek-review.py'), '--prompt', $request.prompt,
              '--verdict', $request.verdict, '--repo', $repo, '--model', $DeepSeekModel,
              '--timeout-min', $ReviewTimeoutMin,
              '--inline', $request.spec, $request.reference, $request.summary)
    if ($request.notes) { $cliArgs += $request.notes }
    if (@($request.screenshots).Count -gt 0) { $cliArgs += @('--shots') + @($request.screenshots) }
    Invoke-Native 'python' $cliArgs (Join-Path $request.attemptDir 'deepseek.log')
}

# TODO.md is ignored on master. On the test branch the loop keeps its own tracked copy,
# started from the todo branch, so what it ticks never reaches the real TODO.
function Initialize-LoopTodo {
    if (& git ls-files TODO.md) { return }
    $source = 'origin/todo'
    Invoke-GitRaw rev-parse --verify --quiet "${source}:TODO.md" | Out-Null
    if ($LASTEXITCODE -ne 0) { $source = 'todo' }
    $text = (& git show "${source}:TODO.md") -join "`n"
    if ($LASTEXITCODE -ne 0 -or -not $text) { throw "No TODO.md on the todo branch to start the loop's copy from" }
    Write-Text $todoPath ($text + "`n")
    Invoke-Git add -f TODO.md | Out-Null
    Invoke-Git commit -q -m "TODO copy for the test branch" | Out-Null
}

function Update-Todo($spec) {
    if (-not $spec.todo_item) { Write-Host "Spec has no todo_item: TODO.md left as is"; return }
    $lines = [IO.File]::ReadAllLines($todoPath, $utf8)
    $found = $false
    for ($i = 0; $i -lt $lines.Count; $i++) {
        if ($lines[$i].StartsWith('- [ ] ' + $spec.todo_item)) {
            $lines[$i] = '- [x] ' + $lines[$i].Substring(6) + " (agent loop, test branch, $(Get-Date -Format 'yyyy-MM-dd'))"
            $found = $true
            break
        }
    }
    if (-not $found) { Write-Host "TODO item not found: '$($spec.todo_item)'" -ForegroundColor Yellow; return }
    [IO.File]::WriteAllLines($todoPath, $lines, $utf8)
    Invoke-Git add -f TODO.md | Out-Null
    Invoke-Git commit -q -m "TODO: $($spec.title)" | Out-Null
}

function Assert-CleanMessage($message) {
    if ($message -match '(?i)co-authored-by|generated with|claude|anthropic|copilot|gemini|antigravity') {
        throw "Commit message mentions an AI tool, refusing to commit: $message"
    }
}

# ---------------------------------------------------------------- checks

foreach ($tool in 'git', 'java', 'javac', 'claude', 'copilot') {
    if (-not (Get-Command $tool -ErrorAction SilentlyContinue)) { throw "$tool not found on PATH" }
}
if ($AntigravityMode -eq 'agy' -and -not (Get-Agy)) { throw 'agy (Antigravity CLI) not found' }
if ($AntigravityMode -eq 'gemini-cli' -and -not (Get-Command gemini -ErrorAction SilentlyContinue)) {
    throw 'gemini not found on PATH'
}
$reviewers = @('antigravity', 'copilot')
$weights = @{ antigravity = 1; copilot = 1; deepseek = $DeepSeekWeight }
if (-not $NoDeepSeek) {
    if (-not $env:DEEPSEEK_API_KEY) {
        Write-Host 'DEEPSEEK_API_KEY is not set: reviewing without DeepSeek (both other reviewers must pass).' -ForegroundColor Yellow
    } elseif (-not (Get-Command python -ErrorAction SilentlyContinue)) {
        throw 'python not found on PATH (needed for the DeepSeek reviewer; or use -NoDeepSeek)'
    } else {
        $reviewers += 'deepseek'
    }
}
$voteWeights = ($reviewers | ForEach-Object { "$_ $($weights[$_])" }) -join ', '
$charter = Read-Text (Join-Path $promptsDir 'reviewer-charter.md')
$voteRule = "The reviewers vote with weights ($voteWeights); the feature is accepted when the reviewers who pass it hold more than half of the total weight."
if ($BaseBranch -in 'master', 'main') { throw "The loop never works on ${BaseBranch}: use a test branch" }
if ((Invoke-Git rev-parse --abbrev-ref HEAD).Trim() -ne $BaseBranch) {
    throw "Check out the $BaseBranch branch first (git switch $BaseBranch)"
}
if (& git status --porcelain --untracked-files=no) {
    throw "$BaseBranch has uncommitted changes: commit or stash them first (the loop commits on its own)"
}
Initialize-LoopTodo
New-Item -ItemType Directory -Force $runsDir, $specsDir, $refsDir | Out-Null

# ---------------------------------------------------------------- loop

$featuresDone = 0
while ($MaxFeatures -eq 0 -or $featuresDone -lt $MaxFeatures) {
    $spec = Get-NextSpec
    if (-not $spec) {
        if ($NoPlanner) { Write-Step 'No spec left. Done.'; break }
        Write-Step 'No spec left: Claude writes the next one from TODO.md'
        $planDir = Join-Path $runsDir ("plan-" + (Get-Date -Format 'yyyyMMdd-HHmmss'))
        New-Item -ItemType Directory -Force $planDir | Out-Null
        $todoSource = $todoPath
        $prompt = New-Prompt 'planner.md' @{
            TODO = $todoSource; SPECS_DIR = $specsDir; REFS_DIR = $refsDir; STATE = $statePath
            EXAMPLE_SPEC = (Get-ChildItem $specsDir -Filter *.md | Select-Object -First 1).FullName
        } (Join-Path $planDir 'planner-prompt.md')
        Invoke-Claude $prompt (Join-Path $planDir 'planner.log')
        if (Test-OutOfQuota (Join-Path $planDir 'planner.log')) { Stop-OutOfQuota 'Claude (planner)' (Join-Path $planDir 'planner.log') }
        Invoke-Git checkout -- . | Out-Null   # the planner may only add specs/references
        if (-not (Get-NextSpec)) { Write-Step 'The planner wrote no new spec. Stopping.'; break }
        continue
    }

    Write-Step "Feature $($spec.id): $($spec.title)"
    $runDir = Join-Path $runsDir ((Get-Date -Format 'yyyyMMdd-HHmmss') + "-$($spec.id)")
    New-Item -ItemType Directory -Force $runDir | Out-Null
    $branch = "agent/$($spec.id)"
    $base = (Invoke-Git rev-parse HEAD).Trim()
    & git show-ref --verify --quiet "refs/heads/$branch"
    if ($LASTEXITCODE -eq 0) { Invoke-Git branch -D $branch | Out-Null }
    Invoke-Git switch -q -c $branch | Out-Null

    $feedback = 'None: this is the first attempt.'
    $accepted = $false
    for ($attempt = 1; $attempt -le $MaxAttempts; $attempt++) {
        Write-Step "Attempt $attempt / $MaxAttempts"
        $attemptDir = Join-Path $runDir "attempt-$attempt"
        $shotsDir = Join-Path $attemptDir 'screenshots'
        New-Item -ItemType Directory -Force $shotsDir | Out-Null
        $feedbackFile = Join-Path $attemptDir 'feedback.md'
        Write-Text $feedbackFile $feedback

        # 1. implement
        $prompt = New-Prompt 'implementer.md' @{
            SPEC = $spec.path; REFERENCE = (Join-Path $refsDir $spec.reference); FEEDBACK = $feedbackFile
            ATTEMPT = $attempt; MAX_ATTEMPTS = $MaxAttempts; SCENARIOS = ($spec.scenarioList -join ', ')
            SUMMARY = (Join-Path $attemptDir 'implementer-summary.md'); SCRATCH = (Join-Path $attemptDir 'scratch')
        } (Join-Path $attemptDir 'implementer-prompt.md')
        Invoke-Claude $prompt (Join-Path $attemptDir 'implementer.log')
        if (Test-OutOfQuota (Join-Path $attemptDir 'implementer.log')) { Stop-OutOfQuota 'Claude (implementer)' (Join-Path $attemptDir 'implementer.log') }
        $head = (Invoke-Git rev-parse HEAD).Trim()
        if ($head -ne $base) { Invoke-Git reset -q --soft $base | Out-Null }

        # 2. build and capture, by the script itself (the implementer's word isn't enough)
        Write-Step 'Build + screenshots'
        if (-not (Invoke-Build (Join-Path $attemptDir 'build.log'))) {
            $feedback = "The build failed. javac output:`n``````n$(Read-Text (Join-Path $attemptDir 'build.log'))`n``````"
            continue
        }
        if (-not (Invoke-Captures $spec $shotsDir (Join-Path $attemptDir 'capture.log'))) {
            $feedback = "Building worked but a capture scenario failed:`n``````n$(Read-Text (Join-Path $attemptDir 'capture.log'))`n``````"
            $errors = Get-ChildItem $shotsDir -Filter *.err.log | ForEach-Object { "--- $($_.Name)`n" + (Get-Content $_.FullName -Tail 40 | Out-String) }
            $feedback += "`n" + ($errors -join "`n")
            continue
        }

        # 3. review package
        Invoke-GitRaw add -A -N | Out-Null
        $diffPath = Join-Path $attemptDir 'changes.diff'
        Write-Text $diffPath ((& git diff $base) -join "`n")
        $shots = @(Get-ChildItem $shotsDir -Filter *.png | ForEach-Object { $_.FullName })
        $notes = Join-Path $shotsDir 'notes.txt'
        $reviews = @()
        $fingerprint = Get-TreeFingerprint
        foreach ($reviewer in $reviewers) {
            Write-Step "Review: $reviewer"
            $verdictPath = Join-Path $attemptDir "verdict-$reviewer.json"
            $request = [pscustomobject]@{
                id = "$($spec.id)-attempt-$attempt-$reviewer"; reviewer = $reviewer; attemptDir = $attemptDir
                spec = $spec.path; reference = (Join-Path $refsDir $spec.reference); diff = $diffPath
                summary = (Join-Path $attemptDir 'implementer-summary.md'); screenshots = $shots
                notes = $(if (Test-Path $notes) { $notes } else { '' }); verdict = $verdictPath
                minFidelity = $spec.min_fidelity; prompt = ''
            }
            $request.prompt = New-Prompt "reviewer-$reviewer.md" @{
                CHARTER = $charter; VOTE = $voteRule; WEIGHT = $weights[$reviewer]
                SCREENSHOT_NAMES = (($shots | ForEach-Object { Split-Path $_ -Leaf }) -join ', ')
                REVIEWER = $reviewer; SPEC = $request.spec; REFERENCE = $request.reference; DIFF = $diffPath
                SUMMARY = $request.summary; SCREENSHOTS = ($shots -join "`n- "); NOTES = $request.notes
                VERDICT = $verdictPath; MIN_FIDELITY = $spec.min_fidelity
                DATA_CHECK = $(if ($reviewer -eq 'copilot') {
                    'Look rows up in the extracted tables listed in GAME_DATA.md (read-only) with `python -X utf8 C:/Projects/poe-extract/scripts/lookup.py <table> <column>==<value> [--cols A,B]` (e.g. `lookup.py mods Id==MonsterRare2`). Don''t use `--dump`: it writes files.'
                } else {
                    'Don''t run any: in this session they are refused, and a refused command ends your review without a verdict. Copilot checks the numbers in the game data; for a number you can see on screen, compare it with the value the reference file gives.'
                })
            } (Join-Path $attemptDir "reviewer-$reviewer-prompt.md")
            switch ($reviewer) {
                'antigravity' { Invoke-AntigravityReview $request $verdictPath }
                'copilot' { Invoke-CopilotReview $request }
                'deepseek' { Invoke-DeepSeekReview $request }
            }
            $reviewLog = Join-Path $attemptDir "$reviewer.log"
            if (-not (Test-Path $verdictPath) -and (Test-OutOfQuota $reviewLog)) { Stop-OutOfQuota $reviewer $reviewLog }
            $verdict = Read-Verdict $verdictPath $reviewer
            if ($reviewer -eq 'copilot') { Set-CopilotModel $verdict (Join-Path $attemptDir 'copilot.log') $verdictPath }
            if ((Get-TreeFingerprint) -ne $fingerprint) {
                $verdict.verdict = 'fail'
                $verdict.bugs = @($verdict.bugs) + "$reviewer changed files in the repository (reviewers must only write their verdict). Review discarded."
                Write-Host "$reviewer modified the working tree; see git diff" -ForegroundColor Red
                $fingerprint = Get-TreeFingerprint
            }
            $reviews += $verdict
            Write-Host ("{0}: {1}, fidelity {2}/10, {3} bug(s)" -f $reviewer, $verdict.verdict, $verdict.fidelity, @($verdict.bugs | Where-Object { $_ }).Count)
        }

        # 4. decide: weighted vote, accepted when the passing weight is more than half the total
        $passWeight = 0; $totalWeight = 0
        foreach ($review in $reviews) {
            $totalWeight += $weights[$review.reviewer]
            if (Test-Pass $review $spec) { $passWeight += $weights[$review.reviewer] }
        }
        Write-Host "Vote: $passWeight of $totalWeight for (more than half needed)" -ForegroundColor Cyan
        if ($passWeight * 2 -gt $totalWeight) { $accepted = $true; break }
        $feedback = "The feature was rejected: $voteRule A pass means verdict pass, no bugs, fidelity >= $($spec.min_fidelity). This attempt got $passWeight of $totalWeight. Fix every bug any reviewer lists. Their reviews of attempt ${attempt}:`n"
        foreach ($review in $reviews) {
            $feedback += "`n### $($review.reviewer): $($review.verdict), fidelity $($review.fidelity)/10`n``````json`n$($review | ConvertTo-Json -Depth 6)`n``````"
        }
        $feedback += "`n`nScreenshots of that attempt: $shotsDir"
    }

    # 5. commit or park
    Invoke-GitRaw add -A | Out-Null
    if ($accepted) {
        $message = $spec.title
        Assert-CleanMessage $message
        Invoke-Git commit -q -m $message | Out-Null
        Invoke-Git switch -q $BaseBranch | Out-Null
        Invoke-Git merge -q --ff-only $branch | Out-Null
        Invoke-Git branch -q -d $branch | Out-Null
        Update-Todo $spec
        if ($Push) { Invoke-Git push -q origin $BaseBranch | Out-Null }
        Set-SpecState $spec.id 'done' "accepted on attempt $attempt"
        Write-Step "ACCEPTED: $($spec.title)"
        $featuresDone++
    } else {
        $message = "WIP (rejected): $($spec.title)"
        Assert-CleanMessage $message
        if (& git status --porcelain) { Invoke-Git commit -q -m $message | Out-Null }
        Invoke-Git switch -q $BaseBranch | Out-Null
        Set-SpecState $spec.id 'blocked' "rejected $MaxAttempts times; work kept on branch $branch; last feedback in $runDir"
        Write-Step "BLOCKED: $($spec.title) (kept on $branch). Moving on."
    }
}
