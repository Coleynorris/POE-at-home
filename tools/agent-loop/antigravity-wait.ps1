# Run by the Antigravity session: waits until run-loop.ps1 asks for a review, then prints
# the request (JSON) and the path of the prompt to follow. Exits after -WaitMin minutes
# with NO_REQUEST so the agent's terminal call doesn't hang forever; just run it again.
# Usage: powershell -NoProfile -ExecutionPolicy Bypass -File tools/agent-loop/antigravity-wait.ps1
param([int]$WaitMin = 10)
$queue = Join-Path $PSScriptRoot 'queue\antigravity'
New-Item -ItemType Directory -Force $queue | Out-Null
$deadline = (Get-Date).AddMinutes($WaitMin)
while ((Get-Date) -lt $deadline) {
    foreach ($file in (Get-ChildItem $queue -Filter *.json -ErrorAction SilentlyContinue | Sort-Object LastWriteTime)) {
        $request = Get-Content $file.FullName -Raw | ConvertFrom-Json
        if (Test-Path $request.verdict) { continue }   # already answered
        Write-Output "REVIEW_REQUEST $($file.FullName)"
        Write-Output "PROMPT $($request.prompt)"
        Write-Output "VERDICT_FILE $($request.verdict)"
        exit 0
    }
    Start-Sleep -Seconds 5
}
Write-Output 'NO_REQUEST (run this script again to keep waiting)'
exit 0
