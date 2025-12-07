#!/bin/bash

# 设置脚本在遇到错误时不退出（因为我们要自己处理错误）
# set -e

echo "========================================"
echo "StableEdge 应用启动脚本"
echo "========================================"
echo ""

# 设置项目根目录
PROJECT_DIR="$(cd "$(dirname "$0")" && pwd)"
cd "$PROJECT_DIR"

# 颜色定义
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
BLUE='\033[0;34m'
NC='\033[0m' # No Color

# 检查Docker容器是否运行
echo -e "${BLUE}[检查]${NC} 正在检查 Docker 容器状态..."
if docker ps --filter "name=stableedge_timescaledb" --format "{{.Names}}" | grep -q "stableedge_timescaledb"; then
    echo -e "${GREEN}[成功]${NC} Docker 数据库容器正在运行"
else
    echo -e "${YELLOW}[警告]${NC} Docker 数据库容器未运行！"
    echo -e "${YELLOW}[提示]${NC} 请先手动启动数据库："
    echo "        cd middleware/db"
    echo "        docker-compose up -d"
    echo ""
    read -p "是否继续启动应用？(y/n): " CONTINUE
    if [ "$CONTINUE" != "y" ] && [ "$CONTINUE" != "Y" ]; then
        echo -e "${RED}[取消]${NC} 应用启动已取消"
        exit 1
    fi
fi
echo ""

# 清理旧的构建
echo -e "${BLUE}[步骤 1/3]${NC} 清理旧的构建文件..."
if [ -f "build/libs/stableEdge-1.0.0.jar" ]; then
    rm -f build/libs/*.jar
    echo -e "${GREEN}[完成]${NC} 已清理旧的 JAR 文件"
else
    echo -e "${BLUE}[跳过]${NC} 没有旧的 JAR 文件需要清理"
fi
echo ""

# 打包项目
echo -e "${BLUE}[步骤 2/3]${NC} 开始打包项目..."
echo -e "${BLUE}[执行]${NC} ./gradlew clean build -x test"
./gradlew clean build -x test
if [ $? -ne 0 ]; then
    echo ""
    echo -e "${RED}[错误]${NC} 项目打包失败！"
    echo -e "${YELLOW}[提示]${NC} 请检查代码是否有编译错误"
    exit 1
fi
echo -e "${GREEN}[成功]${NC} 项目打包完成"
echo ""

# 检查JAR文件是否存在
if [ ! -f "build/libs/stableEdge-1.0.0.jar" ]; then
    echo -e "${RED}[错误]${NC} JAR 文件不存在：build/libs/stableEdge-1.0.0.jar"
    echo -e "${YELLOW}[提示]${NC} 打包可能失败，请检查构建日志"
    exit 1
fi

# 启动应用
echo -e "${BLUE}[步骤 3/3]${NC} 启动 StableEdge 应用..."
echo -e "${BLUE}[信息]${NC} 控制台日志将直接输出到终端"
echo -e "${BLUE}[信息]${NC} 按 Ctrl+C 可停止应用"
echo "========================================"
echo ""

# 使用 java -jar 运行
java -jar build/libs/stableEdge-1.0.0.jar

# 应用停止后的提示
echo ""
echo "========================================"
echo -e "${BLUE}[信息]${NC} StableEdge 应用已停止"
echo "========================================"




