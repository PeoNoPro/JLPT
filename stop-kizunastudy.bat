@echo off
setlocal EnableExtensions
echo Dang dung KizunaStudy Server tren cong 8080...

set "FOUND=0"
for /f "tokens=5" %%a in ('netstat -ano ^| findstr ":8080 " ^| findstr "LISTENING"') do (
    set "FOUND=1"
    echo Dang tat tien trinh PID %%a...
    taskkill /PID %%a /F /T >nul 2>&1
)

if "%FOUND%"=="1" (
    echo [OK] Da dung KizunaStudy Server.
) else (
    echo [INFO] Khong co tien trinh nao dang chay tren cong 8080.
)
endlocal
