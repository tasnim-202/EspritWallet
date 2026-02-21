@echo off
set JAVA_HOME=C:\Users\sahli\.jdks\jbr-17.0.14
set PATH=%JAVA_HOME%\bin;%PATH%
echo [Diag] Compiling TableDiag...
"%JAVA_HOME%\bin\javac.exe" -d target/classes -cp "target/dependency/*;src/main/resources" src/main/java/com/espritwallet/model/*.java src/main/java/com/espritwallet/utils/*.java src/main/java/com/espritwallet/dao/*.java
if %ERRORLEVEL% NEQ 0 (
    echo [Diag] Compilation failed!
    exit /b %ERRORLEVEL%
)
echo [Diag] Running TableDiag...
"%JAVA_HOME%\bin\java.exe" -cp "target/classes;target/dependency/*;src/main/resources" com.espritwallet.utils.TableDiag
pause
