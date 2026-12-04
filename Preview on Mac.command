#!/bin/bash
# Opens the allblue site, app included, at http://localhost:8000
# Close this Terminal window to stop the preview.
cd "$(dirname "$0")"
PORT=8000
while lsof -i :$PORT >/dev/null 2>&1; do PORT=$((PORT+1)); done
echo ""
echo "  allblue preview running at http://localhost:$PORT"
echo "  Close this window to stop it."
echo ""
(sleep 1; open "http://localhost:$PORT/") &
python3 -m http.server $PORT
