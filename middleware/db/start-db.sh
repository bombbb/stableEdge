#!/bin/bash
# StableEdge 数据库启动脚本 (Linux/Mac/Git Bash)
# 启动 PostgreSQL + TimescaleDB + pgAdmin

echo "========================================"
echo "StableEdge 数据库服务启动"
echo "========================================"
echo ""

# 切换到脚本所在目录
cd "$(dirname "$0")" || exit 1

# 加载 Docker 命令检测辅助函数
source "$(dirname "$0")/docker-helper.sh" 2>/dev/null || {
    # 如果加载失败，使用内联检测
    detect_docker_compose_cmd() {
        if [[ "$MSYSTEM" == "MINGW"* ]] || [[ -n "$WINDIR" ]]; then
            if command -v docker.exe &> /dev/null 2>&1; then
                if docker.exe compose version &> /dev/null 2>&1; then
                    echo "docker.exe compose"
                    return 0
                fi
            fi
            if command -v cmd.exe &> /dev/null; then
                if cmd.exe //c "docker compose version" &> /dev/null 2>&1; then
                    echo "cmd.exe //c docker compose"
                    return 0
                elif cmd.exe //c "docker-compose version" &> /dev/null 2>&1; then
                    echo "cmd.exe //c docker-compose"
                    return 0
                fi
            fi
            if command -v docker-compose.exe &> /dev/null 2>&1; then
                echo "docker-compose.exe"
                return 0
            fi
            return 1
        else
            if command -v docker &> /dev/null; then
                if docker compose version &> /dev/null 2>&1; then
                    echo "docker compose"
                    return 0
                elif command -v docker-compose &> /dev/null; then
                    echo "docker-compose"
                    return 0
                fi
            fi
            return 1
        fi
    }
}

# 检测 Docker Compose 命令
DOCKER_COMPOSE_CMD=$(detect_docker_compose_cmd)
if [ $? -ne 0 ] || [ -z "$DOCKER_COMPOSE_CMD" ]; then
    echo "错误: 未找到 docker compose 或 docker-compose 命令"
    echo "请确保已安装 Docker 和 Docker Compose"
    if [[ "$MSYSTEM" == "MINGW"* ]] || [[ -n "$WINDIR" ]]; then
        echo ""
        echo "Git Bash 环境提示："
        echo "  1. 确保 Docker Desktop 已安装并运行"
        echo "  2. 尝试在 PowerShell 或 CMD 中运行: docker compose version"
        echo "  3. 如果 PowerShell/CMD 中可以运行，但 Git Bash 不行，"
        echo "     请将 Docker 安装路径添加到系统 PATH 环境变量"
    fi
    exit 1
fi

echo "正在启动 Docker Compose 服务..."
# 执行 docker compose 命令的函数
run_docker_compose() {
    local args="$*"
    if [[ "$DOCKER_COMPOSE_CMD" == "cmd.exe //c "* ]]; then
        # 通过 cmd.exe 调用
        local cmd_part="${DOCKER_COMPOSE_CMD#cmd.exe //c }"
        cmd.exe //c "$cmd_part $args"
    else
        # 直接执行命令（支持空格分隔的命令如 "docker compose"）
        eval "$DOCKER_COMPOSE_CMD $args"
    fi
}

run_docker_compose up -d

if [ $? -eq 0 ]; then
    echo ""
    echo "========================================"
    echo "数据库服务启动成功！"
    echo "========================================"
    echo ""
    echo "服务信息："
    echo "  - PostgreSQL/TimescaleDB: localhost:5432"
    echo "  - 数据库名: stableedge_db"
    echo "  - 用户名: stableedge_user"
    echo "  - pgAdmin: http://localhost:8080"
    echo "  - pgAdmin 邮箱: admin@stableedge.com"
    echo "  - pgAdmin 密码: admin123"
    echo ""
    echo "查看服务状态: $DOCKER_COMPOSE_CMD ps"
    echo "查看日志: $DOCKER_COMPOSE_CMD logs -f"
    echo ""
else
    echo ""
    echo "========================================"
    echo "数据库服务启动失败！"
    echo "========================================"
    echo ""
    echo "请检查："
    echo "  1. Docker 是否已启动"
    echo "  2. 端口 5432 和 8080 是否被占用"
    echo "  3. 查看错误日志: $DOCKER_COMPOSE_CMD logs"
    echo ""
    exit 1
fi



