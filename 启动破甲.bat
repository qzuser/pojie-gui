@echo off
chcp 65001 >nul
title 破甲 PoJie
setlocal

REM 绿色启动器：用本机 java 运行同目录下的 uber jar。
REM 从 GitHub Release 下载 pojie-gui-windows-x64-<版本>.jar 放在本文件同目录即可。

set "JAR=%~dp0pojie-gui-windows-x64-1.0.0.jar"

where java >nul 2>nul
if errorlevel 1 (
    echo [错误] 未找到 java，请先安装 JDK 21 或更高版本并加入 PATH。
    pause
    exit /b 1
)

if not exist "%JAR%" (
    echo [错误] 未找到 %JAR%
    echo 请从 GitHub Release 下载同名 jar 放到本目录。
    pause
    exit /b 1
)

start "" java -jar "%JAR%" %*
endlocal
