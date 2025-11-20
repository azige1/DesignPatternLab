from __future__ import annotations

from dataclasses import dataclass
from pathlib import Path
from typing import List

from .exceptions import TextEditorError


def _normalize_newlines(text: str) -> str:
    return text.replace("\r\n", "\n").replace("\r", "\n")


def _split_lines(text: str) -> List[str]:
    return _normalize_newlines(text).split("\n")


@dataclass(frozen=True)
class _Snapshot:
    lines: List[str]
    modified: bool


class TextEditor:
    """逐行文本编辑器，支持插入、删除、替换和快照。"""

    def __init__(self) -> None:
        self._lines: List[str] = [""]
        self._modified = False

    # 基础编辑操作 ---------------------------------------------------------
    def append(self, text: str) -> None:
        if not text:
            return
        segments = _split_lines(text)
        self._ensure_initialized()
        self._lines[-1] += segments[0]
        self._lines.extend(segments[1:])
        self._modified = True

    def insert(self, line: int, col: int, text: str) -> None:
        if text is None:
            raise TextEditorError("text 不能为空")
        if not text:
            return
        self._ensure_initialized()
        line_index = self._to_line_index(line)
        col_index = self._to_col_index(line_index, col)
        base = self._lines[line_index]
        prefix, suffix = base[:col_index], base[col_index:]
        segments = _split_lines(text)
        replacement: List[str] = []
        replacement.append(prefix + segments[0])
        if len(segments) == 1:
            replacement[-1] += suffix
        else:
            replacement.extend(segments[1:-1])
            replacement.append(segments[-1] + suffix)
        self._lines.pop(line_index)
        self._lines[line_index:line_index] = replacement
        self._modified = True

    def delete(self, line: int, col: int, length: int) -> None:
        if length < 0:
            raise TextEditorError("length 不能小于 0")
        self._ensure_initialized()
        line_index = self._to_line_index(line)
        col_index = self._to_col_index(line_index, col)
        base = self._lines[line_index]
        if col_index + length > len(base):
            raise TextEditorError("删除范围越界")
        self._lines[line_index] = base[:col_index] + base[col_index + length :]
        self._modified = True

    def replace(self, line: int, col: int, length: int, text: str) -> None:
        if text is None:
            raise TextEditorError("text 不能为空")
        self._ensure_initialized()
        line_index = self._to_line_index(line)
        col_index = self._to_col_index(line_index, col)
        base = self._lines[line_index]
        if length < 0 or col_index + length > len(base):
            raise TextEditorError("替换范围越界")
        prefix, suffix = base[:col_index], base[col_index + length :]
        segments = _split_lines(text)
        replacement: List[str] = []
        replacement.append(prefix + segments[0])
        if len(segments) == 1:
            replacement[-1] += suffix
        else:
            replacement.extend(segments[1:-1])
            replacement.append(segments[-1] + suffix)
        self._lines.pop(line_index)
        self._lines[line_index:line_index] = replacement
        self._modified = True

    # 显示与持久化 ---------------------------------------------------------
    def show(self) -> str:
        return "\n".join(self._lines)

    def show_range(self, start_line: int, end_line: int) -> str:
        if start_line < 1 or end_line < 1 or start_line > end_line:
            raise TextEditorError("行区间非法")
        if not self._lines:
            return ""
        start_idx = self._to_line_index(start_line)
        end_idx = self._to_line_index(end_line)
        return "\n".join(self._lines[start_idx : end_idx + 1])

    def save(self, target: Path) -> None:
        target = Path(target)
        target.parent.mkdir(parents=True, exist_ok=True)
        target.write_text(self.show(), encoding="utf-8")
        self._modified = False

    def load(self, source: Path) -> None:
        source = Path(source)
        content = source.read_text(encoding="utf-8") if source.exists() else ""
        lines = _split_lines(content)
        self._lines = lines if lines else [""]
        self._modified = False

    # 状态 ---------------------------------------------------------------
    def is_modified(self) -> bool:
        return self._modified

    def snapshot(self) -> _Snapshot:
        return _Snapshot(self._lines.copy(), self._modified)

    def restore(self, snapshot: _Snapshot) -> None:
        self._lines = snapshot.lines.copy() or [""]
        self._modified = snapshot.modified

    # 辅助 ---------------------------------------------------------------
    def _ensure_initialized(self) -> None:
        if not self._lines:
            self._lines = [""]

    def _to_line_index(self, line: int) -> int:
        if line < 1 or line > len(self._lines):
            raise TextEditorError(f"行号越界: {line}")
        return line - 1

    def _to_col_index(self, line_index: int, col: int) -> int:
        if col < 1:
            raise TextEditorError("列号必须从 1 开始")
        line_value = self._lines[line_index]
        if col - 1 > len(line_value):
            raise TextEditorError(f"列号越界: {col}")
        return col - 1

