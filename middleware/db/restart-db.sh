#!/bin/bash
# StableEdge 数据库重启脚本 (Linux/Mac/Git Bash)

echo "========================================"
echo "StableEdge 数据库服务重启"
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
    exit 1
fi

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

echo "正在停止服务..."
run_docker_compose down

echo ""
echo "正在启动服务..."
run_docker_compose up -d

if [ $? -eq 0 ]; then
    echo ""
    echo "========================================"
    echo "数据库服务重启成功！"
    echo "========================================"
    echo ""
    echo "查看服务状态: $DOCKER_COMPOSE_CMD ps"
    echo "查看日志: $DOCKER_COMPOSE_CMD logs -f"
    echo ""
else
    echo ""
    echo "========================================"
    echo "数据库服务重启失败！"
    echo "========================================"
    echo ""
    exit 1
fi



