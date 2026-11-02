@echo off
setlocal

:: ===================================================================
:: KENYA ELECTORAL INTEGRITY & SECURE VOTING PLATFORM
:: One-Click Application Launcher (Java 21)
:: ===================================================================

set "JAVAC=javac"
set "JAVA=java"

where javac >nul 2>&1
if %errorlevel% neq 0 (
    if defined JAVA_HOME (
        if exist "%JAVA_HOME%\bin\javac.exe" (
            set "JAVAC=%JAVA_HOME%\bin\javac.exe"
            set "JAVA=%JAVA_HOME%\bin\java.exe"
        )
    ) else if exist "C:\Users\Dennis\.p2\pool\plugins\org.eclipse.justj.openjdk.hotspot.jre.full.win32.x86_64_21.0.11.v20260515-1531\jre\bin\javac.exe" (
        set "JAVAC=C:\Users\Dennis\.p2\pool\plugins\org.eclipse.justj.openjdk.hotspot.jre.full.win32.x86_64_21.0.11.v20260515-1531\jre\bin\javac.exe"
        set "JAVA=C:\Users\Dennis\.p2\pool\plugins\org.eclipse.justj.openjdk.hotspot.jre.full.win32.x86_64_21.0.11.v20260515-1531\jre\bin\java.exe"
    )
)

echo ==================================================================
echo   🇰🇪 KENYA ELECTORAL INTEGRITY & SECURE VOTING PLATFORM
echo      Verified Citizens  ^|  Trusted Elections  ^|  A Stronger Kenya
echo ==================================================================
echo.

echo [1/3] Preparing output directory 'bin'...
if not exist "bin" mkdir "bin"

echo [2/3] Compiling Java backend architecture...
"%JAVAC%" -d bin backend/src/main/java/org/kenya/electoral/model/*.java backend/src/main/java/org/kenya/electoral/util/*.java backend/src/main/java/org/kenya/electoral/security/*.java backend/src/main/java/org/kenya/electoral/repository/*.java backend/src/main/java/org/kenya/electoral/service/*.java backend/src/main/java/org/kenya/electoral/server/KenyaPlatformServer.java

if %errorlevel% neq 0 (
    echo.
    echo ❌ [ERROR] Backend compilation failed. Please verify your Java source files.
    pause
    exit /b %errorlevel%
)

echo ✅ [SUCCESS] Compilation completed with 0 errors.
echo.

echo [3/3] Launching web browser portal at http://localhost:8080 ...
timeout /t 1 /nobreak >nul
start http://localhost:8080

echo.
echo 🚀 Launching KenyaPlatformServer on port 8080...
echo (Press Ctrl+C to terminate the application server)
echo ==================================================================
echo.

"%JAVA%" -cp bin org.kenya.electoral.server.KenyaPlatformServer

pause
