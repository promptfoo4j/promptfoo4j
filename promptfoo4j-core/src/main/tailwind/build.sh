#!/bin/sh
# Compiles the style of the HTML report. Run it after changing report.html, report.js or report.css.
# Only this script needs Node: the result is committed.
set -e
cd "$(dirname "$0")"
work=$(mktemp -d)
trap 'rm -rf "$work"' EXIT
npm install --silent --no-audit --no-fund --prefix "$work" tailwindcss@4.1.18 @tailwindcss/cli@4.1.18
ln -s "$work/node_modules" node_modules
trap 'rm -rf "$work" node_modules' EXIT
node_modules/.bin/tailwindcss --minify -i report.css -o ../resources/io/github/promptfoo4j/core/report/report.css
