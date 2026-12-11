@echo off
REM Starts the Employee Management and Payroll System (GUI arrives in Phase 7).
REM Compiles first if needed.

set "JAVA_HOME=C:\Program Files\Java\jdk-27.0.1.1"
set "PATH=%JAVA_HOME%\bin;%PATH%"

if not exist out\ems\Main.class call compile.bat
if not exist out\ems\Main.class (
  echo The GUI entry class ems.Main does not exist yet - it is created in Phase 7.
  echo For now run demo.bat to execute the current phase tests.
  pause
  exit /b 1
)

java -cp out ems.Main
