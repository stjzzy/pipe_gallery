#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
一机一码（离线）算码脚本 —— 薄封装 / 委托层
============================================
本文件不再维护算法，统一委托给「裂变营销加注册码」skill 的唯一算号器：

    ~/.workbuddy/skills/裂变营销加注册码/scripts/ActivationGenerator.py

这样 pipe_gallery 工程与 skill 共用同一份算码逻辑，绝不会出现两份脚本分歧
（保留连字符、按应用名派生盐等行为完全一致）。

CLI 与原脚本兼容，常用：
  python scripts/gen_code.py "XXXX-XXXX-XXXX" --app "管廊巡检"
  python scripts/gen_code.py "XXXX-XXXX-XXXX" --salt "你的盐"
  python scripts/gen_code.py "XXXX-XXXX-XXXX" --app "管廊巡检" --check "激活码"
  python scripts/gen_code.py --from-android-id "androidId串" --app "管廊巡检"

说明：
- 本脚本会自动查找 skill 的 ActivationGenerator.py；找到则直接委托（含全部高级参数，
  如 --no-wrap / -o / --from-android-id），行为与该脚本完全一致。
- 若 skill 不存在（如换机器且未安装该 skill），会打印提示并退出，不会用旧算法兜底，
  以避免静默产生不一致的激活码。
"""

import os
import subprocess
import sys


def _find_skill_generator() -> str | None:
    """定位 skill 的 ActivationGenerator.py。"""
    candidates = [
        # 用户级 skill 标准位置
        os.path.expanduser(
            "~/.workbuddy/skills/裂变营销加注册码/scripts/ActivationGenerator.py"
        ),
        os.path.expanduser(
            "~/.workbuddy/skills/fission-marketing-and-license/scripts/ActivationGenerator.py"
        ),
    ]
    for path in candidates:
        if os.path.isfile(path):
            return path
    return None


def main() -> int:
    generator = _find_skill_generator()
    if generator is None:
        sys.stderr.write(
            "错误：找不到「裂变营销加注册码」skill 的唯一算号器 ActivationGenerator.py。\n"
            "请确认已安装该 skill（通常位于 ~/.workbuddy/skills/裂变营销加注册码/），\n"
            "或直接使用：\n"
            "  python ~/.workbuddy/skills/裂变营销加注册码/scripts/ActivationGenerator.py "
            + " ".join(sys.argv[1:]) + "\n"
        )
        return 3

    # 直接委托：把当前命令行参数原样传给 skill 算号器
    cmd = [sys.executable, generator] + sys.argv[1:]
    return subprocess.call(cmd)


if __name__ == "__main__":
    raise SystemExit(main())
