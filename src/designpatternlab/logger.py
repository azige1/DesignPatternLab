from __future__ import annotations

import re
from datetime import datetime, timezone
from pathlib import Path

from .exceptions import WorkspaceError

_FILE_PATTERN = re.compile(r'file="([^"]+)"')


class Logger:
    """观察者：将 workspace 事件写入隐藏日志。"""

    def __init__(self, default_log_dir: Path) -> None:
        self._default_log_dir = Path(default_log_dir).resolve()

    def update(self, event: str) -> None:
        if event is None:
            raise WorkspaceError("event 不能为空")
        log_file = self._resolve_log_file(event)
        self._write_line(log_file, self._format_line(event))

    def _resolve_log_file(self, event: str) -> Path:
        match = _FILE_PATTERN.search(event)
        target = Path(match.group(1)) if match else self._default_log_dir / "workspace"
        parent = target.parent if target.parent else self._default_log_dir
        name = target.name or "workspace"
        log_name = f".{name.lstrip('.')}.log"
        return (parent / log_name).resolve()

    def _format_line(self, event: str) -> str:
        ts = datetime.now(timezone.utc).isoformat()
        return f"{ts} {event}\n"

    def _write_line(self, log_file: Path, line: str) -> None:
        try:
            log_file.parent.mkdir(parents=True, exist_ok=True)
            with log_file.open("a", encoding="utf-8") as fh:
                fh.write(line)
        except OSError as exc:
            raise WorkspaceError(f"写入日志失败: {exc}") from exc

