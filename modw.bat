@echo off
setlocal disabledelayedexpansion
set "ROOT_DIR=%~dp0"
set "ROOT_DIR=%ROOT_DIR:~0,-1%"

set "MC=1.20.1"
set "LOADER=fabric"
set "EXTRA_ARGS="

if /i "%~1"=="setup-dev" goto setup_dev

rem cmd.exe splits %%1, %%2, ... at "=", so the raw command line is split on unquoted spaces instead.
set RAW=%*
if not defined RAW goto run
setlocal enabledelayedexpansion
set "TOKEN="
set "IN_QUOTE="
set "PENDING="

:next_char
if not defined RAW goto last_token
set "CH=!RAW:~0,1!"
set "RAW=!RAW:~1!"
if "!CH!"==" " goto handle_space
set "QTEST=!CH:"=!"
if not defined QTEST (
    if defined IN_QUOTE (set "IN_QUOTE=") else set "IN_QUOTE=1"
    set "TOKEN=!TOKEN!!CH!"
    goto next_char
)
set "TOKEN=!TOKEN!!CH!"
goto next_char

:handle_space
if defined IN_QUOTE (
    set "TOKEN=!TOKEN! "
    goto next_char
)
call :add_token
if errorlevel 1 exit /b 1
goto next_char

:last_token
call :add_token
if errorlevel 1 exit /b 1
if defined PENDING goto missing_value
if not defined MC (
    echo ERROR: -Pmc needs a value. 1>&2
    exit /b 1
)
if not defined LOADER (
    echo ERROR: -Ploader needs a value. 1>&2
    exit /b 1
)

:run
rem Keeps "!" in forwarded arguments intact.
setlocal disabledelayedexpansion
set "JAVA_21="
set "JAVA_25="
if exist "%ROOT_DIR%\local.properties" (
    for /f "usebackq tokens=1,2 delims==" %%A in ("%ROOT_DIR%\local.properties") do (
        if "%%A"=="java.21.home" set "JAVA_21=%%B"
        if "%%A"=="java.25.home" set "JAVA_25=%%B"
    )
)
if "%JAVA_21%"=="" set "JAVA_21=%JAVA_21_HOME%"
if "%JAVA_25%"=="" set "JAVA_25=%JAVA_25_HOME%"

rem Every target, Forge included, needs Java 25, so all share one Gradle and daemon JVM.
if not "%JAVA_25%"=="" (
    set "JAVA_HOME=%JAVA_25%"
) else if not "%JAVA_21%"=="" (
    set "JAVA_HOME=%JAVA_21%"
)
set "GRADLE_VER=9.6.0"
set "DAEMON_JVM=25"

set "TARGET_DIR=%ROOT_DIR%\.gradle\build-roots\%MC%\%LOADER%"
if not exist "%TARGET_DIR%\gradle\wrapper" mkdir "%TARGET_DIR%\gradle\wrapper"
echo rootProject.name = 'buildscape-%MC%-%LOADER%' > "%TARGET_DIR%\settings.gradle"
copy /y "%ROOT_DIR%\shared\build-logic\target.gradle" "%TARGET_DIR%\build.gradle" >nul
copy /y "%ROOT_DIR%\gradle.properties" "%TARGET_DIR%\gradle.properties" >nul
(
echo mc=%MC%
echo loader=%LOADER%
) >> "%TARGET_DIR%\gradle.properties"
if exist "%ROOT_DIR%\local.properties" (
    copy /y "%ROOT_DIR%\local.properties" "%TARGET_DIR%\local.properties" >nul
) else if exist "%TARGET_DIR%\local.properties" del /f /q "%TARGET_DIR%\local.properties"
copy /y "%ROOT_DIR%\gradle\wrapper\gradle-wrapper.jar" "%TARGET_DIR%\gradle\wrapper\gradle-wrapper.jar" >nul
copy /y "%ROOT_DIR%\gradlew.bat" "%TARGET_DIR%\gradlew.bat" >nul
copy /y "%ROOT_DIR%\gradlew" "%TARGET_DIR%\gradlew" >nul

(
echo distributionBase=GRADLE_USER_HOME
echo distributionPath=wrapper/dists
echo distributionUrl=https\://services.gradle.org/distributions/gradle-%GRADLE_VER%-bin.zip
echo networkTimeout=10000
echo validateDistributionUrl=true
echo zipStoreBase=GRADLE_USER_HOME
echo zipStorePath=wrapper/dists
) > "%TARGET_DIR%\gradle\wrapper\gradle-wrapper.properties"

echo toolchainVersion=%DAEMON_JVM% > "%TARGET_DIR%\gradle\gradle-daemon-jvm.properties"

call "%TARGET_DIR%\gradlew.bat" -p "%TARGET_DIR%" -PtemplateRoot="%ROOT_DIR%" -Pmc=%MC% -Ploader=%LOADER% %EXTRA_ARGS%
exit /b %errorlevel%

:setup_dev
echo Configuring recursive submodule updates and initializing submodules...
git -C "%ROOT_DIR%" config submodule.recurse true
git -C "%ROOT_DIR%" submodule update --init --recursive
if exist "%ROOT_DIR%\.githooks\" (
    git -C "%ROOT_DIR%" config --get core.hooksPath >nul 2>&1 || (
        git -C "%ROOT_DIR%" config core.hooksPath .githooks
        echo Configured core.hooksPath to .githooks
    )
)
echo Developer setup complete.
exit /b 0

:add_token
if not defined TOKEN exit /b 0
set "BARE=!TOKEN:"=!"
if defined PENDING if "!BARE:~0,1!"=="-" goto missing_value
if defined PENDING (
    set "!PENDING!=!BARE!"
    set "PENDING="
) else if /i "!BARE:~0,5!"=="-Pmc=" (
    set "MC=!BARE:~5!"
) else if /i "!BARE!"=="-Pmc" (
    set "PENDING=MC"
) else if /i "!BARE:~0,9!"=="-Ploader=" (
    set "LOADER=!BARE:~9!"
) else if /i "!BARE!"=="-Ploader" (
    set "PENDING=LOADER"
) else (
    set "EXTRA_ARGS=!EXTRA_ARGS! !TOKEN!"
)
set "TOKEN="
exit /b 0

:missing_value
set "FLAG=-Pmc"
if "!PENDING!"=="LOADER" set "FLAG=-Ploader"
echo ERROR: !FLAG! needs a value. 1>&2
exit /b 1
