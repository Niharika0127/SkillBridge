@echo off
setlocal
cd /d "%~dp0"
title Skill Bridge - Launcher

echo ================================================
echo              SKILL BRIDGE
echo        Student Skill Exchange Application
echo ================================================
echo.

where java >nul 2>nul
if errorlevel 1 (
  echo ERROR: Java was not found. Install a JDK and add java to PATH.
  pause
  exit /b 1
)
where javac >nul 2>nul
if errorlevel 1 (
  echo ERROR: javac was not found. Install a JDK, not only a JRE.
  pause
  exit /b 1
)

if not exist "lib\mysql-connector-j-26.10.0.jar" (
  echo ERROR: MySQL Connector/J jar is missing from the lib folder.
  echo Place the MySQL Connector/J .jar file inside: "%~dp0lib"
  pause
  exit /b 1
)

if not exist "out" mkdir out
echo [1/2] Compiling Skill Bridge...
dir /s /b "src\main\java\*.java" > "%TEMP%\skillbridge_sources.txt"
javac -encoding UTF-8 -cp "lib/*" -d out @"%TEMP%\skillbridge_sources.txt"
if errorlevel 1 (
  echo.
  echo COMPILATION FAILED. Check the Java errors above.
  del "%TEMP%\skillbridge_sources.txt" >nul 2>nul
  pause
  exit /b 1
)
del "%TEMP%\skillbridge_sources.txt" >nul 2>nul

echo.
echo [2/2] Starting Skill Bridge...
echo Make sure MySQL Server is running and db.properties is configured.
echo.
java -cp "out;lib/*;src/main/resources" com.skillswap.main.SkillSwapApp
echo.
echo Skill Bridge has closed.
pause
endlocal
