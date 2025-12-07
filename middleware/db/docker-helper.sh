#!/bin/bash
# Docker 命令检测辅助脚本
# 用于在 Git Bash、Linux、Mac 环境下正确调用 Docker 命令

detect_docker_compose_cmd() {
    # 检测是否在 Git Bash 环境 (Windows)
    if [[ "$MSYSTEM" == "MINGW"* ]] || [[ -n "$WINDIR" ]]; then
        # Git Bash 环境，尝试使用 Windows 路径或 cmd.exe
        
        # 首先尝试直接调用 docker（可能在 PATH 中）
        if command -v docker.exe &> /dev/null 2>&1; then
            if docker.exe compose version &> /dev/null 2>&1; then
                echo "docker.exe compose"
                return 0
            fi
        fi
        
        # 尝试常见的 Docker 安装路径
        DOCKER_PATHS=(
            "/c/Program Files/Docker/Docker/resources/bin/docker.exe"
            "/c/Program Files (x86)/Docker/Docker/resources/bin/docker.exe"
        )
        
        for docker_path in "${DOCKER_PATHS[@]}"; do
            if [ -f "$docker_path" ]; then
                if "$docker_path" compose version &> /dev/null 2>&1; then
                    echo "$docker_path compose"
                    return 0
                fi
            fi
        done
        
        # 通过 cmd.exe 调用 docker
        if command -v cmd.exe &> /dev/null; then
            # 测试 docker compose
            if cmd.exe //c "docker compose version" &> /dev/null 2>&1; then
                echo "cmd.exe //c docker compose"
                return 0
            # 测试 docker-compose
            elif cmd.exe //c "docker-compose version" &> /dev/null 2>&1; then
                echo "cmd.exe //c docker-compose"
                return 0
            fi
        fi
        
        # 如果都失败，尝试直接使用 docker-compose.exe
        if command -v docker-compose.exe &> /dev/null 2>&1; then
            echo "docker-compose.exe"
            return 0
        fi
        
        return 1
    else
        # Linux/Mac 环境
        if command -v docker &> /dev/null; then
            # 优先使用新版本的 docker compose (无连字符)
            if docker compose version &> /dev/null 2>&1; then
                echo "docker compose"
                return 0
            # 回退到旧版本的 docker-compose (有连字符)
            elif command -v docker-compose &> /dev/null; then
                echo "docker-compose"
                return 0
            fi
        fi
        
        return 1
    fi
}




