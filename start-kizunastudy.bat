@echo off
setlocal EnableExtensions
cd /d "%~dp0"

echo ==================================================
echo   KizunaStudy - Khoi dong he thong Local (Port 8080)
echo ==================================================

if not exist ".env" (
    echo [LOI] Khong tim thay file .env trong %~dp0
    echo Hay tao file .env tu .env.example va dien thong tin Supabase DB.
    pause
    exit /b 1
)

netstat -ano | findstr ":8080 " | findstr "LISTENING" >nul 2>&1
if %ERRORLEVEL%==0 (
    echo [INFO] KizunaStudy da dang chay tren cong 8080. Dang mo trinh duyet...
    start "" "http://localhost:8080"
    exit /b 0
)

echo [1/2] Dang khoi dong Backend + Frontend tren http://localhost:8080 ...
start "KizunaStudy Server (8080)" cmd /c "cd /d ""%~dp0backend"" && mvnw.cmd spring-boot:run"

echo [2/2] Dang cho server san sang ket noi Supabase...
powershell -NoProfile -Command "$ok=$false; for($i=0; $i -lt 45; $i++){ try { $r = Invoke-WebRequest -Uri 'http://localhost:8080/api/learner/topics' -UseBasicParsing -TimeoutSec 2; if($r.StatusCode -eq 200){ $ok=$true; break } } catch {}; Start-Sleep -Seconds 2 }; if(-not $ok){ exit 1 }"

if %ERRORLEVEL%==0 (
    echo [OK] Server da san sang! Dang mo http://localhost:8080 ...
    start "" "http://localhost:8080"
) else (
    echo [CANH BAO] Server khoi dong lau hon du kien. Hay kiem tra cua so KizunaStudy Server.
)
endlocal
