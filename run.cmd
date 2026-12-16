@echo off
setlocal
cd /d "%~dp0"
chcp 65001 >nul
call mvnw.cmd -q compile
if errorlevel 1 exit /b 1
java -cp "target/classes;target/dependency/*" Lab %*
