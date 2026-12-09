# The loop's gate rules: what makes a review a pass, what is written down when a feature is accepted,
# the checks a spec must pass before any tokens are spent on it, and what the planner is given.
# Kept apart from run-loop.ps1 (which dot-sources it) so test-gate.ps1 can check these rules
# without running the loop. Nothing here calls git or an agent.

# The lowest fidelity a reviewer may pass a feature with. Fixed here: a spec can ask for more, never less.
$MinFidelity = 7

# After this many accepted features the planner writes a refactor spec (TODO.md, item RF01) before the next
# feature. A refactor spec's name starts with "<number>-refactor". $RefactorBase is the last spec accepted
# before the refactor of December 2026: the count starts after it.
$RefactorEvery = 10
$RefactorBase = 115

# How many features were accepted since the last refactor round. $state: state.json as read by
# ConvertFrom-Json (one property per spec, with its status).
function Get-FeaturesSinceRefactor($state) {
    $last = $RefactorBase
    $features = @()
    if (-not $state) { return 0 }
    foreach ($entry in $state.PSObject.Properties) {
        if ($entry.Value.status -ne 'done' -or $entry.Name -notmatch '^(\d+)-') { continue }
        $number = [int]$Matches[1]
        if ($entry.Name -match '^\d+-refactor') {
            if ($number -gt $last) { $last = $number }
        } else {
            $features += $number
        }
    }
    return @($features | Where-Object { $_ -gt $last }).Count
}

# The reviewers of a spec: all of them, except for a refactor spec ("<number>-refactor-..."), which shows
# nothing new on screen and reads no game table: the code reviewer alone (when it is in the panel).
function Get-ReviewersFor($specId, $reviewers) {
    if ($specId -match '^\d+-refactor' -and $reviewers -contains 'claude-code') { return @('claude-code') }
    return @($reviewers)
}

# The line the planner reads about the refactor round.
function Get-RefactorLine($state) {
    $since = Get-FeaturesSinceRefactor $state
    if ($since -ge $RefactorEvery) {
        return "A refactor round is **due**: $since features were accepted since the last one (one is due every $RefactorEvery)."
    }
    return "A refactor round is not due: $since of $RefactorEvery features accepted since the last one."
}

function Get-GateText($item) {
    if ($null -eq $item) { return '' }
    if ($item -is [string]) { return $item }
    return ($item | ConvertTo-Json -Depth 4 -Compress)
}

# A criterion's state: 'met', 'not_met' or 'waived'. Older verdicts only say "met": true / false.
function Get-CriterionState($criterion) {
    $state = "$($criterion.state)".Trim().ToLower()
    if ($state -in 'met', 'not_met', 'waived') { return $state }
    if ($criterion.met -eq $true) { return 'met' }
    return 'not_met'
}

# Why a verdict does not pass the gate, one line per reason; empty = it passes.
# The reviewer's own "verdict: pass" is not enough: the script checks every criterion itself.
function Get-GateFailures($verdict, $minFidelity = $MinFidelity) {
    $why = @()
    if ("$($verdict.verdict)" -ne 'pass') { $why += "verdict is '$($verdict.verdict)'" }
    $fidelity = 0.0
    if (-not [double]::TryParse("$($verdict.fidelity)", [Globalization.NumberStyles]::Float, [Globalization.CultureInfo]::InvariantCulture, [ref]$fidelity)) { $fidelity = 0.0 }
    if ($fidelity -lt [double]$minFidelity) { $why += "fidelity $($verdict.fidelity) is under $minFidelity" }
    $bugs = @($verdict.bugs | Where-Object { $_ })
    if ($bugs.Count -gt 0) { $why += "$($bugs.Count) bug(s) listed" }
    $criteria = @($verdict.criteria | Where-Object { $_ })
    if ($criteria.Count -eq 0) { $why += 'no criterion was judged' }
    foreach ($criterion in $criteria) {
        $state = Get-CriterionState $criterion
        if ($state -eq 'not_met') { $why += "$($criterion.id) is not met" }
        elseif ($state -eq 'waived' -and -not "$($criterion.waiver)".Trim()) {
            $why += "$($criterion.id) is waived without a 'waiver' reason (the spec issue that makes it impossible)"
        }
    }
    return $why
}

function Test-Pass($verdict, $spec) {
    $bar = [Math]::Max([double]$MinFidelity, [double]$spec.min_fidelity)
    return (@(Get-GateFailures $verdict $bar).Count -eq 0)
}

# The lines an accepted feature adds to spec-issues.md: every waived criterion and every spec issue
# the reviewers wrote. A human fixes specs, so this file is where they are told.
function Get-SpecIssueLines($spec, $reviews) {
    $lines = @()
    foreach ($review in $reviews) {
        foreach ($criterion in @($review.criteria | Where-Object { $_ })) {
            if ((Get-CriterionState $criterion) -eq 'waived') {
                $lines += "- WAIVED $($criterion.id) ($($review.reviewer)): $(Get-GateText $criterion.waiver)"
            }
        }
        foreach ($issue in @($review.spec_issues | Where-Object { $_ })) {
            $lines += "- $($review.reviewer): $(Get-GateText $issue)"
        }
    }
    return $lines
}

# The lines an accepted feature adds to BACKLOG.md: what the reviewers found that did not fail it.
function Get-BacklogLines($spec, $reviews) {
    $lines = @()
    foreach ($review in $reviews) {
        foreach ($fix in @($review.fixes | Where-Object { $_ })) { $lines += "- [ ] fix ($($review.reviewer)): $(Get-GateText $fix)" }
        foreach ($difference in @($review.differences_from_game | Where-Object { $_ })) {
            $lines += "- [ ] differs from the game ($($review.reviewer)): $(Get-GateText $difference)"
        }
    }
    return $lines
}

# Appends a dated section for one spec to a tracked notes file (BACKLOG.md, spec-issues.md).
function Add-LoopNotes($path, $heading, $spec, $lines) {
    if (@($lines).Count -eq 0) { return $false }
    $utf8 = New-Object Text.UTF8Encoding $false
    $text = $(if (Test-Path $path) { [IO.File]::ReadAllText($path, $utf8) } else { "# $heading`n" })
    $text = $text.TrimEnd() + "`n`n## $($spec.id) ($(Get-Date -Format 'yyyy-MM-dd'))`n" + (@($lines) -join "`n") + "`n"
    [IO.File]::WriteAllText($path, $text, $utf8)
    return $true
}

# The capture scenario names the game knows, read from the sources' registry lines.
function Get-KnownScenarios($repo) {
    $names = @{}
    foreach ($root in 'src', 'test') {
        $dir = Join-Path $repo $root
        if (-not (Test-Path $dir)) { continue }
        Get-ChildItem $dir -Recurse -Filter *.java | Select-String -Pattern '(?:SCENARIOS\.put|register)\("([a-z0-9_]+)"' -AllMatches |
            ForEach-Object { foreach ($match in $_.Matches) { $names[$match.Groups[1].Value] = $true } }
    }
    return @($names.Keys)
}

# What is wrong with a spec before any agent reads it; empty = fine. A spec with a problem is
# blocked and written to spec-issues.md instead of costing three attempts.
function Get-SpecLint($spec, $knownScenarios) {
    $problems = @()
    if ($spec.todo_item -and "$($spec.completes_item)".Trim().ToLower() -notin @('yes', 'no', 'true', 'false')) {
        $problems += "front matter has no 'completes_item: yes | no' (does this spec finish its TODO item, or is it one slice?)"
    }
    $section = ''
    if ($spec.text -match '(?s)\n#+\s*Capture scenarios\s*\r?\n(.*?)(\n#+\s|\z)') { $section = $Matches[1] }
    foreach ($name in $spec.scenarioList) {
        if ($name -notin $knownScenarios -and $section -notmatch [regex]::Escape($name)) {
            $problems += "scenario '$name' is neither in the game nor described under 'Capture scenarios'"
        }
    }
    if ($spec.text -match '(?i)system property[^.\n]*(old|before|restore)[^.\n]*behaviou?r|switch[^.\n]*restores? the old') {
        $problems += 'asks for a switch that brings an old bug back for before/after shots: take the before shots from the base commit''s build instead'
    }
    return $problems
}

# The TODO items the planner may take next, in the order of the "Priority order" section:
# unticked, named in that section's list, and not waiting for the user ([USER]).
# Each is the item's own lines (its "- [ ]" line and the indented lines under it).
function Get-PlannerCandidates($todoLines) {
    $start = -1; $end = $todoLines.Count
    for ($i = 0; $i -lt $todoLines.Count; $i++) {
        if ($start -lt 0 -and $todoLines[$i] -match '^## Priority order') { $start = $i; continue }
        if ($start -ge 0 -and $todoLines[$i] -match '^## ') { $end = $i; break }
    }
    if ($start -lt 0) { return @() }
    # Only the ordered list counts: the scope paragraph above it names the paused items.
    $from = $start
    for ($i = $start; $i -lt $end; $i++) { if ($todoLines[$i] -match '^(First of all|\d+\.)') { $from = $i; break } }
    $ids = @()
    foreach ($line in $todoLines[$from..($end - 1)]) {
        foreach ($match in [regex]::Matches($line, '\b[A-Z]{1,3}\d{2}[a-z]?(?:-[A-Z]{2,5})?\b')) {
            if ($match.Value -notin $ids) { $ids += $match.Value }
        }
    }
    $candidates = @()
    foreach ($id in $ids) {
        for ($i = 0; $i -lt $todoLines.Count; $i++) {
            if (-not $todoLines[$i].StartsWith("- [ ] $id ")) { continue }
            $block = @($todoLines[$i])
            for ($j = $i + 1; $j -lt $todoLines.Count -and $todoLines[$j].StartsWith('  '); $j++) { $block += $todoLines[$j] }
            if (($block -join "`n") -notmatch '\[USER\]') { $candidates += [pscustomobject]@{ id = $id; lines = $block } }
            break
        }
    }
    return $candidates
}

# The part of TODO.md the planner needs: how to read it, the decisions, the priority order and the
# next candidates in full. The whole file is 1,600 lines; this is a tenth of it.
function Get-PlannerExtract($todoLines, $candidates, $take = 3) {
    $keep = @()
    $wanted = '^## (How to read this plan|Decisions \(agreed\)|Priority order)'
    $copying = $false
    foreach ($line in $todoLines) {
        if ($line -match '^## ') { $copying = ($line -match $wanted) }
        if ($copying) { $keep += $line }
    }
    $keep += '', "## The next items you may take (first of $(@($candidates).Count) open in the priority list)"
    foreach ($candidate in @($candidates | Select-Object -First $take)) { $keep += $candidate.lines; $keep += '' }
    return $keep
}
