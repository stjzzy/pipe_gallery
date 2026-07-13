#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
批量生成激活码：

输入文件（默认按行）：每行一个机器码（允许带 '-' 或空格）
输出 CSV：machine_code,activation_code

用法：
  python scripts/bulk_gen.py input.txt --salt "你的盐" --out out.csv
"""

import argparse
import csv
from pathlib import Path

from gen_code import activation_code, wrap12


def main() -> int:
    p = argparse.ArgumentParser()
    p.add_argument("input", help="机器码列表文件（每行一个）")
    p.add_argument("--salt", required=True, help="应用专属盐")
    p.add_argument("--out", default="activation_codes.csv", help="输出 CSV 文件名")
    args = p.parse_args()

    in_path = Path(args.input)
    lines = [ln.strip() for ln in in_path.read_text(encoding="utf-8").splitlines() if ln.strip()]

    out_path = Path(args.out)
    with out_path.open("w", newline="", encoding="utf-8") as f:
        w = csv.writer(f)
        w.writerow(["machine_code", "activation_code"])
        for ln in lines:
            machine = wrap12(ln, no_wrap=False)
            act = activation_code(machine, args.salt, no_wrap=False)
            w.writerow([machine, act])

    print(str(out_path))
    return 0


if __name__ == "__main__":
    raise SystemExit(main())

