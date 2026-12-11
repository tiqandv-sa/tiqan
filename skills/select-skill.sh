#!/bin/sh
# Lightweight YAML frontmatter reader for skills/*/SKILL.md (POSIX sh / Termux compatible).
# Prints only name + description so small local models don't load full instructions upfront.

SKILLS_DIR="${1:-$(dirname "$0")}"

for f in "$SKILLS_DIR"/*/SKILL.md; do
    [ -f "$f" ] || continue
    awk '
        BEGIN { in_fm = 0; name = ""; desc = "" }
        /^---[[:space:]]*$/ {
            if (in_fm == 0) { in_fm = 1; next }
            else { exit }
        }
        in_fm == 1 {
            if ($0 ~ /^name:[[:space:]]*/) {
                sub(/^name:[[:space:]]*/, "", $0)
                name = $0
            } else if ($0 ~ /^description:[[:space:]]*/) {
                sub(/^description:[[:space:]]*/, "", $0)
                desc = $0
            }
        }
        END {
            if (name != "") printf "- **%s**: %s (%s)\n", name, desc, FILENAME
        }
    ' "$f"
done
