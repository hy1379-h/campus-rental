#!/usr/bin/env bash
# 校园易租 - 本地启动（macOS / Linux）
# Windows 用户请直接双击 run.bat
set -e
cd "$(dirname "$0")"

echo "============================================"
echo "  校园易租 - 本地启动"
echo "============================================"

mvn clean package war:exploded
mvn exec:java