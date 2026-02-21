@echo off
set JAVA_HOME=C:\Users\sahli\.jdks\jbr-17.0.14
"%JAVA_HOME%\bin\java.exe" -Dmaven.multiModuleProjectDirectory=. -cp ".mvn\wrapper\maven-wrapper.jar" org.apache.maven.wrapper.MavenWrapperMain javafx:run
pause
