from __future__ import annotations

from dataclasses import dataclass
from typing import Protocol

from .editor import TextEditor, _Snapshot
from .exceptions import TextEditorError


class Command(Protocol):
    def execute(self) -> None:
        ...

    def undo(self) -> None:
        ...


@dataclass
class _EditCommand:
    editor: TextEditor
    _snapshot: _Snapshot | None = None
    _executed: bool = False

    def execute(self) -> None:
        self._snapshot = self.editor.snapshot()
        self._executed = True
        self._do_execute()

    def undo(self) -> None:
        if not self._executed or self._snapshot is None:
            raise TextEditorError("命令尚未执行，无法撤销")
        self.editor.restore(self._snapshot)
        self._executed = False

    def _do_execute(self) -> None:
        raise NotImplementedError


class AppendCommand(_EditCommand):
    def __init__(self, editor: TextEditor, text: str) -> None:
        super().__init__(editor)
        self._text = text

    def _do_execute(self) -> None:
        self.editor.append(self._text)


class InsertCommand(_EditCommand):
    def __init__(self, editor: TextEditor, line: int, col: int, text: str) -> None:
        super().__init__(editor)
        self._line = line
        self._col = col
        self._text = text

    def _do_execute(self) -> None:
        self.editor.insert(self._line, self._col, self._text)


class DeleteCommand(_EditCommand):
    def __init__(self, editor: TextEditor, line: int, col: int, length: int) -> None:
        super().__init__(editor)
        self._line = line
        self._col = col
        self._length = length

    def _do_execute(self) -> None:
        self.editor.delete(self._line, self._col, self._length)


class ReplaceCommand(_EditCommand):
    def __init__(self, editor: TextEditor, line: int, col: int, length: int, text: str) -> None:
        super().__init__(editor)
        self._line = line
        self._col = col
        self._length = length
        self._text = text

    def _do_execute(self) -> None:
        self.editor.replace(self._line, self._col, self._length, self._text)

