from __future__ import annotations

from collections import deque
from typing import Deque

from .commands import Command
from .exceptions import TextEditorError


class CommandInvoker:
    """管理命令执行以及 undo/redo 栈。"""

    def __init__(self) -> None:
        self._undo_stack: Deque[Command] = deque()
        self._redo_stack: Deque[Command] = deque()

    def execute(self, command: Command) -> None:
        command.execute()
        self._undo_stack.appendleft(command)
        self._redo_stack.clear()

    def can_undo(self) -> bool:
        return bool(self._undo_stack)

    def can_redo(self) -> bool:
        return bool(self._redo_stack)

    def undo(self) -> None:
        if not self.can_undo():
            raise TextEditorError("没有可撤销的命令")
        command = self._undo_stack.popleft()
        command.undo()
        self._redo_stack.appendleft(command)

    def redo(self) -> None:
        if not self.can_redo():
            raise TextEditorError("没有可重做的命令")
        command = self._redo_stack.popleft()
        command.execute()
        self._undo_stack.appendleft(command)

    def clear(self) -> None:
        self._undo_stack.clear()
        self._redo_stack.clear()

