from pathlib import Path

from designpatternlab.logger import Logger


def test_writes_event_to_file_specific_log(tmp_path: Path):
    logger = Logger(tmp_path)
    file = tmp_path / "note.txt"
    file.write_text("", encoding="utf-8")
    logger.update(f'file="{file}" action=test')
    log_file = tmp_path / ".note.txt.log"
    assert log_file.exists()
    assert "action=test" in log_file.read_text(encoding="utf-8")


def test_falls_back_to_default_log(tmp_path: Path):
    logger = Logger(tmp_path)
    logger.update("action=workspace")
    log_file = tmp_path / ".workspace.log"
    assert log_file.exists()
    assert "action=workspace" in log_file.read_text(encoding="utf-8")

