@echo off
setlocal

:: Define Java paths
set "JAVA_HOME_BIN=C:\Users\Dennis\.p2\pool\plugins\org.eclipse.justj.openjdk.hotspot.jre.full.win32.x86_64_21.0.11.v20260515-1531\jre\bin"
set "JAVAC=%JAVA_HOME_BIN%\javac.exe"
set "JAVA=%JAVA_HOME_BIN%\java.exe"

echo ===================================================
echo   SamakiLink Africa - Lake Victoria Fisheries System
echo ===================================================

echo.
echo [1/3] Creating output directory 'bin'...
if not exist "bin" mkdir "bin"

echo [2/3] Compiling Java backend...
"%JAVAC%" -d bin src/samakiLink/SamakiServer.java
if %errorlevel% neq 0 (
    echo.
    echo ❌ [ERROR] Compilation failed! Please check your source code.
    pause
    exit /b %errorlevel%
)
echo.
echo ✅ [SUCCESS] Compilation complete.

echo.
echo [3/3] Opening SamakiLink web portal...
timeout /t 1 /nobreak >nul
start http://localhost:8081

echo.
echo 🚀 Launching SamakiLink Africa Server...
echo (Press Ctrl+C to terminate the server)
echo ===================================================
echo.

"%JAVA%" -cp bin samakiLink.SamakiServer

pause
