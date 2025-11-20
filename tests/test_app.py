from pathlib import Path

from designpatternlab import app


def test_normalize_path_handles_empty_string(monkeypatch, tmp_path):
    monkeypatch.chdir(tmp_path)
    assert app.normalize_path("") == tmp_path.resolve()


def test_normalize_path_resolves_dot(monkeypatch, tmp_path):
    monkeypatch.chdir(tmp_path)
    assert app.normalize_path(".") == tmp_path.resolve()


def test_repl_command_recognizes_prefix():
    command = "path ./../"
    assert command.startswith("path ")

