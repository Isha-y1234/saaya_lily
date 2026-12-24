"""The explicitly isolated test launcher must never mask production service configuration."""
import importlib.util
from pathlib import Path

import pytest


@pytest.mark.parametrize("marker", ["RENDER", "RENDER_SERVICE_ID"])
def test_emulator_launcher_refuses_render_before_overriding_services(monkeypatch, marker):
    monkeypatch.setenv(marker, "test-render-marker")
    monkeypatch.setenv("MONGODB_URI", "mongodb://synthetic-existing-configuration")
    monkeypatch.setenv("LIVEKIT_API_KEY", "synthetic-existing-key")
    path = Path(__file__).resolve().parents[1] / "scripts" / "run_emulator_backend.py"
    spec = importlib.util.spec_from_file_location("emulator_launcher_test", path)
    module = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(module)
    with pytest.raises(RuntimeError, match="Emulator-only launcher"):
        module.main()
    import os
    assert os.environ["MONGODB_URI"] == "mongodb://synthetic-existing-configuration"
    assert os.environ["LIVEKIT_API_KEY"] == "synthetic-existing-key"
