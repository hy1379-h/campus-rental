@echo off
chcp 65001 >nul
cd /d "%~dp0"
title 校园易租 - 本地启动

echo ============================================
echo   校园易租 - 本地启动
echo ============================================
echo.

set PORT=8080
set BUSY=
for /f "tokens=5" %%p in ('netstat -ano ^| findstr /r /c:":8080 .*LISTENING"') do set BUSY=%%p

if defined BUSY (
    echo [提示] 端口 8080 已被进程 %BUSY% 占用：
    tasklist /FI "PID eq %BUSY%" /FO TABLE 2>nul | findstr /i "java tomcat"
    echo.
    choice /c YN /n /m "结束该进程并继续用 8080？[Y] 是   [N] 改用 8081 : "
    if errorlevel 2 (
        taskkill /PID %BUSY% /F >nul 2>nul
        set PORT=8081
        echo 已释放 8080，改用 8081 启动
    ) else (
        taskkill /PID %BUSY% /F >nul 2>nul
        timeout /t 1 >nul
    )
    echo.
)

call mvn clean package war:exploded
if errorlevel 1 (
    echo.
    echo 构建失败。如果是 "Failed to delete ... jstl-1.2.jar"，
    echo 说明上一次的 java 进程还锁着文件，先执行：
    echo     Get-Process java ^| Stop-Process -Force
    echo.
    pause
    exit /b 1
)

echo.
echo --------------------------------------------
echo   浏览器访问：http://127.0.0.1:%PORT%/
echo   首次启动会自动生成本地示例数据
echo   停止服务：  按 Ctrl+C，然后确认（Y）
echo --------------------------------------------
echo.

call mvn exec:java -Dexec.args=%PORT%
pause
