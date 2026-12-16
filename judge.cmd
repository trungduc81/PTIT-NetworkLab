@echo off
setlocal EnableDelayedExpansion
cd /d "%~dp0"
chcp 65001 >nul

set "NEED_BUILD=0"
if not exist "target\classes\judge\AutoJudge.class" set "NEED_BUILD=1"
if not exist "target\classes\LabServerAdapter.class" set "NEED_BUILD=1"
if not exist "target\dependency\gson-2.11.0.jar" set "NEED_BUILD=1"

for %%A in (%*) do (
  if /I "%%~A"=="--rebuild" set "NEED_BUILD=1"
)

if "!NEED_BUILD!"=="1" (
  call mvnw.cmd -q compile
  if errorlevel 1 exit /b 1
)

java -Dfile.encoding=UTF-8 -Dstdout.encoding=UTF-8 -Dstderr.encoding=UTF-8 -cp "target/classes;target/dependency/*" judge.AutoJudge %*
exit /b %ERRORLEVEL%
