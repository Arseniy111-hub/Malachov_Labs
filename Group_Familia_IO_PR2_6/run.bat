@echo off
chcp 65001 > nul
setlocal
cd /d "%~dp0"
if "%JAVA_HOME%"=="" if exist "C:\Program Files\Android\Android Studio\jbr\bin\java.exe" set "JAVA_HOME=C:\Program Files\Android\Android Studio\jbr"
set "KOTLINC=kotlinc"
where kotlinc > nul 2> nul || set "KOTLINC=C:\Program Files\Android\Android Studio\plugins\Kotlin\kotlinc\bin\kotlinc.bat"
if not exist build-cli mkdir build-cli
call "%KOTLINC%" src\main\kotlin\pr2 -include-runtime -d build-cli\pr2.jar || exit /b 1
"%JAVA_HOME%\bin\java.exe" -Dstdout.encoding=UTF-8 -jar build-cli\pr2.jar %*
