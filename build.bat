@echo off
chcp 65001 >nul
rem Build Windows de Siege of Aldoria (JDK 17+ requis : javac dans le PATH ou JAVA_HOME)
cd /d "%~dp0"
set JBIN=
if defined JAVA_HOME if exist "%JAVA_HOME%\bin\javac.exe" set JBIN=%JAVA_HOME%\bin\
where %JBIN%javac >nul 2>nul || if not defined JBIN ( echo javac introuvable : installe un JDK 17+ & pause & exit /b 1 )

if not exist lib mkdir lib
if not exist lib\jlayer-1.0.1.jar (
  echo Telechargement de JLayer...
  curl -sfL -o lib\jlayer-1.0.1.jar https://repo1.maven.org/maven2/javazoom/jlayer/1.0.1/jlayer-1.0.1.jar || ( echo Echec du telechargement & pause & exit /b 1 )
)
if exist out rmdir /s /q out
mkdir out
dir /s /b src\main\java\*.java > sources.txt
"%JBIN%javac" --release 17 -encoding UTF-8 -cp lib\jlayer-1.0.1.jar -d out @sources.txt || ( pause & exit /b 1 )
del sources.txt
xcopy /e /i /q /y src\main\resources out >nul
pushd out
"%JBIN%jar" xf ..\lib\jlayer-1.0.1.jar
if exist META-INF rmdir /s /q META-INF
popd
"%JBIN%jar" cfe SiegeOfAldoria.jar com.siegeofaldoria.Main -C out .
echo.
echo OK : SiegeOfAldoria.jar  (lancer : run.bat)
pause
