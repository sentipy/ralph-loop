param(
    [int]$MaxIterations = 20,
    [string]$Model = "sonnet",
    [string]$PromptFile = "PROMPT.md",
    [switch]$Stats
)

$COMPLETE_SIGNAL = [regex]::Escape('<promise>COMPLETE</promise>')

if (-not (Test-Path $PromptFile)) {
    Write-Host "Error: $PromptFile not found. Create it with your task prompt."
    exit 1
}

$Iteration = 0
Write-Host "Starting Ralph Loop (max iterations: $MaxIterations, model: $Model, stats: $Stats)"

while ($Iteration -lt $MaxIterations) {
    $Iteration++
    Write-Host "=== Iteration $Iteration / $MaxIterations ==="

    $prompt = Get-Content $PromptFile -Raw

    if ($Stats) {
        # JSON mode with usage stats (output shown after iteration)
        $raw = claude -p --dangerously-skip-permissions --model $Model --output-format json $prompt
        $raw | Out-File -FilePath output.json -Encoding utf8
        $json = $raw | ConvertFrom-Json

        Write-Host $json.result

        Write-Host ''
        Write-Host "--- Iteration $Iteration Stats ---"
        Write-Host "Cost:     $($json.total_cost_usd) USD"
        Write-Host "Duration: $($json.duration_ms)ms"
        Write-Host "Turns:    $($json.num_turns)"
        Write-Host ''
        Write-Host 'Subscription usage:'
        try { npx ccusage@latest blocks --compact }
        catch { Write-Host '  (install ccusage for subscription tracking: npm install -g ccusage)' }
        Write-Host '---'

        if ($json.result -match $COMPLETE_SIGNAL) {
            Write-Host "All tasks complete after $Iteration iterations!"
            break
        }
    }
    else {
        # Real-time streaming mode (default)
        if (Test-Path output.jsonl) { Remove-Item output.jsonl }

        claude -p --dangerously-skip-permissions --model $Model --output-format stream-json --verbose $prompt |
                ForEach-Object {
                    $line = $_
                    Add-Content -Path output.jsonl -Value $line
                    try {
                        $event = $line | ConvertFrom-Json -ErrorAction Stop
                        if ($event.type -eq 'assistant') {
                            foreach ($block in $event.message.content) {
                                switch ($block.type) {
                                    'text'        { Write-Host $block.text }
                                    'tool_use'    {
                                        $detail = ($block.input | ConvertTo-Json -Compress -Depth 1) -replace '.{200,}', '$&...'
                                        Write-Host "[TOOL] $($block.name): $detail"
                                    }
                                    'tool_result' {
                                        $content = if ($block.content) { $block.content | ConvertTo-Json -Compress -Depth 1 } else { '' }
                                        Write-Host "[DONE] $content"
                                    }
                                }
                            }
                        }
                    }
                    catch { }
                }

        if (Test-Path output.jsonl) {
            # Check only the final result event (ignores prompt echo and intermediate messages)
            $found = Get-Content output.jsonl | ForEach-Object {
                try {
                    $evt = $_ | ConvertFrom-Json -ErrorAction Stop
                    if ($evt.type -eq 'result' -and $evt.result -match $COMPLETE_SIGNAL) { $true }
                } catch { }
            }
            if ($found -contains $true) {
                Write-Host "All tasks complete after $Iteration iterations!"
                break
            }
        }
    }

    Start-Sleep -Seconds 5
}

if ($Iteration -eq $MaxIterations) {
    Write-Host "Reached max iterations ($MaxIterations). Review progress.txt for status."
}