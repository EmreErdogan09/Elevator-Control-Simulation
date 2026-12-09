@echo off
rem Runs one scenario with all three strategies and prints only the statistics.
rem Usage, from the project folder after "mvn package":
rem   scenarios\compare.bat morning-rush      (or break-time, breakdown)
if "%~1"=="" (
  echo Usage: scenarios\compare.bat morning-rush^|break-time^|breakdown
  exit /b 1
)
for %%s in (nearest direction workload) do (
  echo ===== %%s =====
  java -jar target\elevator.jar --strategy %%s < scenarios\%~1.txt | findstr /C:"Average" /C:"Longest" /C:"completed" /C:"travelled" /C:"not served"
)
