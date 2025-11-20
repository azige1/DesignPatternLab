from __future__ import annotations

import shlex
import sys
from pathlib import Path
from typing import List

from .commands import AppendCommand, DeleteCommand, InsertCommand, ReplaceCommand
from .exceptions import TextEditorError, WorkspaceError
from .logger import Logger
from .workspace import SessionInfo, Workspace


class Application:
    def __init__(self, workspace: Workspace) -> None:
        self._workspace = workspace

    def run(self) -> None:
        while True:
            self._print_prompt()
            try:
                line = input()
            except EOFError:
                self._workspace.exit()
                break
            line = line.strip()
            if not line:
                continue
            try:
                if not self._handle_command(line):
                    break
            except (TextEditorError, ValueError) as exc:
                print(f"指令错误: {exc}", file=sys.stderr)
            except OSError as exc:
                print(f"I/O 错误: {exc}", file=sys.stderr)

    def _print_prompt(self) -> None:
        try:
            current = self._workspace.get_current_file()
            prefix = current.name or str(current)
        except TextEditorError:
            prefix = "(no-file)"
        print(f"{prefix} > ", end="", flush=True)

    def _handle_command(self, line: str) -> bool:
        tokens = parse_arguments(line)
        if not tokens:
            return True
        verb = tokens[0].lower()
        if verb == "help":
            print_help()
        elif verb == "editor-list":
            self._editor_list()
        elif verb == "init":
            with_log = len(tokens) > 2 and tokens[2].lower() == "with-log"
            self._workspace.init(resolve(tokens, 1), with_log=with_log)
        elif verb == "load":
            self._workspace.load(resolve(tokens, 1))
        elif verb == "close":
            target = resolve(tokens, 1) if len(tokens) > 1 else None
            self._close_file(target)
        elif verb == "edit":
            self._workspace.set_current(resolve(tokens, 1))
        elif verb == "append":
            command = AppendCommand(self._workspace.get_current_editor(), require(tokens, 1))
            self._execute_editor_command(command)
        elif verb == "insert":
            line, col, consumed = parse_position(tokens, 1)
            command = InsertCommand(
                self._workspace.get_current_editor(),
                line,
                col,
                require(tokens, 1 + consumed),
            )
            self._execute_editor_command(command)
        elif verb == "delete":
            line, col, consumed = parse_position(tokens, 1)
            length = parse_int(tokens, 1 + consumed)
            command = DeleteCommand(
                self._workspace.get_current_editor(),
                line,
                col,
                length,
            )
            self._execute_editor_command(command)
        elif verb == "replace":
            line, col, consumed = parse_position(tokens, 1)
            length = parse_int(tokens, 1 + consumed)
            text = require(tokens, 2 + consumed)
            command = ReplaceCommand(
                self._workspace.get_current_editor(),
                line,
                col,
                length,
                text,
            )
            self._execute_editor_command(command)
        elif verb == "show":
            self._show_content(tokens)
        elif verb == "save":
            if len(tokens) == 1:
                self._workspace.save_current()
                print("已保存当前文件。")
            else:
                arg = tokens[1].lower()
                if arg == "all":
                    self._workspace.save_all()
                    print("已保存所有文件。")
                else:
                    target = resolve(tokens, 1)
                    self._workspace.save_file(target)
                    print(f"已保存到: {target}")
        elif verb == "undo":
            self._workspace.undo()
            print("已撤销。")
        elif verb == "redo":
            self._workspace.redo()
            print("已重做。")
        elif verb == "dir-tree":
            target = resolve(tokens, 1) if len(tokens) > 1 else None
            print(self._workspace.dir_tree(target))
        elif verb == "log-on":
            self._toggle_logging(tokens, True)
        elif verb == "log-off":
            self._toggle_logging(tokens, False)
        elif verb == "log-show":
            self._log_show(tokens)
        elif verb == "exit":
            self._workspace.exit()
            print("再见！")
            return False
        else:
            print(f"未知指令: {verb}，输入 help 查看支持的命令。")
        return True

    def _execute_editor_command(self, command) -> None:
        self._workspace.execute_edit(command)
        print(f"命令执行完毕: {command.__class__.__name__}")

    def _show_content(self, tokens: List[str]) -> None:
        editor = self._workspace.get_current_editor()
        if len(tokens) == 1:
            print(editor.show())
            return
        if len(tokens) == 2:
            start, end = parse_range_token(tokens[1])
        else:
            start = parse_int(tokens, 1)
            end = parse_int(tokens, 2)
        print(editor.show_range(start, end))

    def _editor_list(self) -> None:
        sessions = self._workspace.describe_sessions()
        if not sessions:
            print("当前没有打开的文件。")
            return
        for session in sessions:
            marker = "*" if session.is_current else " "
            suffix = " [modified]" if session.modified else ""
            print(f"{marker} {session.file}{suffix}")

    def _close_file(self, file_path: Path | None) -> None:
        target = file_path or self._workspace.get_current_file()
        if self._workspace.is_file_modified(target):
            answer = input("文件已修改，是否保存? (y/n) ").strip().lower()
            if answer.startswith("y"):
                self._workspace.save_file(target)
        self._workspace.close(target)
        print(f"已关闭: {target}")

    def _toggle_logging(self, tokens: List[str], enabled: bool) -> None:
        file_path = resolve(tokens, 1) if len(tokens) > 1 else self._workspace.get_current_file()
        # ensure file exists in workspace
        self._workspace.is_file_modified(file_path)
        self._workspace.enable_file_logging(file_path, enabled)
        state = "已启用" if enabled else "已关闭"
        print(f"{state}日志: {file_path}")

    def _log_show(self, tokens: List[str]) -> None:
        file_path = resolve(tokens, 1) if len(tokens) > 1 else self._workspace.get_current_file()
        content = self._workspace.show_log(file_path)
        print(content if content else "(日志为空)")


def parse_arguments(line: str) -> List[str]:
    return shlex.split(line)


def require(tokens: List[str], index: int) -> str:
    if index >= len(tokens):
        raise ValueError(f"缺少参数，位置: {index}")
    return tokens[index]


def parse_int(tokens: List[str], index: int) -> int:
    return int(require(tokens, index))


def parse_position(tokens: List[str], start: int) -> tuple[int, int, int]:
    token = require(tokens, start)
    if ":" in token:
        left, right = token.split(":", 1)
        return int(left), int(right), 1
    return int(token), parse_int(tokens, start + 1), 2


def parse_range_token(token: str) -> tuple[int, int]:
    if ":" not in token:
        value = int(token)
        return value, value
    left, right = token.split(":", 1)
    return int(left), int(right)


def resolve(tokens: List[str], index: int) -> Path:
    return normalize_path(require(tokens, index))


def normalize_path(path_arg: str | None) -> Path:
    if not path_arg:
        return Path().resolve()
    path = Path(path_arg)
    resolved = path if path.is_absolute() else (Path().resolve() / path)
    return resolved.resolve()


def print_help() -> None:
    print(
        """可用命令:
  help                              显示帮助
  init <file> [with-log]            初始化新文件
  load <file>                       加载已有文件
  save [file|all]                   保存当前/指定/全部文件
  close [file]                      关闭文件，必要时提示保存
  edit <file>                       切换当前文件
  editor-list                       列出打开的文件
  append "text"                     追加文本
  insert <line:col> "text"          在指定位置插入
  delete <line:col> <len>           删除指定长度
  replace <line:col> <len> "text"   替换文本
  show [start:end]                  查看内容
  undo | redo                       撤销 / 重做
  dir-tree [path]                   打印目录树
  log-on [file]                     启用日志
  log-off [file]                    关闭日志
  log-show [file]                   查看日志
  exit                              保存状态并退出"""
    )


def main() -> None:
    root = Path.cwd()
    print(f"DesignPatternLab REPL 已启动，工作目录: {root}")
    try:
        workspace = Workspace(root)
        workspace.attach(Logger(root))
    except OSError as exc:
        raise WorkspaceError(f"初始化 Workspace 失败: {exc}") from exc
    app = Application(workspace)
    app.run()


if __name__ == "__main__":
    main()

