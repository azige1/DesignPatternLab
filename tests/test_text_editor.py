from pathlib import Path

from designpatternlab.editor import TextEditor
from designpatternlab.exceptions import TextEditorError


def test_append_and_show_all():
    editor = TextEditor()
    editor.append("Hello")
    editor.append("\nWorld")
    assert editor.is_modified()
    assert editor.show() == "Hello\nWorld"


def test_insert_with_line_column():
    editor = TextEditor()
    editor.append("Hello")
    editor.insert(1, 6, " World")
    assert editor.show() == "Hello World"


def test_delete_range():
    editor = TextEditor()
    editor.append("abcdef")
    editor.delete(1, 2, 3)
    assert editor.show() == "aef"


def test_replace_supports_multiline_insert():
    editor = TextEditor()
    editor.append("alpha beta")
    editor.replace(1, 7, 4, "gamma\ndelta")
    assert editor.show() == "alpha gamma\ndelta"


def test_show_range_returns_partial_content():
    editor = TextEditor()
    editor.append("line1\nline2\nline3")
    assert editor.show_range(2, 2) == "line2"


def test_invalid_range_throws_exception():
    editor = TextEditor()
    try:
        editor.show_range(2, 1)
        assert False, "expected exception"
    except TextEditorError:
        pass


def test_load_and_save_resets_modified(tmp_path: Path):
    editor = TextEditor()
    editor.append("abc")
    target = tmp_path / "doc.txt"
    editor.save(target)
    assert not editor.is_modified()
    assert target.read_text(encoding="utf-8") == "abc"
    editor.load(target)
    assert editor.show() == "abc"
    assert not editor.is_modified()

