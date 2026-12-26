"""Run after ./gradlew wearReference. Requires Pillow and NumPy."""
from collections import defaultdict
from pathlib import Path
from statistics import mean, median
from zipfile import ZipFile
import math
import re

import numpy as np
from PIL import Image

root = Path(__file__).resolve().parents[1]
docs = root / "docs"
version = "1.8.0-beta01"
jar = root / f"build/wear-reference/{version}/compose-material3-{version}-sources.jar"
groups = re.findall(r"^\| (\w+) \| 对应 \|", (docs / "coverage.md").read_text(encoding="utf8"), re.M)
with ZipFile(jar) as archive:
    sources = {Path(name).stem for name in archive.namelist() if name.endswith(".kt")}
if len(set(groups)) != 48 or set(groups) - sources:
    raise ValueError(f"Check source coverage: {set(groups) - sources}")


def family(name):
    for pattern, group in [
        ("^alertContent", "AlertDialog"), ("Confirmation_", "ConfirmationDialog"),
        ("^datePicker", "DatePicker"), ("^durationPicker", "DurationPicker"),
        ("^timePicker", "TimePicker"), ("^list", "ListHeader"),
        ("^arc_", "ArcProgressIndicator"), ("^linear_", "LinearProgressIndicator"),
        ("^segmented_", "SegmentedCircularProgressIndicator"),
        ("^progress_", "CircularProgressIndicator"), ("^slider_", "Slider"),
        ("^stepper_", "Stepper"), ("card_", "Card"), ("^edge_button", "EdgeButton"),
        ("^button_group", "ButtonGroup"), ("radio_button", "RadioButton"),
        ("_switch", "SwitchButton"), ("_checkbox", "CheckboxButton"),
        ("icon_toggle_button", "IconToggleButton"), ("text_toggle_button", "TextToggleButton"),
        ("icon_button", "IconButton"), ("text_button", "TextButton"),
        ("^(button|child_button|compact_button|filled_tonal_button|outlined_tonal_button)_", "Button"),
    ]:
        if re.search(pattern, name):
            return group
    raise ValueError(name)


rows = []
by_group = defaultdict(list)
for path in sorted((docs / "comparisons").glob("*.png")):
    with Image.open(path) as image:
        pixels = np.asarray(image.convert("RGB"), dtype=np.int16)
    height, remainder = divmod(len(pixels) - 4, 2)
    if remainder or height <= 0:
        raise ValueError(path)
    ref, actual = pixels[:height], pixels[height + 4:]
    delta = np.abs(ref - actual)
    changed = (delta.max(axis=2) > 16).sum()
    visible = np.any((ref != 0) | (actual != 0), axis=2).sum()
    group = family(path.stem)
    if group not in groups:
        raise ValueError(group)
    row = (float(delta.mean()), path.name, group, changed, visible)
    rows.append(row)
    by_group[group].append(row)

rows.sort(reverse=True)
errors = sorted(r[0] for r in rows)
lines = [
    "# 官方图与 Java View 分项对比", "",
    f"核对 [覆盖清单](coverage.md) 中的 {len(groups)} 个 Kotlin 文件名均存在于 {version} 源码包。"
    f"按主测组件归类，{len(rows)} 张[固定版本参考图](comparison.md)覆盖 {len(by_group)} 组。"
    "组合场景只计一次，空行标记为「未单测」。文件名核对不代表 API 或行为等价。", "",
    f"每个场景等权。RGB MAE 均值 {mean(errors):.3f}，中位数 {median(errors):.3f}，"
    f"P95 {errors[math.ceil(.95 * len(errors)) - 1]:.3f}（向上取整），最大 {max(errors):.3f}，范围 0–255。", "",
    "为减少黑底对均值的影响，另列任一通道差值超过 16 的像素数，占两图非纯黑区域并集的比例。"
    "组内按像素汇总。纯黑对纯黑没有分母，记为 —。此项会受抗锯齿、字体回退及背景颜色影响。"
    "两项指标均排除 4px 分隔条，均不衡量动画、延迟或手感。", "",
    "在仓库根目录运行 `./gradlew wearReference` 和 `python3 tools/visual_report.py` 可复算，需 Pillow 和 NumPy。", "",
    "| 官方源码 | 图数 | 平均 MAE | 差值 >16 | 最大误差场景 |",
    "| --- | ---: | ---: | ---: | --- |",
]


def rate(items):
    denominator = sum(r[4] for r in items)
    return f"{sum(r[3] for r in items) / denominator:.2%}" if denominator else "—"


for group in groups:
    items = by_group[group]
    if not items:
        lines.append(f"| {group} | 0 | — | — | 未单测 |")
        continue
    worst, name, *_ = max(items)
    lines.append(f"| {group} | {len(items)} | {mean(r[0] for r in items):.3f} | "
                 f"{rate(items)} | [{worst:.3f}](comparisons/{name}) |")
lines += ["", "## 按 MAE 降序排列", "", "| 场景 | 组件 | MAE | 差值 >16 |", "| --- | --- | ---: | ---: |"]
for row in rows:
    error, name, group, *_ = row
    lines.append(f"| [{Path(name).stem}](comparisons/{name}) | {group} | {error:.3f} | {rate([row])} |")
(docs / "visual-report.md").write_text("\n".join(lines) + "\n", encoding="utf8")
