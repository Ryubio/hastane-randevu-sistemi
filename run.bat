@echo off
REM Windows: derle ve çalıştır (JDK 17+ gerekir)
if not exist build\classes mkdir build\classes
dir /s /b src\main\java\*.java > build\sources.txt
javac -encoding UTF-8 -d build\classes -cp "lib\*" @build\sources.txt || exit /b 1
xcopy /y /e /q src\main\resources build\classes\ >nul
java -cp "build\classes;lib\*" com.hastane.Main
