@echo off
chcp 65001 >nul
title Siege of Aldoria - Assets Gemini
cd /d "%~dp0.."

where python >nul 2>nul || (
  echo Python est introuvable. Installe-le depuis https://www.python.org/downloads/
  echo ^(coche "Add python.exe to PATH" pendant l'installation^)
  pause & exit /b 1
)
python -c "import PIL" 2>nul || (
  echo Installation de Pillow...
  python -m pip install --user pillow
)

:menu
echo.
echo ===== Assets Gemini - Siege of Aldoria =====
python tools\gemini_assets.py --list
echo.
echo  1. Copier un prompt (puis le coller dans gemini.google.com)
echo  2. Importer les images telechargees (dossier Telechargements)
echo  3. Importer depuis un autre dossier
echo  4. Reconstruire le jeu
echo  5. Quitter
set /p choix="Choix : "
if "%choix%"=="1" goto copy
if "%choix%"=="2" goto importdl
if "%choix%"=="3" goto importother
if "%choix%"=="4" goto build
if "%choix%"=="5" exit /b 0
goto menu

:copy
set /p nom="Nom de l'asset (ex. goblin_walk) : "
python tools\gemini_assets.py --copy %nom%
echo Telecharge l'image generee et renomme-la %nom%.png
pause
goto menu

:importdl
python tools\gemini_assets.py --import "%USERPROFILE%\Downloads"
pause
goto menu

:importother
set /p dossier="Chemin du dossier : "
python tools\gemini_assets.py --import "%dossier%"
pause
goto menu

:build
call build.bat
goto menu
