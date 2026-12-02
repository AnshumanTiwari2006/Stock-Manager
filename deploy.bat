@echo off
setlocal EnableExtensions EnableDelayedExpansion
title StockManager - build and deploy to Tomcat

rem =====================================================================
rem  StockManager: build + copy everything into Tomcat + start it
rem
rem  Just double-click this file (or run "deploy.bat" in a terminal).
rem    deploy.bat           build, copy to Tomcat, start Tomcat, open the browser
rem    deploy.bat nostart   build and copy only
rem
rem  Needs: JDK 17+ and Apache Tomcat 10.1  (NO Maven, NO MySQL needed)
rem  If Tomcat is not found automatically, put its folder on the next line:
set "TOMCAT_HOME="
rem  e.g.  set "TOMCAT_HOME=C:\apache-tomcat-10.1.34"
rem =====================================================================

set "APP=stock-management"
set "PROJECT=%~dp0"
if "%PROJECT:~-1%"=="\" set "PROJECT=%PROJECT:~0,-1%"
set "BUILD=%PROJECT%\build\%APP%"

echo.
echo  ==========================================
echo    StockManager - build and deploy
echo  ==========================================
echo  Project : %PROJECT%

rem ---------------------------------------------------------------- Tomcat
if "%TOMCAT_HOME%"=="" if not "%CATALINA_HOME%"=="" set "TOMCAT_HOME=%CATALINA_HOME%"
if "%TOMCAT_HOME%"=="" (
    for /d %%D in ("C:\Program Files\Apache Software Foundation\Tomcat 10*" "C:\apache-tomcat-10*" "D:\apache-tomcat-10*" "C:\tomcat*" "D:\tomcat*" "%USERPROFILE%\apache-tomcat-10*" "%USERPROFILE%\Downloads\apache-tomcat-10*") do (
        if exist "%%~D\lib\servlet-api.jar" set "TOMCAT_HOME=%%~D"
    )
)
if "%TOMCAT_HOME%"=="" (
    echo.
    echo  Could not find Tomcat automatically.
    set /p "TOMCAT_HOME=  Paste your Tomcat 10.1 folder path and press Enter: "
)
if not defined TOMCAT_HOME set "TOMCAT_HOME=NOT_SET"
set "TOMCAT_HOME=%TOMCAT_HOME:"=%"
if "%TOMCAT_HOME:~-1%"=="\" set "TOMCAT_HOME=%TOMCAT_HOME:~0,-1%"
if not exist "%TOMCAT_HOME%\lib\servlet-api.jar" (
    echo.
    echo  [ERROR] "%TOMCAT_HOME%" does not look like a Tomcat folder - lib\servlet-api.jar is missing.
    echo          Edit TOMCAT_HOME at the top of deploy.bat.
    goto :fail
)
findstr /c:"Apache Tomcat Version 9" "%TOMCAT_HOME%\RELEASE-NOTES" >nul 2>&1 && (
    echo  [ERROR] This is Tomcat 9. StockManager needs Tomcat 10.1 - jakarta.* packages.
    goto :fail
)
echo  Tomcat  : %TOMCAT_HOME%

rem ------------------------------------------------------------------ Java
set "JAVAC="
if not "%JAVA_HOME%"=="" if exist "%JAVA_HOME%\bin\javac.exe" set "JAVAC=%JAVA_HOME%\bin\javac.exe"
if "%JAVAC%"=="" for %%J in (javac.exe) do set "JAVAC=%%~$PATH:J"
if "%JAVAC%"=="" (
    echo.
    echo  [ERROR] javac was not found. Install a JDK 17 or newer, e.g. Eclipse Temurin,
    echo          and tick "Set JAVA_HOME" in the installer, then open a NEW terminal.
    goto :fail
)
for %%J in ("%JAVAC%") do set "JDK_BIN=%%~dpJ"
for %%J in ("%JDK_BIN%..") do set "JDK_HOME=%%~fJ"
if "%JAVA_HOME%"=="" set "JAVA_HOME=%JDK_HOME%"
echo  JDK     : %JDK_HOME%

rem ------------------------------------------------- 1. stop running Tomcat
echo.
echo  [1/5] Stopping Tomcat if it is running...
set "WAS_SERVICE="
for %%S in (Tomcat10 Tomcat10.1 Tomcat11) do (
    sc query %%S 2>nul | find "RUNNING" >nul && (
        set "WAS_SERVICE=%%S"
        net stop %%S >nul 2>&1 || echo         Tomcat runs as Windows service %%S - run deploy.bat as Administrator to restart it.
    )
)
if "%WAS_SERVICE%"=="" (
    call "%TOMCAT_HOME%\bin\shutdown.bat" >nul 2>&1
)
timeout /t 4 /nobreak >nul

rem ------------------------------------------------------------- 2. compile
echo  [2/5] Compiling Java code...
if exist "%PROJECT%\build" rmdir /s /q "%PROJECT%\build"
mkdir "%BUILD%\WEB-INF\classes" || goto :fail
mkdir "%BUILD%\WEB-INF\lib"
if exist "%PROJECT%\build\sources.txt" del "%PROJECT%\build\sources.txt"
for /r "%PROJECT%\src\main\java" %%F in (*.java) do (
    set "SRC=%%F"
    >>"%PROJECT%\build\sources.txt" echo "!SRC:\=/!"
)
"%JAVAC%" -nowarn -encoding UTF-8 --release 17 ^
    -cp "%TOMCAT_HOME%\lib\servlet-api.jar;%TOMCAT_HOME%\lib\jsp-api.jar;%PROJECT%\lib\*" ^
    -d "%BUILD%\WEB-INF\classes" @"%PROJECT%\build\sources.txt"
if errorlevel 1 (
    echo  [ERROR] Compilation failed - see the messages above.
    goto :fail
)

rem ------------------------------------------------- 3. assemble the webapp
echo  [3/5] Copying pages, styles, libraries and settings...
xcopy "%PROJECT%\src\main\webapp" "%BUILD%" /E /I /Y /Q >nul || goto :fail
xcopy "%PROJECT%\src\main\resources" "%BUILD%\WEB-INF\classes" /E /I /Y /Q >nul || goto :fail
copy /Y "%PROJECT%\lib\*.jar" "%BUILD%\WEB-INF\lib\" >nul || goto :fail

rem The SQLite database lives in <project>\database\ so it survives every redeploy.
if not exist "%PROJECT%\database" mkdir "%PROJECT%\database"
set "DBFILE=%PROJECT%\database\stockmanager.db"
set "DBFILE=%DBFILE:\=/%"
> "%BUILD%\WEB-INF\classes\db.properties" (
    echo # Written by deploy.bat
    echo db.file=%DBFILE%
)
echo         Database file: %PROJECT%\database\stockmanager.db

rem ---------------------------------------------------- 4. copy into Tomcat
echo  [4/5] Copying into %TOMCAT_HOME%\webapps\%APP% ...
if exist "%TOMCAT_HOME%\webapps\%APP%.war" del /q "%TOMCAT_HOME%\webapps\%APP%.war"
if exist "%TOMCAT_HOME%\webapps\%APP%" rmdir /s /q "%TOMCAT_HOME%\webapps\%APP%"
if exist "%TOMCAT_HOME%\webapps\%APP%" (
    echo  [ERROR] Could not remove the old webapps\%APP% folder - Tomcat is probably still running.
    echo          Stop Tomcat, then run deploy.bat again.
    goto :fail
)
if exist "%TOMCAT_HOME%\work\Catalina\localhost\%APP%" rmdir /s /q "%TOMCAT_HOME%\work\Catalina\localhost\%APP%"
xcopy "%BUILD%" "%TOMCAT_HOME%\webapps\%APP%" /E /I /Y /Q >nul || goto :fail

if /i "%~1"=="nostart" (
    echo.
    echo  Done. Start Tomcat yourself and open http://localhost:8080/%APP%/
    goto :end
)

rem -------------------------------------------------------- 5. start Tomcat
echo  [5/5] Starting Tomcat...
if not "%WAS_SERVICE%"=="" (
    net start %WAS_SERVICE% >nul 2>&1 || echo         Could not start service %WAS_SERVICE% - start it from services.msc.
) else (
    set "CATALINA_HOME=%TOMCAT_HOME%"
    call "%TOMCAT_HOME%\bin\startup.bat"
)
echo         Waiting for the app to start...
timeout /t 10 /nobreak >nul
start "" "http://localhost:8080/%APP%/"

echo.
echo  ==========================================
echo    Deployed:  http://localhost:8080/%APP%/
echo    Logins: admin/admin123  seller1/seller123
echo            buyer1/buyer123 delivery1/delivery123
echo    Reset demo data: stop Tomcat, delete
echo      database\stockmanager.db, run deploy.bat
echo  ==========================================
goto :end

:fail
echo.
echo  Deploy FAILED.
echo.
pause
exit /b 1

:end
echo.
pause
endlocal
