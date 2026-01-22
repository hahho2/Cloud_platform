@REM Maven Wrapper Script for Windows
@echo off
setlocal enabledelayedexpansion

set "DIRNAME=%~dp0"
if not "!DIRNAME!"=="" (
  cd /d "!DIRNAME!"
)

@REM https://stackoverflow.com/questions/3055325/how-do-i-check-if-a-file-exists-in-a-batch-file
set MAVEN_WRAPPER_JAR=%DIRNAME%\.mvn\wrapper\maven-wrapper.jar

if not exist "%MAVEN_WRAPPER_JAR%" (
  if "%MVNW_VERBOSE%"=="true" (
    echo Couldn't find "%MAVEN_WRAPPER_JAR%", downloading it...
  )
)

@REM Download maven-wrapper.jar from repo.maven.apache.org
set "MAVEN_WRAPPER_PROPERTIES=%DIRNAME%\.mvn\wrapper\maven-wrapper.properties"

if not exist "!MAVEN_WRAPPER_PROPERTIES!" (
  if "%MVNW_VERBOSE%"=="true" (
    echo Downloading from: "%MAVEN_WRAPPER_URL%"
  )
)

setlocal enabledelayedexpansion
if "%MVNW_VERBOSE%"=="true" (
  echo Location of MAVEN_WRAPPER_PROPERTIES: "!MAVEN_WRAPPER_PROPERTIES!"
)

@REM using mvn command
powershell -NoProfile -NoLogo -Command ^
  "%DIRNAME%\.mvn\wrapper\MavenWrapperDownloader.exe" ^
  "%MAVEN_WRAPPER_REPOSITORY_URL%" ^
  "%MAVEN_WRAPPER_JAR%" ^
  "%MAVEN_WRAPPER_PROPERTIES%"

if %ERRORLEVEL% neq 0 (
  echo Error: MavenWrapperDownloader failed with error code %ERRORLEVEL% 1>&2
  exit /b %ERRORLEVEL%
)

endlocal

if not exist "%MAVEN_WRAPPER_JAR%" (
  if "%MVNW_VERBOSE%"=="true" (
    echo Couldn't find "%MAVEN_WRAPPER_JAR%"
  )
  exit /b 1
)

if "%MVNW_VERBOSE%"=="true" (
  echo Found "%MAVEN_WRAPPER_JAR%"
)

setlocal

@REM Collect all arguments for the java command, stacking them in reverse order
if "%1"=="" goto execute

set "CMD_LINE_ARGS=%*"

:execute
@REM Reaching here means variables are defined and arguments have been captured
setlocal enabledelayedexpansion

if not "%JAVA_HOME%"=="" (
  set "JAVACMD=%JAVA_HOME%\bin\java.exe"
) else (
  set "JAVACMD=java.exe"
)

if not exist "!JAVACMD!" (
  echo The JAVA_HOME environment variable is not defined correctly
  echo This environment variable is needed to run this program
  echo NB: JAVA_HOME should point to a JDK not a JRE
  exit /b 1
)

if "%MVNW_VERBOSE%"=="true" (
  echo Running: "!JAVACMD!" !MAVEN_WRAPPER_PROPERTIES! !CMD_LINE_ARGS!
)

"!JAVACMD!" ^
  -classpath "%MAVEN_WRAPPER_JAR%" ^
  "-Dmaven.multiModuleProjectDirectory=%CD%" ^
  "org.apache.maven.wrapper.MavenWrapperMain" %*

if %ERRORLEVEL% neq 0 (
  exit /b %ERRORLEVEL%
)
