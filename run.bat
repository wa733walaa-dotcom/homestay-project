
@echo off
setlocal
chcp 65001 >nul
cd /d "%~dp0"

where mvn >nul 2>&1
if errorlevel 1 (
    echo [错误] 未检测到 mvn 命令，请先安装 Maven 3.9+ 并加入 PATH，或使用 IDE 运行 backend-spring。
    pause
    exit /b 1
)

if not exist "data\homestay.db" (
    if exist "homestay_database_export.db" (
        echo [提示] 未找到 data\homestay.db，正在从 homestay_database_export.db 复制...
        if not exist "data\" mkdir "data"
        copy /Y "homestay_database_export.db" "data\homestay.db" >nul
        if errorlevel 1 (
            echo [错误] 复制数据库失败，请手动将 homestay_database_export.db 复制为 data\homestay.db
            pause
            exit /b 1
        )
        echo [提示] 已恢复数据库到 data\homestay.db
    ) else (
        echo [提示] 未找到 data\homestay.db，且无 homestay_database_export.db。
        echo        完整数据请先按 部署文档.txt 恢复数据库。
    )
)

if "%PORT%"=="" set PORT=8888

if exist "frontend\dist\index.html" (
    echo 前端构建产物已就绪，启动后请访问: http://127.0.0.1:%PORT%
) else (
    echo 未检测到 frontend\dist\index.html；仅 API 可用或请先在 frontend 目录执行 npm run build
)
echo.
echo 正在启动 Spring Boot（端口 %PORT%），按 Ctrl+C 停止...
echo.

cd backend-spring
mvn -q spring-boot:run -Dspring-boot.run.arguments=--server.port=%PORT%

echo.
pause
endlocal
