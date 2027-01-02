# -*- coding: utf-8 -*-
"""响马卦 —— 全离线翻牌引擎（依据反编译 ac6b.js 逐行复刻）

规则（原 JS）：
- 盘面 3 行 × 6 列 = 18 格，每格随机抽一张卦图（1..9）；
- 候选池 = 已出现次数 < 2 的图号（每图最多出现 2 次，18 格刚好 9 图 × 2）；
- 候选池为空时清空计数重新开始；
- 伪随机：seed = (9301 * seed + 49297) % 233280，取 index = seed % 候选数（初始 seed = 时间戳毫秒）；
- 抽中图号 n 后计数 +1，图片路径 /static/pages/xmg/{n}.webp。

本引擎无服务端排盘接口，基准为原 JS 逻辑本身（tests 里用 node 直接执行同公式逐序列比对）。
"""
import argparse
import json
import time

IMG_COUNT = 9
MAX_PER_IMAGE = 2


class 响马卦:
    def __init__(self, seed=None, rows=3, cols=6):
        self.seed = int(seed) if seed is not None else int(time.time() * 1000)
        self.rows, self.cols = rows, cols
        self.usage = {}
        self.grid = [[None] * cols for _ in range(rows)]
        self.flipped = [[False] * cols for _ in range(rows)]

    def _next_image(self):
        cands = [i for i in range(1, IMG_COUNT + 1) if self.usage.get(i, 0) < MAX_PER_IMAGE]
        if not cands:
            self.usage = {}
            cands = list(range(1, IMG_COUNT + 1))
        # 与 JS 双精度浮点运算保持一致（Date.now() 毫秒级种子会超过 2^53 精度边界）
        self.seed = int((9301.0 * float(self.seed) + 49297) % 233280)
        n = cands[self.seed % len(cands)]
        self.usage[n] = self.usage.get(n, 0) + 1
        return n

    def flip(self, row, col):
        """翻开一格（已翻过的格不可再翻，返回 None）；返回图片序号"""
        if self.flipped[row][col]:
            return None
        n = self._next_image()
        self.grid[row][col] = n
        self.flipped[row][col] = True
        return n

    def reset(self, seed=None):
        self.seed = int(seed) if seed is not None else int(time.time() * 1000)
        self.usage = {}
        self.grid = [[None] * self.cols for _ in range(self.rows)]
        self.flipped = [[False] * self.cols for _ in range(self.rows)]

    def play_all(self):
        """依次翻开全部 18 格（按行优先），返回图号 grid"""
        for r in range(self.rows):
            for c in range(self.cols):
                self.flip(r, c)
        return self.grid


def 排盘(seed=None):
    g = 响马卦(seed)
    grid = g.play_all()
    return {
        "seed": g.seed,
        "grid": grid,
        "images": [[f"/static/pages/xmg/{n}.webp" for n in row] for row in grid],
    }


def main():
    ap = argparse.ArgumentParser(description="响马卦全离线翻牌引擎")
    ap.add_argument("--seed", type=int, default=None, help="随机种子（=时间戳毫秒）")
    ap.add_argument("--json", action="store_true")
    a = ap.parse_args()
    r = 排盘(a.seed)
    if a.json:
        print(json.dumps(r, ensure_ascii=False, indent=2))
    else:
        for row in r["grid"]:
            print(" ".join(str(x) for x in row))


if __name__ == "__main__":
    main()
