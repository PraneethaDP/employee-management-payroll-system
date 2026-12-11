@echo off
REM Compiles the project (if needed) and runs the current phase demo suite.
REM Phase 2:  java -cp out ems.Phase2Demo
REM Phase 3:  java -cp out ems.Phase3Demo
REM Phase 4:  java -cp out ems.Phase4Demo

set "JAVA_HOME=C:\Program Files\Java\jdk-27.0.1.1"
set "PATH=%JAVA_HOME%\bin;%PATH%"

if not exist out\ems\Phase4Demo.class call compile.bat
if not exist out\ems\Phase4Demo.class (
  echo Cannot start: compilation failed.
  pause
  exit /b 1
)

echo.
echo ================= PHASE 2 =================
java -cp out ems.Phase2Demo
echo.
echo ================= PHASE 3 =================
java -cp out ems.Phase3Demo
echo.
echo ================= PHASE 4 =================
java -cp out ems.Phase4Demo
echo.
echo ================= PHASE 5 =================
java -cp out ems.Phase5Demo
echo.
echo ================= PHASE 6 =================
java -cp out ems.Phase6Demo
echo.
echo ================= PHASE 7 (GUI smoke) =================
java -cp out ems.Phase7Smoke
echo.
echo ================= PHASE 8 (integrated workflow) =================
java -cp out ems.Phase8Workflow
echo.
echo ================= PHASE 9 (automated test suite + report) =================
java -cp out ems.test.TestRunner
