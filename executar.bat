@echo off
setlocal
cd /d "%~dp0"

rem Caminho completo entre aspas: com UTF-8 (65001) ativo, o cmd nao encontra
rem outro .bat pelo nome relativo em pastas com acento (ex.: Area de Trabalho).
call "%~dp0compilar.bat"
if errorlevel 1 exit /b 1

for /f "tokens=2 delims=:." %%c in ('chcp') do set "paginaOriginal=%%c"
chcp 65001 >nul
java -Dfile.encoding=UTF-8 -cp out biblioteca.app.Main
chcp %paginaOriginal% >nul
endlocal
