#!/usr/bin/env bash
# Play Life of Cork in your browser. Starts a small local server, then opens the game.
cd "$(dirname "$0")/web"
echo "Open http://localhost:8765 (Ctrl+C to stop). First load takes about 30 seconds."
(sleep 1; xdg-open http://localhost:8765 >/dev/null 2>&1) &
python3 -m http.server 8765 --bind 127.0.0.1
