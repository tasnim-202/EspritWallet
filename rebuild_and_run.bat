@echo off
setlocal

rem Use the bundled JDK from IntelliJ if system Java is missing
set "JAVA_HOME=c:\Users\sahli\.jdks\jbr-17.0.14"
if not exist "%JAVA_HOME%\bin\java.exe" (
    echo JAVA_HOME not found at %JAVA_HOME%
    echo Please ensure Java 17 is installed.
    pause
    exit /b 1
)

set "PATH=%JAVA_HOME%\bin;%PATH%"

echo ==========================================
echo Using Java from: %JAVA_HOME%
echo ==========================================
java -version

echo.
echo Cleaning and Compiling Project...
rem Invoke Maven Wrapper JAR directly
java -Dmaven.multiModuleProjectDirectory=. -cp .mvn/wrapper/maven-wrapper.jar org.apache.maven.wrapper.MavenWrapperMain clean compile
if %errorlevel% neq 0 (
    echo Compilation Failed!
    pause
    exit /b %errorlevel%
)

echo.
echo Running Application...
java -Dmaven.multiModuleProjectDirectory=. -cp .mvn/wrapper/maven-wrapper.jar org.apache.maven.wrapper.MavenWrapperMain javafx:run
