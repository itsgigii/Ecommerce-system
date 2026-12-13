@echo off
rem Compiles every .java file in this folder into .\out (Windows). Needs a JDK 17+.
if not exist out mkdir out
javac --release 17 -cp "lib/*" -d out *.java
if errorlevel 1 exit /b 1
echo Build OK  -^>  .\out
