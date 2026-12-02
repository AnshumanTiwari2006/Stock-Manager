@echo off
setlocal EnableExtensions EnableDelayedExpansion
title StockManager - build and deploy to Tomcat

rem =====================================================================
rem  StockManager: build + copy everything into Tomcat + start it
rem
rem  Just double-click this file.
rem    deploy.bat           build, copy to Tomcat, (re)start Tomcat, open the browser
rem    deploy.bat nostart   build and copy only
rem
rem  Needs: a JDK 17+ and Apache Tomcat 10.1 or 11  (NO Maven, NO MySQL needed)
rem  Works with the Tomcat Windows installer (service) and with the zip version.
rem  The Tomcat folder is found automatically; the one you choose is remembered
rem  in tomcat-path.txt. To force a folder, put it on the next line:
set "TOMCAT_HOME="
rem =====================================================================

set "APP=stock-management"
set "PROJECT=%~dp0"
if "%PROJECT:~-1%"=="\" set "PROJECT=%PROJECT:~0,-1%"
set "BUILD=%PROJECT%\build\%APP%"
set "REMEMBER=%PROJECT%\tomcat-path.txt"

echo.
echo  ==========================================
echo    StockManager - build and deploy
echo  ==========================================
echo  Project : %PROJECT%

rem ================================================================ Tomcat
if not defined TOMCAT_HOME if exist "%REMEMBER%" set /p TOMCAT_HOME=<"%REMEMBER%"
if not defined TOMCAT_HOME if defined CATALINA_HOME set "TOMCAT_HOME=%CATALINA_HOME%"
if not defined TOMCAT_HOME call :find_tomcat
if defined TOMCAT_HOME set "TOMCAT_HOME=%TOMCAT_HOME:"=%"
if defined TOMCAT_HOME if "%TOMCAT_HOME:~-1%"=="\" set "TOMCAT_HOME=%TOMCAT_HOME:~0,-1%"
if defined TOMCAT_HOME if not exist "%TOMCAT_HOME%\lib\servlet-api.jar" set "TOMCAT_HOME="

:ask_tomcat
if defined TOMCAT_HOME goto :tomcat_ok
echo.
echo  Could not find Tomcat automatically.
echo  Open File Explorer, go to your Tomcat folder - the one that contains the
echo  "bin", "lib" and "webapps" folders - click the address bar, copy the path,
echo  then paste it here with right-click and press Enter.
echo  Example: C:\Program Files\Apache Software Foundation\Tomcat 11.0
echo.
set "TOMCAT_HOME="
set /p "TOMCAT_HOME=  Tomcat folder: "
if not defined TOMCAT_HOME goto :ask_tomcat
set "TOMCAT_HOME=%TOMCAT_HOME:"=%"
if "%TOMCAT_HOME:~-1%"=="\" set "TOMCAT_HOME=%TOMCAT_HOME:~0,-1%"
if not exist "%TOMCAT_HOME%\lib\servlet-api.jar" (
    echo  [x] "%TOMCAT_HOME%" is not a Tomcat folder - there is no lib\servlet-api.jar inside. Try again.
    set "TOMCAT_HOME="
    goto :ask_tomcat
)

:tomcat_ok
findstr /r /c:"Apache Tomcat Version [5-9]\." "%TOMCAT_HOME%\RELEASE-NOTES" >nul 2>&1
if not errorlevel 1 (
    echo  [ERROR] "%TOMCAT_HOME%" is an old Tomcat - version 9 or lower.
    echo          StockManager needs Tomcat 10.1 or 11 because it uses jakarta.* packages.
    goto :fail
)
> "%REMEMBER%" echo %TOMCAT_HOME%
echo  Tomcat  : %TOMCAT_HOME%

rem Is Tomcat installed as a Windows service? (the Windows installer does this)
set "SERVICE="
for %%S in (Tomcat11 Tomcat10 Tomcat10.1 Tomcat) do (
    if not defined SERVICE (
        sc qc %%S 2>nul | find /i "%TOMCAT_HOME%" >nul && set "SERVICE=%%S"
    )
)
if defined SERVICE echo  Service : %SERVICE%

rem ======================================================= admin rights?
rem Writing into C:\Program Files or stopping a service needs administrator rights.
set "NEED_ADMIN="
if defined SERVICE set "NEED_ADMIN=1"
copy /y nul "%TOMCAT_HOME%\webapps\.sm_write_test" >nul 2>&1 || set "NEED_ADMIN=1"
if exist "%TOMCAT_HOME%\webapps\.sm_write_test" del "%TOMCAT_HOME%\webapps\.sm_write_test" >nul 2>&1
if defined NEED_ADMIN (
    net session >nul 2>&1
    if errorlevel 1 (
        echo.
        echo  Tomcat is in a protected folder or runs as a service, so administrator rights
        echo  are needed. Click YES on the Windows prompt - a new window will continue.
        if "%~1"=="" (
            powershell -NoProfile -Command "Start-Process -FilePath '%~f0' -Verb RunAs"
        ) else (
            powershell -NoProfile -Command "Start-Process -FilePath '%~f0' -ArgumentList '%~1' -Verb RunAs"
        )
        exit /b 0
    )
)

rem ================================================================== Java
set "JAVAC="
if defined JAVA_HOME if exist "%JAVA_HOME%\bin\javac.exe" set "JAVAC=%JAVA_HOME%\bin\javac.exe"
if not defined JAVAC for %%J in (javac.exe) do if not "%%~$PATH:J"=="" set "JAVAC=%%~$PATH:J"
if not defined JAVAC (
    for /d %%D in ("%ProgramFiles%\Java\jdk*" "%ProgramFiles%\Java\latest" "%ProgramFiles%\Eclipse Adoptium\jdk*" "%ProgramFiles%\Microsoft\jdk*" "%ProgramFiles%\Zulu\zulu*") do (
        if exist "%%~D\bin\javac.exe" set "JAVAC=%%~D\bin\javac.exe"
    )
)
if not defined JAVAC (
    echo.
    echo  [ERROR] javac was not found. Install a JDK 17 or newer, e.g. Eclipse Temurin,
    echo          then run deploy.bat again.
    goto :fail
)
for %%J in ("%JAVAC%") do set "JDK_BIN=%%~dpJ"
for %%J in ("%JDK_BIN%..") do set "JDK_HOME=%%~fJ"
if not defined JAVA_HOME set "JAVA_HOME=%JDK_HOME%"
echo  JDK     : %JDK_HOME%

rem ======================================================= 1. stop Tomcat
echo.
echo  [1/5] Stopping Tomcat...
if defined SERVICE (
    sc query %SERVICE% | find "RUNNING" >nul && net stop %SERVICE% >nul 2>&1
) else (
    if exist "%TOMCAT_HOME%\bin\shutdown.bat" call "%TOMCAT_HOME%\bin\shutdown.bat" >nul 2>&1
)
timeout /t 4 /nobreak >nul

rem ============================================================ 2. compile
echo  [2/5] Compiling Java code...
if exist "%PROJECT%\build" rmdir /s /q "%PROJECT%\build"
mkdir "%BUILD%\WEB-INF\classes" || goto :fail
mkdir "%BUILD%\WEB-INF\lib"
for /r "%PROJECT%\src\main\java" %%F in (*.java) do (
    set "SRC=%%F"
    >>"%PROJECT%\build\sources.txt" echo "!SRC:\=/!"
)
"%JAVAC%" -nowarn -encoding UTF-8 --release 17 -cp "%TOMCAT_HOME%\lib\servlet-api.jar;%TOMCAT_HOME%\lib\jsp-api.jar;%PROJECT%\lib\*" -d "%BUILD%\WEB-INF\classes" @"%PROJECT%\build\sources.txt"
if errorlevel 1 (
    echo  [ERROR] Compilation failed - see the messages above.
    goto :fail
)

rem ================================================ 3. assemble the webapp
echo  [3/5] Copying pages, styles, libraries and settings...
xcopy "%PROJECT%\src\main\webapp" "%BUILD%" /E /I /Y /Q >nul || goto :fail
xcopy "%PROJECT%\src\main\resources" "%BUILD%\WEB-INF\classes" /E /I /Y /Q >nul || goto :fail
copy /Y "%PROJECT%\lib\*.jar" "%BUILD%\WEB-INF\lib\" >nul || goto :fail

rem The SQLite database lives in <project>\database so it survives every redeploy.
if not exist "%PROJECT%\database" mkdir "%PROJECT%\database"
set "DBFILE=%PROJECT%\database\stockmanager.db"
set "DBFILE=%DBFILE:\=/%"
> "%BUILD%\WEB-INF\classes\db.properties" echo db.file=%DBFILE%
rem The Tomcat service runs as a Windows service account: let it write the database folder.
if defined SERVICE (
    icacls "%PROJECT%\database" /grant "*S-1-5-19:(OI)(CI)M" "*S-1-5-20:(OI)(CI)M" "*S-1-5-18:(OI)(CI)M" >nul 2>&1
)
echo         Database file: %PROJECT%\database\stockmanager.db

rem =================================================== 4. copy into Tomcat
echo  [4/5] Copying into %TOMCAT_HOME%\webapps\%APP% ...
if exist "%TOMCAT_HOME%\webapps\%APP%.war" del /q "%TOMCAT_HOME%\webapps\%APP%.war"
if exist "%TOMCAT_HOME%\webapps\%APP%" rmdir /s /q "%TOMCAT_HOME%\webapps\%APP%"
if exist "%TOMCAT_HOME%\webapps\%APP%" (
    echo  [ERROR] Could not remove the old webapps\%APP% folder - Tomcat is probably still running.
    echo          Stop Tomcat, then run deploy.bat again.
    goto :fail
)
if exist "%TOMCAT_HOME%\work\Catalina\localhost\%APP%" rmdir /s /q "%TOMCAT_HOME%\work\Catalina\localhost\%APP%"
xcopy "%BUILD%" "%TOMCAT_HOME%\webapps\%APP%" /E /I /Y /Q >nul
if errorlevel 1 (
    echo  [ERROR] Could not copy into %TOMCAT_HOME%\webapps - permission denied?
    goto :fail
)

if /i "%~1"=="nostart" (
    echo.
    echo  Done. Start Tomcat yourself and open http://localhost:8080/%APP%/
    goto :end
)

rem ======================================================= 5. start Tomcat
echo  [5/5] Starting Tomcat...
if defined SERVICE (
    net start %SERVICE% >nul 2>&1
    if errorlevel 1 echo         Could not start the %SERVICE% service - start it from the Tomcat Monitor or services.msc.
) else (
    if exist "%TOMCAT_HOME%\bin\startup.bat" (
        set "CATALINA_HOME=%TOMCAT_HOME%"
        set "CATALINA_BASE=%TOMCAT_HOME%"
        call "%TOMCAT_HOME%\bin\startup.bat"
    ) else (
        echo         No startup.bat found - start Tomcat yourself.
    )
)
echo         Waiting for the app to start...
timeout /t 12 /nobreak >nul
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

rem ====================================================== helper: find Tomcat
:find_tomcat
for /d %%D in ("%ProgramFiles%\Apache Software Foundation\Tomcat 1*" "%ProgramFiles(x86)%\Apache Software Foundation\Tomcat 1*" "C:\apache-tomcat-1*" "D:\apache-tomcat-1*" "C:\tomcat*" "D:\tomcat*" "%USERPROFILE%\apache-tomcat-1*" "%USERPROFILE%\Downloads\apache-tomcat-1*" "%USERPROFILE%\Desktop\apache-tomcat-1*") do (
    if exist "%%~D\lib\servlet-api.jar" set "TOMCAT_HOME=%%~D"
)
goto :eof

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
