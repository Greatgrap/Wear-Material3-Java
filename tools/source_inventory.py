"""Compare the pinned Material 3 source inventory with the documented View mappings."""
from collections import Counter
import hashlib
from pathlib import Path
import re
from zipfile import ZipFile

root = Path(__file__).resolve().parents[1]
docs = root / "docs"
java = Path("wear/src/main/java/dev/javawear/md3")
props = dict(line.split("=", 1) for line in (root / "wear-reference.properties").read_text().splitlines()
             if "=" in line and not line.startswith("#"))
v = props["version"]
jar = root / f"build/wear-reference/{v}/compose-material3-{v}-sources.jar"
if hashlib.sha256(jar.read_bytes()).hexdigest() != props["compose-material3"]:
    raise ValueError("Mismatched AndroidX source archive")

groups = dict(re.findall(r"^\| (\w+) \| 对应 \| (.*?) \|$",
                         (docs / "coverage.md").read_text(encoding="utf8"), re.M))
# Match explicit top-level declarations in this source release. Keep overloads in the count.
pattern = re.compile(r"^public (?:inline )?fun (?:<.*?> )?(?:[\w<>]+\.)?(\w+)\(")
entries = {}
with ZipFile(jar) as archive:
    files = [p for p in archive.namelist() if p.endswith(".kt")]
    for path in files:
        code = archive.read(path).decode().splitlines()
        names = Counter()
        for line in code:
            match = pattern.match(line)
            if match:
                names[match[1]] += 1
            elif line.startswith("public ") and "fun " in line:
                raise ValueError(line)
        if names:
            key = Path(path).stem
            if key in entries:
                raise ValueError(f"Duplicate {key}")
            entries[key] = names

if not groups or groups.keys() - entries.keys():
    raise ValueError(f"Check component names: {groups.keys() - entries.keys()}")
extra = sorted(entries.keys() - groups.keys())
total = sum(sum(counts.values()) for counts in entries.values())
lines = [
    "# AndroidX Material 3 源码入口对照", "",
    f"读取并核验 [Google Maven {v} 源码包](https://dl.google.com/dl/android/maven2/androidx/"
    f"wear/compose/compose-material3/{v}/{jar.name}) 的 SHA-256。扫描 {len(files)} 个 Kotlin 文件，"
    f"其中 {len(entries)} 个文件包含 {total} 条显式公开顶层函数声明（含重载）。"
    f"[功能清单](coverage.md)按 {len(groups)} 个组件文件分组，另有 {len(extra)} 个文件单列。", "",
    "按文件列出函数名，× 表示同名声明数。右栏链接到清单所列 Java 文件，检查文件是否存在，"
    "没有据此判定参数、状态、动画或无障碍行为等价。统计仅含行首 public fun 或 public inline fun，"
    "不计成员函数、属性、类型定义、隐式可见性和其他 Maven 模块。", "",
    "运行 `./gradlew wearReference` 后执行 `python3 tools/source_inventory.py` 可复算。"
    "另见[独立滚动条行为核对](scroll-indicator.md)和[逐图对照](visual-report.md)。", "",
    "| 官方文件 | 公开顶层函数 | Java 实现 |", "| --- | --- | --- |"
]


def functions(name):
    return "、".join(f"`{func}`" + (f" ×{n}" if n > 1 else "") for func, n in entries[name].items())


for name, mapped in groups.items():
    targets = re.match(r"[A-Za-z]+(?:、[A-Za-z]+)*", mapped).group().split("、")
    if name == "ScrollIndicator":
        targets.append("ScrollIndicator")
    if name == "SwipeToDismissBox":
        targets.append("WearNavigator")
    for target in targets:
        if not (root / java / f"{target}.java").is_file():
            raise ValueError(target)
    links = "、".join(f"[{target}](../{java}/{target}.java)" for target in targets)
    lines.append(f"| {name}.kt | {functions(name)} | {links} |")
lines += ["", "## 组件分组之外的文件", "",
          "这些入口包括修饰符、手势配置和颜色工具等。表中保留官方名称，未逐项建立 Java API 映射。", "",
          "| 官方文件 | 公开顶层函数 |", "| --- | --- |"]
lines += [f"| {name}.kt | {functions(name)} |" for name in extra]
(docs / "source-inventory.md").write_text("\n".join(lines) + "\n", encoding="utf8")
