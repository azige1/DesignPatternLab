from __future__ import annotations

from typing import Protocol


class Observer(Protocol):
    def update(self, event: str) -> None:
        ...


class Subject(Protocol):
    def attach(self, observer: Observer) -> None:
        ...

    def detach(self, observer: Observer) -> None:
        ...

    def notify_observers(self, event: str) -> None:
        ...

