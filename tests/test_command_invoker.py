from designpatternlab.command_invoker import CommandInvoker
from designpatternlab.commands import AppendCommand, DeleteCommand, InsertCommand, ReplaceCommand
from designpatternlab.editor import TextEditor
from designpatternlab.exceptions import TextEditorError


def test_append_undo_redo_cycle():
    editor = TextEditor()
    invoker = CommandInvoker()
    invoker.execute(AppendCommand(editor, "Hello"))
    assert editor.show() == "Hello"
    invoker.undo()
    assert editor.show() == ""
    invoker.redo()
    assert editor.show() == "Hello"


def test_insert_and_delete_commands_restore_state():
    editor = TextEditor()
    invoker = CommandInvoker()
    invoker.execute(AppendCommand(editor, "abcdef"))
    invoker.execute(InsertCommand(editor, 1, 4, "_"))
    assert editor.show() == "abc_def"
    invoker.execute(DeleteCommand(editor, 1, 4, 1))
    assert editor.show() == "abcdef"
    invoker.undo()
    assert editor.show() == "abc_def"


def test_redo_stack_cleared_after_new_command():
    editor = TextEditor()
    invoker = CommandInvoker()
    invoker.execute(AppendCommand(editor, "foo"))
    invoker.undo()
    invoker.execute(AppendCommand(editor, "bar"))
    assert not invoker.can_redo()
    assert editor.show() == "bar"


def test_replace_command_supports_undo():
    editor = TextEditor()
    invoker = CommandInvoker()
    invoker.execute(AppendCommand(editor, "alpha beta"))
    invoker.execute(ReplaceCommand(editor, 1, 7, 4, "gamma\ndelta"))
    assert editor.show() == "alpha gamma\ndelta"
    invoker.undo()
    assert editor.show() == "alpha beta"


def test_invalid_undo_redo_throws():
    invoker = CommandInvoker()
    try:
        invoker.undo()
        assert False, "应当抛出异常"
    except TextEditorError:
        pass
    try:
        invoker.redo()
        assert False, "应当抛出异常"
    except TextEditorError:
        pass

