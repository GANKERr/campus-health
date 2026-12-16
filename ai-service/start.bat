@echo off
chcp 65001 >nul
rem ============================================
rem  Campus Health AI Service - One-click launcher
rem  (listen on http://localhost:5000)
rem ============================================
cd /d %~dp0

rem Detect a usable Python command (python first, then py -3)
set "PYCMD=python"
where python >nul 2>nul
if errorlevel 1 set "PYCMD=py -3"

if exist .venv\Scripts\python.exe goto :deps

echo [1/3] First run: creating Python venv with %PYCMD% ...
%PYCMD% -m venv .venv
if errorlevel 1 goto :nopy

:deps
echo [2/3] Checking and installing dependencies ...
.venv\Scripts\python.exe -m pip install -r requirements.txt -q

if exist model.pkl goto :start

echo [INFO] model.pkl missing. Training IsolationForest model offline ...
.venv\Scripts\python.exe train.py
if errorlevel 1 goto :trainerr

:start
echo [3/3] Starting AI health service: http://localhost:5000
echo       Keep this window open. Press Ctrl+C to stop.
.venv\Scripts\python.exe app.py
echo [EXIT] AI service stopped.
pause
exit /b 0

:nopy
echo [ERROR] Python not found. Please install Python 3.8+ and check "Add to PATH", then rerun.
pause
exit /b 1

:trainerr
echo [ERROR] Model training failed, see messages above.
pause
exit /b 1
