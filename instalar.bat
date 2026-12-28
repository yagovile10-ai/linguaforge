@echo off
setlocal
title LinguaForge - instalador
set "REPO=yagovile10-ai/linguaforge"
set "BASE=%LOCALAPPDATA%\LinguaForge"
echo Feche o Minecraft antes de continuar.
pause

py -3.11 --version >nul 2>&1
if not errorlevel 1 goto python_ok
echo Instalando o Python 3.11...
winget install -e --id Python.Python.3.11
echo Feche esta janela e abra o instalar.bat de novo.
pause
exit /b

:python_ok
set "INST=%USERPROFILE%\curseforge\minecraft\Instances\Create Above and Beyond"
if exist "%INST%\mods" goto inst_ok
echo Nao achei a pasta do modpack.
echo No launcher, abra a pasta do modpack, copie o endereco e cole aqui.
set /p "INST=Pasta: "
set "INST=%INST:"=%"
if not exist "%INST%\mods" goto erro

:inst_ok
if not exist "%BASE%" mkdir "%BASE%"
if not exist "%INST%\config\linguaforge" mkdir "%INST%\config\linguaforge"
echo Baixando o mod...
curl.exe -fL -o "%INST%\mods\linguaforge-0.1.0.jar" "https://github.com/%REPO%/releases/download/v0.1.0/linguaforge-0.1.0.jar"
if errorlevel 1 goto erro
if exist "%INST%\config\linguaforge\glossario.json" goto glossario_ok
curl.exe -fL -o "%INST%\config\linguaforge\glossario.json" "https://raw.githubusercontent.com/%REPO%/main/glossario.json"
if errorlevel 1 goto erro

:glossario_ok
set "OPT=%INST%\options.txt"
powershell -NoProfile -Command "$f=$env:OPT; $l=@(); if(Test-Path -LiteralPath $f){$l=@([IO.File]::ReadAllLines($f) | Where-Object {$_ -notlike 'lang:*'})}; [IO.File]::WriteAllLines($f,[string[]]($l+'lang:pt_br'))"

echo Instalando o tradutor. Pode demorar bastante.
if not exist "%BASE%\venv\Scripts\python.exe" py -3.11 -m venv "%BASE%\venv"
"%BASE%\venv\Scripts\python.exe" -m pip install libretranslate
if errorlevel 1 goto erro

> "%USERPROFILE%\Desktop\Tradutor LinguaForge.bat" echo "%%LOCALAPPDATA%%\LinguaForge\venv\Scripts\libretranslate.exe" --load-only en,pb
echo.
echo Pronto. Antes de jogar, abra "Tradutor LinguaForge" na Area de Trabalho.
start "" "%BASE%\venv\Scripts\libretranslate.exe" --load-only en,pb
pause
exit /b

:erro
echo.
echo Algo deu errado. Tire um print desta janela e envie no chat.
pause
