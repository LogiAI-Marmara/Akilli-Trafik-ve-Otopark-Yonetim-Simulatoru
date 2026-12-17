@echo off
rem Windows paketi uretir: paket\AkilliTrafik\AkilliTrafik.exe (icinde Java da vardir, baska kurulum gerekmez).
rem Gerekenler: Maven (mvn komutu) ve JDK 21.
setlocal
cd /d "%~dp0"

rem JAVA_HOME bir JDK 21 degilse bilinen klasorlerde aranir
set "JDK="
if defined JAVA_HOME if exist "%JAVA_HOME%\bin\jpackage.exe" "%JAVA_HOME%\bin\jpackage.exe" --version | findstr /b "21" >nul && set "JDK=%JAVA_HOME%"
if not defined JDK for /d %%d in ("%ProgramFiles%\Eclipse Adoptium\jdk-21*" "%ProgramFiles%\Java\jdk-21*" "%ProgramFiles%\Microsoft\jdk-21*") do set "JDK=%%~d"
if not defined JDK (
    echo JDK 21 bulunamadi. https://adoptium.net adresinden kurun ya da JAVA_HOME'u ayarlayin.
    exit /b 1
)
set "JAVA_HOME=%JDK%"
echo JDK: %JAVA_HOME%

rem testler "mvn test" ile ayrica calistirilir
call mvn -q package -DskipTests || (echo Derleme basarisiz. & exit /b 1)

if exist paket rmdir /s /q paket
if exist paket (
    echo paket klasoru silinemedi; AkilliTrafik.exe acik olabilir, kapatip yeniden deneyin.
    exit /b 1
)
mkdir paket\girdi
copy /y target\akilli-trafik.jar paket\girdi >nul
"%JAVA_HOME%\bin\jpackage.exe" --type app-image --name AkilliTrafik --input paket\girdi --main-jar akilli-trafik.jar --main-class trafik.arayuz.Baslat --dest paket || (echo Paketleme basarisiz. & exit /b 1)
rmdir /s /q paket\girdi
echo Hazir: %cd%\paket\AkilliTrafik\AkilliTrafik.exe
