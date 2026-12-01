@echo off
setlocal EnableDelayedExpansion
cd /d "%~dp0"

if exist "out" rmdir /s /q "out"
mkdir "out"

rem Caminhos relativos: evita problemas de codificacao com acentos no caminho da pasta.
if exist "fontes.txt" del /q "fontes.txt"
set "raiz=%CD%\"
for /r "src" %%f in (*.java) do (
    set "arquivo=%%f"
    set "arquivo=!arquivo:%raiz%=!"
    set "arquivo=!arquivo:\=/!"
    echo "!arquivo!">>"fontes.txt"
)

javac --release 17 -encoding UTF-8 -d "out" @fontes.txt
if errorlevel 1 (
    del /q "fontes.txt" 2>nul
    echo Erro durante a compilacao.
    exit /b 1
)

del /q "fontes.txt"
echo Compilacao concluida com sucesso.
endlocal
