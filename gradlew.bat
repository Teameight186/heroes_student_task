@echo off
setlocal
set "launcher=java.exe"
if defined JAVA_HOME set "launcher=%JAVA_HOME%\bin\java.exe"
"%launcher%" -jar "%~dp0gradle\wrapper\gradle-wrapper.jar" %*
exit /b %errorlevel%
