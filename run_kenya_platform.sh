#!/usr/bin/env bash
# ===================================================================
# 🇰🇪 KENYA ELECTORAL INTEGRITY & SECURE VOTING PLATFORM
# One-Click Cross-Platform Application Launcher (Linux / macOS)
# ===================================================================

set -e

echo "=================================================================="
echo "  🇰🇪 KENYA ELECTORAL INTEGRITY & SECURE VOTING PLATFORM"
echo "     Verified Citizens  |  Trusted Elections  |  A Stronger Kenya"
echo "=================================================================="
echo ""

# Detect Java compiler and runtime
if [ -n "$JAVA_HOME" ] && [ -x "$JAVA_HOME/bin/javac" ]; then
    JAVAC="$JAVA_HOME/bin/javac"
    JAVA="$JAVA_HOME/bin/java"
elif command -v javac >/dev/null 2>&1; then
    JAVAC="javac"
    JAVA="java"
else
    echo "❌ [ERROR] Java Development Kit (JDK 17 or 21) not found."
    echo "Please install JDK or set JAVA_HOME in your environment."
    exit 1
fi

echo "[1/3] Preparing output directory 'bin'..."
mkdir -p bin

echo "[2/3] Compiling Java backend architecture..."
"$JAVAC" -d bin \
    backend/src/main/java/org/kenya/electoral/model/*.java \
    backend/src/main/java/org/kenya/electoral/util/*.java \
    backend/src/main/java/org/kenya/electoral/security/*.java \
    backend/src/main/java/org/kenya/electoral/repository/*.java \
    backend/src/main/java/org/kenya/electoral/service/*.java \
    backend/src/main/java/org/kenya/electoral/server/KenyaPlatformServer.java

echo "✅ [SUCCESS] Compilation completed with 0 errors."
echo ""

echo "[3/3] Opening browser at http://localhost:8080 ..."
if command -v xdg-open >/dev/null 2>&1; then
    xdg-open "http://localhost:8080" >/dev/null 2>&1 &
elif command -v open >/dev/null 2>&1; then
    open "http://localhost:8080" >/dev/null 2>&1 &
fi

echo ""
echo "🚀 Launching KenyaPlatformServer on port 8080..."
echo "(Press Ctrl+C to terminate the application server)"
echo "=================================================================="
echo ""

"$JAVA" -cp bin org.kenya.electoral.server.KenyaPlatformServer
