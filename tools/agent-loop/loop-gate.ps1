# The loop's gate rules: what makes a review a pass, what is written down when a feature is accepted,
# the checks a spec must pass before any tokens are spent on it, and what the planner is given.
# Kept apart from run-loop.ps1 (which dot-sources it) so test-gate.ps1 can check these rules
# without running the loop. Nothing here calls git or an agent.

# The lowest fidelity a reviewer may pass a feature with. Fixed here: a spec can ask for more, never less.
$MinFidelity = 7

# Waivers (the rule is in prompts/reviewer-charter.md). A reviewer may waive a criterion only by proving,
# with numbers, that it cannot be met as written. The script can't judge the proof, but it refuses what is
# plainly not one: a waiver shorter than a sentence or without a single number, and more than $MaxWaived
# waived criteria in one verdict (a spec that wrong is repaired, not passed).
$MaxWaived = 2
$MinWaiverLength = 40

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
    $waived = 0
    foreach ($criterion in $criteria) {
        $state = Get-CriterionState $criterion
        if ($state -eq 'not_met') { $why += "$($criterion.id) is not met" }
        elseif ($state -eq 'waived') {
            $waived++
            $reason = "$(Get-GateText $criterion.waiver)".Trim()
            if (-not $reason) {
                $why += "$($criterion.id) is waived without a 'waiver' reason (the spec issue that makes it impossible)"
            } elseif ($reason.Length -lt $MinWaiverLength -or $reason -notmatch '\d') {
                $why += "$($criterion.id) is waived without proof (the waiver must give the numbers, or the two spec lines, that make it impossible)"
            }
        }
    }
    if ($waived -gt $MaxWaived) { $why += "$waived criteria are waived (at most $MaxWaived): a spec that wrong is repaired, not passed" }
    return $why
}

# The criteria the reviewers say cannot be met as written, whatever the implementer does: flagged by at
# least two reviewers (by the only one, on a one-reviewer panel), at least one of them failing it for that
# reason (`"state": "not_met", "spec_fault": true`). A criterion that is only waived needs no repair: the
# feature can pass with it. Each entry: id, the reviewers, their notes.
function Get-SpecFaults($reviews) {
    $byId = @{}
    foreach ($review in @($reviews)) {
        foreach ($criterion in @($review.criteria | Where-Object { $_ })) {
            $state = Get-CriterionState $criterion
            $fault = ($state -eq 'not_met' -and "$($criterion.spec_fault)" -eq 'True')
            if (-not $fault -and $state -ne 'waived') { continue }
            $id = "$($criterion.id)"
            if (-not $byId.ContainsKey($id)) { $byId[$id] = [pscustomobject]@{ id = $id; reviewers = @(); notes = @(); blocking = $false } }
            $byId[$id].reviewers += "$($review.reviewer)"
            $byId[$id].notes += "$($review.reviewer) ($state): " + (Get-GateText $(if ($state -eq 'waived') { $criterion.waiver } else { $criterion.evidence }))
            if ($fault) { $byId[$id].blocking = $true }
        }
    }
    $needed = [Math]::Min(2, @($reviews).Count)
    return @($byId.Values | Where-Object { @($_.reviewers).Count -ge $needed -and $_.blocking } | Sort-Object id)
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
function Get-SpecLint($spec, $knownScenarios, $todoLines = $null, $refsDir = '') {
    $problems = @()
    # The reference must be a file of references/ (spec 125 named it with a folder; the loop did not find
    # it, and the feature was built and reviewed without its reference).
    if ($refsDir -and $spec.reference -and -not (Test-Path (Join-Path $refsDir (Split-Path "$($spec.reference)" -Leaf)))) {
        $problems += "reference '$($spec.reference)' is not a file in references/"
    }
    # Criteria are counted in the Acceptance criteria section only: a capture step whose wrapped line starts
    # with "AC8. Stop." is not a second AC8 (specs 128 and 133 were blocked for that).
    $criteria = "$($spec.text)"
    $section = [regex]::Match($criteria, '(?ms)^#{1,2}\s*Acceptance criteria[^\n]*\n(.*?)(?=^#{1,2}\s|\z)')
    if ($section.Success) { $criteria = $section.Groups[1].Value }
    $ids = @([regex]::Matches($criteria, '(?m)^\s*(?:[-*]\s+|\d+\.\s+)?\**(AC\d+)\b') | ForEach-Object { $_.Groups[1].Value })
    if ($spec.text -and $ids.Count -eq 0) { $problems += 'no acceptance criterion found (lines starting with AC1, AC2, ...)' }
    $twice = @($ids | Group-Object | Where-Object { $_.Count -gt 1 } | ForEach-Object { $_.Name })
    if ($twice.Count) { $problems += "acceptance criteria numbered twice: $($twice -join ', ')" }
    # The loop ticks the TODO line that starts with todo_item: when no open line does, the item is never
    # ticked and the planner takes it again.
    if ($todoLines -and $spec.todo_item -and -not @($todoLines | Where-Object { $_.StartsWith('- [ ] ' + $spec.todo_item) }).Count) {
        $problems += "todo_item '$($spec.todo_item)' is not the start of an unchecked line of TODO.md"
    }
    if ($spec.todo_item -and "$($spec.completes_item)".Trim().ToLower() -notin @('yes', 'no', 'true', 'false')) {
        $problems += "front matter has no 'completes_item: yes | no' (does this spec finish its TODO item, or is it one slice?)"
    }
    $section = ''
    if ($spec.text -match '(?s)\n#+\s*Capture scenarios[^\n]*\n(.*?)(\n#+\s|\z)') { $section = $Matches[1] }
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
function Get-PlannerCandidates($todoLines, $skips = $null) {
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
            $skipped = $skips -and $skips.$id -and $skips.$id.hash -eq (Get-TextHash ($block -join "`n"))
            if (($block -join "`n") -notmatch '\[USER\]' -and -not $skipped) { $candidates += [pscustomobject]@{ id = $id; lines = $block } }
            break
        }
    }
    return $candidates
}

function Get-TextHash($text) {
    $sha = [Security.Cryptography.SHA1]::Create()
    return [BitConverter]::ToString($sha.ComputeHash([Text.Encoding]::UTF8.GetBytes("$text"))).Replace('-', '').Substring(0, 12)
}

# Items the planner could not start are skipped until their text in TODO.md changes (the user answered,
# or a needed item got done and was noted there) or $SkipDays days pass. $skips: planner-skips.json as
# read by ConvertFrom-Json (one property per item id: hash, reason, date). Returns it without the entries
# that are over, as a hashtable ready to be written back.
$SkipDays = 3
function Get-LiveSkips($skips, $todoLines, $now = (Get-Date)) {
    $live = [ordered]@{}
    if (-not $skips) { return $live }
    foreach ($entry in $skips.PSObject.Properties) {
        $age = 999.0
        try { $age = ($now - [datetime]$entry.Value.date).TotalDays } catch { }
        if ($age -gt $SkipDays) { continue }
        $block = @()
        for ($i = 0; $i -lt $todoLines.Count; $i++) {
            if (-not $todoLines[$i].StartsWith("- [ ] $($entry.Name) ")) { continue }
            $block = @($todoLines[$i])
            for ($j = $i + 1; $j -lt $todoLines.Count -and $todoLines[$j].StartsWith('  '); $j++) { $block += $todoLines[$j] }
            break
        }
        if ($block.Count -and (Get-TextHash ($block -join "`n")) -eq $entry.Value.hash) { $live[$entry.Name] = $entry.Value }
    }
    return $live
}

# A new skip entry for a TODO item the planner could not start.
function New-Skip($id, $todoLines, $reason, $now = (Get-Date)) {
    $block = @()
    for ($i = 0; $i -lt $todoLines.Count; $i++) {
        if (-not $todoLines[$i].StartsWith("- [ ] $id ")) { continue }
        $block = @($todoLines[$i])
        for ($j = $i + 1; $j -lt $todoLines.Count -and $todoLines[$j].StartsWith('  '); $j++) { $block += $todoLines[$j] }
        break
    }
    return [pscustomobject]@{ hash = (Get-TextHash ($block -join "`n")); reason = "$reason"; date = $now.ToString('s') }
}

# The blocked feature the loop retries by itself next, or $null. Each blocked feature gets one automatic
# retry (with its spec looked at again first), once $RetryAfter other features have ended since it was
# blocked, so a bad hour or a wrong spec doesn't cost the feature for good. Features blocked by the spec
# lint or the spec check are not retried: nothing was built. After its automatic retry a feature that is
# still blocked waits for the user (NEEDS-USER.md).
$RetryAfter = 2
function Get-AutoRetry($state, $force = $false) {
    if (-not $state) { return $null }
    $entries = @($state.PSObject.Properties)
    foreach ($entry in @($entries | Where-Object { $_.Value.status -eq 'blocked' } | Sort-Object { "$($_.Value.date)" })) {
        if ("$($entry.Value.autoRetried)" -eq 'True' -or "$($entry.Value.note)" -notmatch 'last feedback in ') { continue }
        $later = @($entries | Where-Object { $_.Name -ne $entry.Name -and "$($_.Value.date)" -gt "$($entry.Value.date)" }).Count
        if ($force -or $later -ge $RetryAfter) { return $entry.Name }
    }
    return $null
}

# How many features in a row ended blocked, counting back from the most recent one, and the hours since
# the last of them. When every feature fails, something they share is wrong (a reviewer, the build, the
# specs' source) and going on only burns usage: after $StreakLimit in a row the loop starts nothing new
# for $StreakWaitHours hours after the last one, says so in NEEDS-USER.md, then tries one more.
# Specs the lint refused are not counted: nothing was built for them.
$StreakLimit = 4
$StreakWaitHours = 12
function Get-BlockedStreak($state, $now = (Get-Date)) {
    $count = 0; $last = $null; $ids = @()
    if ($state) {
        foreach ($entry in @($state.PSObject.Properties | Where-Object { $_.Value.date } | Sort-Object { "$($_.Value.date)" } -Descending)) {
            if ("$($entry.Value.note)" -match '^spec lint') { continue }
            if ($entry.Value.status -ne 'blocked') { break }
            $count++; $ids += $entry.Name
            if (-not $last) { try { $last = [datetime]$entry.Value.date } catch { } }
        }
    }
    $hours = $(if ($last) { ($now - $last).TotalHours } else { 9999.0 })
    return [pscustomobject]@{ count = $count; hours = $hours; ids = $ids; waiting = ($count -ge $StreakLimit -and $hours -lt $StreakWaitHours)
        until = $(if ($last) { $last.AddHours($StreakWaitHours) } else { $now }) }
}

# NEEDS-USER.md: the one short list of what only the user can do, rewritten by the loop at every feature
# and every stop. $notes: lines about the loop's own state (why it is waiting), may be empty.
function Get-NeedsUserLines($todoLines, $state, $skips, $notes = @(), $now = (Get-Date)) {
    $lines = @('# What the loop needs from you', '',
        "Rewritten by the loop ($($now.ToString('yyyy-MM-dd HH:mm'))). Nothing here stops the loop by itself: it works on what it can and",
        'comes back to an item when its line in TODO.md changes. An empty section means nothing is waiting.', '')
    $lines += '## The loop itself'
    $lines += $(if (@($notes).Count) { @($notes | ForEach-Object { "- $_" }) } else { '- Nothing: it is running, or it stopped for a reason shown by `status.ps1`.' })
    $lines += '', '## Features blocked for good (the automatic retry also failed, or the spec could not be fixed)'
    $blocked = @()
    if ($state) {
        foreach ($entry in @($state.PSObject.Properties | Where-Object { $_.Value.status -eq 'blocked' })) {
            $waits = ("$($entry.Value.autoRetried)" -eq 'True' -or "$($entry.Value.note)" -notmatch 'last feedback in ')
            if ($waits) { $blocked += "- ``$($entry.Name)``: $("$($entry.Value.note)" -replace '\s+', ' '). Fix its spec in ``specs/`` and run the loop with ``-Retry $($entry.Name)``, or leave it." }
        }
    }
    $lines += $(if ($blocked.Count) { $blocked } else { '- None.' })
    $lines += '', '## TODO items the planner could not start (skipped until their text in TODO.md changes)'
    $skipLines = @()
    if ($skips) {
        foreach ($key in @($skips.Keys)) { $skipLines += "- ``$key``: $("$($skips[$key].reason)" -replace '\s+', ' ')" }
    }
    $lines += $(if ($skipLines.Count) { $skipLines } else { '- None.' })
    $lines += '', '## TODO items marked [USER] (only you can do them)'
    $user = @($todoLines | Where-Object { $_ -match '^- \[ \] .*\[USER\]' } | ForEach-Object { '- ' + $_.Substring(6) })
    $lines += $(if ($user.Count) { $user } else { '- None.' })
    $lines += '', '## Open decisions in TODO.md'
    $open = @(); $inOpen = $false
    foreach ($line in $todoLines) {
        if ($line -match '^## ') { $inOpen = ($line -match '^## Open decisions') }
        elseif ($inOpen -and $line -match '^- \[ \] (.*)$') {
            $text = $Matches[1]
            $open += '- ' + $(if ($text.Length -gt 140) { $text.Substring(0, 140) + '...' } else { $text })
        }
    }
    $lines += $(if ($open.Count) { $open } else { '- None.' })
    $lines += '', 'Waived criteria and spec problems of accepted features are in `spec-issues.md`; they need no action unless you disagree.'
    return $lines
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

# In backlog mode the planner may tick the BACKLOG.md lines its spec takes, and nothing else: true when
# $after differs from $before only by "- [ ]" lines that became "- [x]" lines (a note may follow the text).
function Test-BacklogTicksOnly($before, $after) {
    $old = @("$before" -split "`r?`n"); $new = @("$after" -split "`r?`n")
    if ($old.Count -ne $new.Count) { return $false }
    $ticked = 0
    for ($i = 0; $i -lt $old.Count; $i++) {
        if ($old[$i] -ceq $new[$i]) { continue }
        if (-not ($old[$i].StartsWith('- [ ] ') -and $new[$i].StartsWith('- [x] ' + $old[$i].Substring(6)))) { return $false }
        $ticked++
    }
    return ($ticked -gt 0)
}
