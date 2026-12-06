@echo off
title Setup Git Baseline
echo Setting up Git identity and baseline commit...

git config user.name "SNV"
git config user.email "cinnamon@freedomplayer.local"

if not exist ".git" (
    echo Initializing Git repository...
    git init
)

echo Adding all files...
git add .

echo Creating baseline commit...
git commit -m "Baseline import: clean dev94 handover"

echo.
echo ========================================================
echo Git baseline created successfully!
echo You are safe. Any mistake by a new agent can be undone.
echo ========================================================
pause
