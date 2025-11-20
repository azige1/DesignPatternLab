from __future__ import annotations

from dataclasses import dataclass
from pathlib import Path
from typing import List, Set

from .command_invoker import CommandInvoker
from .commands import AppendCommand, Command, DeleteCommand, InsertCommand, ReplaceCommand
from .editor import TextEditor
from .exceptions import TextEditorError, WorkspaceError
from .observers import Observer


@dataclass
class _EditorSession:
    editor: TextEditor
    file: Path


@dataclass
class SessionInfo:
    file: Path
    modified: bool
    is_current: bool


class Workspace:
    """工作区控制器，负责文件会话、命令以及状态持久化。"""

    def __init__(self, root_dir: Path) -> None:
        if root_dir is None:
            raise WorkspaceError("root_dir 不能为空")
        self._root_dir = Path(root_dir).resolve()
        self._root_dir.mkdir(parents=True, exist_ok=True)
        self._state_file = self._root_dir / ".workspace_state"
        self._sessions: List[_EditorSession] = []
        self._current_index = -1
        self._observers: List[Observer] = []
        self._logging_enabled = True
        self._logging_files: Set[Path] = set()
        self._invoker = CommandInvoker()
        self._restore_state()

    # 文件会话 --------------------------------------------------------------
    def init(self, file_path: Path, *, with_log: bool = False) -> TextEditor:
        resolved = self._resolve(file_path)
        resolved.parent.mkdir(parents=True, exist_ok=True)
        if resolved.exists():
            resolved.unlink()
        resolved.touch()
        editor = TextEditor()
        editor.save(resolved)
        if with_log:
            resolved.write_text("# log\n", encoding="utf-8")
            editor.load(resolved)
            self.enable_file_logging(resolved, True)
        self._add_session(editor, resolved)
        self._notify_event(resolved, "action=init")
        return editor

    def load(self, file_path: Path) -> TextEditor:
        resolved = self._resolve(file_path)
        resolved.parent.mkdir(parents=True, exist_ok=True)
        editor = TextEditor()
        editor.load(resolved)
        self._add_session(editor, resolved)
        if self._has_log_directive(resolved):
            self.enable_file_logging(resolved, True)
        self._notify_event(resolved, "action=load")
        return editor

    def close(self, file_path: Path | None = None) -> None:
        resolved = self._resolve(file_path or self.get_current_file())
        index = self._index_of(resolved)
        if index == -1:
            raise TextEditorError(f"文件未在工作区中: {resolved}")
        self._sessions.pop(index)
        if self._sessions:
            self._current_index = min(self._current_index, len(self._sessions) - 1)
        else:
            self._current_index = -1
        self._notify_event(resolved, "action=close")

    def set_current(self, file_path: Path) -> None:
        resolved = self._resolve(file_path)
        index = self._index_of(resolved)
        if index == -1:
            raise TextEditorError(f"文件未在工作区中: {resolved}")
        self._current_index = index
        self._notify_event(resolved, "action=switch")

    def get_current_editor(self) -> TextEditor:
        if self._current_index < 0 or self._current_index >= len(self._sessions):
            raise TextEditorError("当前没有活跃的编辑器")
        return self._sessions[self._current_index].editor

    def get_current_file(self) -> Path:
        if self._current_index < 0 or self._current_index >= len(self._sessions):
            raise TextEditorError("当前没有活跃的文件")
        return self._sessions[self._current_index].file

    def get_open_files(self) -> List[Path]:
        return [session.file for session in self._sessions]

    # 编辑行为 --------------------------------------------------------------
    def append(self, text: str) -> None:
        self.execute_edit(AppendCommand(self.get_current_editor(), text))

    def insert(self, line: int, col: int, text: str) -> None:
        self.execute_edit(InsertCommand(self.get_current_editor(), line, col, text))

    def delete(self, line: int, col: int, length: int) -> None:
        self.execute_edit(DeleteCommand(self.get_current_editor(), line, col, length))

    def replace(self, line: int, col: int, length: int, text: str) -> None:
        self.execute_edit(ReplaceCommand(self.get_current_editor(), line, col, length, text))

    def execute_edit(self, command: Command) -> None:
        self._invoker.execute(command)
        self._notify_event(self.get_current_file(), f"action=edit command={command.__class__.__name__}")

    def undo(self) -> None:
        self._invoker.undo()
        self._notify_event(self.get_current_file(), "action=undo")

    def redo(self) -> None:
        self._invoker.redo()
        self._notify_event(self.get_current_file(), "action=redo")

    def save_current(self) -> None:
        editor = self.get_current_editor()
        file_path = self.get_current_file()
        editor.save(file_path)
        self._notify_event(file_path, "action=save")

    def save_file(self, file_path: Path) -> None:
        session = self._get_session(self._resolve(file_path))
        if session is None:
            raise TextEditorError(f"文件未在工作区中: {file_path}")
        session.editor.save(session.file)
        self._notify_event(session.file, "action=save")

    def save_all(self) -> None:
        for session in self._sessions:
            session.editor.save(session.file)
            self._notify_event(session.file, "action=save")

    def enable_file_logging(self, file_path: Path, enabled: bool) -> None:
        resolved = self._resolve(file_path)
        if enabled:
            self._logging_files.add(resolved)
        else:
            self._logging_files.discard(resolved)

    def is_logging_enabled(self, file_path: Path) -> bool:
        return self._resolve(file_path) in self._logging_files

    def dir_tree(self, target: Path | None = None) -> str:
        base = self._resolve(target) if target else self._root_dir
        lines = [str(base)]
        self._build_tree(base, "", lines)
        tree = "\n".join(lines)
        self.notify_observers(f'action=dir-tree root="{base}"')
        return tree

    def exit(self) -> None:
        self._save_state()
        self.notify_observers("action=exit")

    # 观察者 ---------------------------------------------------------------
    def attach(self, observer: Observer) -> None:
        self._observers.append(observer)

    def detach(self, observer: Observer) -> None:
        self._observers = [obs for obs in self._observers if obs is not observer]

    def notify_observers(self, event: str) -> None:
        if not self._logging_enabled:
            return
        for observer in list(self._observers):
            observer.update(event)

    def describe_sessions(self) -> List[SessionInfo]:
        return [
            SessionInfo(
                file=session.file,
                modified=session.editor.is_modified(),
                is_current=(idx == self._current_index),
            )
            for idx, session in enumerate(self._sessions)
        ]

    def is_file_modified(self, file_path: Path) -> bool:
        session = self._get_session(self._resolve(file_path))
        if session is None:
            raise TextEditorError(f"文件未在工作区中: {file_path}")
        return session.editor.is_modified()

    def show_log(self, file_path: Path) -> str:
        log_file = self._log_file_for(self._resolve(file_path))
        if not log_file.exists():
            raise TextEditorError(f"日志不存在: {log_file}")
        return log_file.read_text(encoding="utf-8")

    # 内部工具 -------------------------------------------------------------
    def _notify_event(self, file_path: Path | None, details: str) -> None:
        if file_path is not None:
            resolved = self._resolve(file_path)
            if resolved not in self._logging_files:
                return
            event = f'file="{resolved}" {details}'
        else:
            event = details
        self.notify_observers(event)

    def _resolve(self, file_path: Path | str) -> Path:
        if file_path is None:
            raise WorkspaceError("file 不能为空")
        path = Path(file_path)
        return path if path.is_absolute() else (self._root_dir / path).resolve()

    def _add_session(self, editor: TextEditor, file_path: Path) -> None:
        existing = self._index_of(file_path)
        session = _EditorSession(editor=editor, file=file_path)
        if existing != -1:
            self._sessions[existing] = session
            self._current_index = existing
        else:
            self._sessions.append(session)
            self._current_index = len(self._sessions) - 1

    def _index_of(self, file_path: Path) -> int:
        for idx, session in enumerate(self._sessions):
            if session.file == file_path:
                return idx
        return -1

    def _get_session(self, file_path: Path) -> _EditorSession | None:
        index = self._index_of(file_path)
        return self._sessions[index] if index != -1 else None

    def _build_tree(self, directory: Path, indent: str, lines: List[str]) -> None:
        entries = sorted(directory.iterdir(), key=lambda p: p.name)
        for idx, entry in enumerate(entries):
            last = idx == len(entries) - 1
            connector = "`-- " if last else "|-- "
            lines.append(f"{indent}{connector}{entry.name}")
            if entry.is_dir():
                self._build_tree(entry, indent + ("    " if last else "|   "), lines)

    def _save_state(self) -> None:
        data = {
            "activeIndex": str(self._current_index),
            "loggingEnabled": str(self._logging_enabled),
            "fileCount": str(len(self._sessions)),
        }
        for idx, session in enumerate(self._sessions):
            data[f"file.{idx}"] = str(session.file)
        data["loggingFileCount"] = str(len(self._logging_files))
        for idx, file_path in enumerate(sorted(self._logging_files)):
            data[f"loggingFile.{idx}"] = str(file_path)
        content = "\n".join(f"{k}={v}" for k, v in data.items())
        self._state_file.parent.mkdir(parents=True, exist_ok=True)
        self._state_file.write_text(content, encoding="utf-8")

    def _restore_state(self) -> None:
        if not self._state_file.exists():
            return
        data: dict[str, str] = {}
        for line in self._state_file.read_text(encoding="utf-8").splitlines():
            if "=" in line:
                key, value = line.split("=", 1)
                data[key.strip()] = value.strip()
        file_count = int(data.get("fileCount", "0"))
        for idx in range(file_count):
            key = f"file.{idx}"
            file_str = data.get(key)
            if not file_str:
                continue
            path = Path(file_str)
            if not path.exists():
                continue
            editor = TextEditor()
            editor.load(path)
            self._sessions.append(_EditorSession(editor=editor, file=path))
        if self._sessions:
            self._current_index = min(int(data.get("activeIndex", "0")), len(self._sessions) - 1)
        else:
            self._current_index = -1
        self._logging_enabled = data.get("loggingEnabled", "True").lower() == "true"
        logging_count = int(data.get("loggingFileCount", "0"))
        for idx in range(logging_count):
            entry = data.get(f"loggingFile.{idx}")
            if entry:
                self._logging_files.add(Path(entry))
        self.notify_observers(f"action=restore count={len(self._sessions)}")

    def _log_file_for(self, target: Path) -> Path:
        parent = target.parent if target.parent else self._root_dir
        name = target.name or "workspace"
        log_name = f".{name.lstrip('.')}.log"
        return (parent / log_name).resolve()

    def _has_log_directive(self, file_path: Path) -> bool:
        if not file_path.exists():
            return False
        first_line = file_path.read_text(encoding="utf-8").splitlines()
        return bool(first_line) and first_line[0].strip() == "# log"

