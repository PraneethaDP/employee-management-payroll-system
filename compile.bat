@echo off
REM Compiles all Java sources into the "out" folder.
REM JDK 27 found at C:\Program Files\Java\jdk-27.0.1.1 is used automatically.
REM If you move the JDK, change the next line.

set "JAVA_HOME=C:\Program Files\Java\jdk-27.0.1.1"
set "PATH=%JAVA_HOME%\bin;%PATH%"

if not exist out mkdir out

powershell -NoProfile -Command "Get-ChildItem -Recurse -Filter *.java src | ForEach-Object { '\"' + ($_.FullName -replace '\\','/') + '\"' } | Set-Content out\sources.txt -Encoding ascii"

javac -encoding UTF-8 -d out @out\sources.txt

if errorlevel 1 (
  echo.
  echo Compilation FAILED. Please fix the errors shown above.
) else (
  echo.
  echo Compilation succeeded. Classes are in the "out" folder.
)
