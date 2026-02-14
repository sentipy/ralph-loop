#!/bin/bash
MAX_ITERATIONS=${1:-20}
MODEL=${2:-sonnet}
STATS=${3:-false}
ITERATION=0
PROMPT_FILE="PROMPT.md"

if [ ! -f "$PROMPT_FILE" ]; then
  echo "Error: $PROMPT_FILE not found. Create it with your task prompt."
  exit 1
fi

echo "Starting Ralph Loop (max iterations: $MAX_ITERATIONS, model: $MODEL, stats: $STATS)"

while [ $ITERATION -lt $MAX_ITERATIONS ]; do
  ITERATION=$((ITERATION + 1))
  echo "=== Iteration $ITERATION / $MAX_ITERATIONS ==="

  if [ "$STATS" = "true" ]; then
    # JSON mode with usage stats (output shown after iteration)
    claude -p --dangerously-skip-permissions --model "$MODEL" --output-format json "$(cat $PROMPT_FILE)" > output.json

    jq -r '.result' output.json

    echo ""
    echo "--- Iteration $ITERATION Stats ---"
    echo "Cost:     $(jq -r '.total_cost_usd' output.json) USD"
    echo "Duration: $(jq -r '.duration_ms' output.json)ms"
    echo "Turns:    $(jq -r '.num_turns' output.json)"
    echo ""
    echo "Subscription usage:"
    npx ccusage@latest blocks --compact 2>/dev/null || echo "  (install ccusage for subscription tracking: npm install -g ccusage)"
    echo "---"

    if jq -r '.result' output.json | grep -q "<promise>COMPLETE</promise>"; then
      echo "All tasks complete after $ITERATION iterations!"
      break
    fi
  else
    # Real-time streaming mode (default)
    claude -p --dangerously-skip-permissions --model "$MODEL" --output-format stream-json --verbose \
      "$(cat $PROMPT_FILE)" | tee output.jsonl | \
      jq -r '
        if .type == "assistant" then
          (.message.content[]? |
            if .type == "text" then .text
            elif .type == "tool_use" then "🔧 " + .name + ": " + (.input | tostring | .[0:200])
            elif .type == "tool_result" then "✅ " + (.content // "" | tostring | .[0:200])
            else empty end)
        else empty end
      '

    # Check only the final result event (ignores prompt echo and intermediate messages)
    if jq -r 'select(.type == "result") | .result // empty' output.jsonl 2>/dev/null | grep -q "<promise>COMPLETE</promise>"; then
      echo "All tasks complete after $ITERATION iterations!"
      break
    fi
  fi
done

if [ $ITERATION -eq $MAX_ITERATIONS ]; then
  echo "Reached max iterations ($MAX_ITERATIONS). Review progress.txt for status."
fi