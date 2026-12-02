@echo off
rem Збирає Windows-застосунок (тека dist\KursachHR з KursachHR.exe і вбудованою Java)
rem та створює ярлик на робочому столі. Потрібні JDK 21+ і Maven.
chcp 65001 >nul
cd /d "%~dp0"

echo [1/3] Збирання jar...
call mvn -q -B package -DskipTests
if errorlevel 1 goto :error

echo [2/3] Створення KursachHR.exe...
if exist target\jpackage-input rmdir /s /q target\jpackage-input
mkdir target\jpackage-input
copy /y target\kursach-mudryi.jar target\jpackage-input\ >nul
if exist dist\KursachHR rmdir /s /q dist\KursachHR
set "JPACKAGE=jpackage"
if defined JAVA_HOME if exist "%JAVA_HOME%\bin\jpackage.exe" set "JPACKAGE=%JAVA_HOME%\bin\jpackage.exe"
if "%JPACKAGE%"=="jpackage" for /f "tokens=2 delims==" %%h in ('java -XshowSettings:properties -version 2^>^&1 ^| findstr /c:"java.home"') do set "JH=%%h"
if defined JH set "JPACKAGE=%JH:~1%\bin\jpackage.exe"
"%JPACKAGE%" --type app-image --name KursachHR --app-version 1.0 ^
  --input target\jpackage-input --main-jar kursach-mudryi.jar ^
  --main-class ua.sumdu.mudryi.Launcher ^
  --java-options "-Dfile.encoding=UTF-8" ^
  --vendor "Mudryi Yaroslav" --dest dist
if errorlevel 1 goto :error

echo [3/3] Ярлик на робочому столі...
powershell -NoProfile -Command "$s=(New-Object -ComObject WScript.Shell).CreateShortcut([Environment]::GetFolderPath('Desktop')+'\Облік підрозділів.lnk'); $s.TargetPath='%~dp0dist\KursachHR\KursachHR.exe'; $s.WorkingDirectory='%~dp0dist\KursachHR'; $s.Description='Облік підрозділів та працівників'; $s.Save()"

echo Готово: dist\KursachHR\KursachHR.exe та ярлик «Облік підрозділів» на робочому столі.
exit /b 0

:error
echo Помилка збирання.
exit /b 1
