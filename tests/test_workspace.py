from pathlib import Path

from designpatternlab.logger import Logger
from designpatternlab.workspace import Workspace


def test_load_edit_save_and_restore(tmp_path: Path):
    workspace = Workspace(tmp_path)
    workspace.attach(Logger(tmp_path))
    file_path = tmp_path / "doc.txt"
    workspace.init(file_path)
    workspace.append("Hello")
    workspace.save_current()
    workspace.exit()

    restored = Workspace(tmp_path)
    assert restored.get_open_files() == [file_path]


def test_switching_and_closing_editors(tmp_path: Path):
    workspace = Workspace(tmp_path)
    first = tmp_path / "a.txt"
    second = tmp_path / "b.txt"
    workspace.init(first)
    workspace.init(second)
    assert workspace.get_current_file() == second
    workspace.set_current(first)
    assert workspace.get_current_file() == first
    workspace.close(first)
    assert workspace.get_current_file() == second
    workspace.close(second)
    try:
        workspace.get_current_file()
        assert False, "应当抛出异常"
    except Exception:
        pass


def test_dir_tree_produces_listing(tmp_path: Path):
    nested = tmp_path / "nested"
    nested.mkdir(parents=True)
    (nested / "file.txt").write_text("", encoding="utf-8")
    workspace = Workspace(tmp_path)
    tree = workspace.dir_tree()
    assert "nested" in tree
    assert "file.txt" in tree


def test_init_with_log_creates_directive_and_log(tmp_path: Path):
    workspace = Workspace(tmp_path)
    workspace.attach(Logger(tmp_path))
    file_path = tmp_path / "log.txt"
    workspace.init(file_path, with_log=True)
    workspace.append("data")
    workspace.save_current()
    log_file = tmp_path / ".log.txt.log"
    assert log_file.exists()
    assert "# log" in file_path.read_text(encoding="utf-8")
    assert "action=save" in log_file.read_text(encoding="utf-8")


def test_log_on_off_and_show(tmp_path: Path):
    workspace = Workspace(tmp_path)
    workspace.attach(Logger(tmp_path))
    target = tmp_path / "doc.txt"
    workspace.init(target)
    workspace.enable_file_logging(target, True)
    workspace.append("first")
    workspace.save_current()
    log_text = workspace.show_log(target)
    assert "action=save" in log_text
    workspace.enable_file_logging(target, False)
    workspace.append("second")
    workspace.save_current()
    refreshed = workspace.show_log(target)
    assert "second" not in refreshed


def test_save_all_persists_every_editor(tmp_path: Path):
    workspace = Workspace(tmp_path)
    first = tmp_path / "one.txt"
    second = tmp_path / "two.txt"
    workspace.init(first)
    workspace.append("1")
    workspace.init(second)
    workspace.append("2")
    workspace.save_all()
    assert first.read_text(encoding="utf-8") == "1"
    assert second.read_text(encoding="utf-8") == "2"


def test_describe_sessions_reports_status(tmp_path: Path):
    workspace = Workspace(tmp_path)
    file_path = tmp_path / "doc.txt"
    workspace.init(file_path)
    workspace.append("changed")
    info = workspace.describe_sessions()
    assert len(info) == 1
    assert info[0].file == file_path
    assert info[0].modified is True
    assert info[0].is_current is True

