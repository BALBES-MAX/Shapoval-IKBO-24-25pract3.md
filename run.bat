@echo off
if not exist out mkdir out
javac -encoding UTF-8 -d out src\ru\mirea\configlang\*.java
if %errorlevel% neq 0 exit /b %errorlevel%
java -cp out ru.mirea.configlang.Main
