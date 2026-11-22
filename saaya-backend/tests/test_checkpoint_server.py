import json
from unittest.mock import Mock

import pytest
from fastapi.testclient import TestClient

from ml import checkpoint_server as server


def test_gateway_authenticates_and_routes_only_checkpoint_alias():
    token = "synthetic-token-" + "0" * 24
    complete = Mock(return_value={"model": server.ALIAS})
    client = TestClient(server.create_app(token, complete))
    text = [{"role": "system", "content": "Fixture"}, {"role": "user", "content": "Synthetic note"}]
    body = {"model": server.ALIAS, "messages": text, "temperature": 1}
    auth = {"Authorization": f"Bearer {token}"}
    assert client.post(server.CHAT, json=body).status_code == 401
    assert client.post(server.CHAT, json=body, headers={"Authorization": "Bearer wrong"}).status_code == 401
    assert client.post(server.CHAT, json={**body, "model": "base"}, headers=auth).status_code == 422
    assert client.post("/invocations", json=body, headers=auth).status_code == 404
    assert not complete.called
    assert client.post(server.CHAT, json=body, headers=auth).json()["model"] == server.ALIAS
    complete.assert_called_once_with({
        "model": server.ALIAS, "messages": text, "temperature": 0, "max_tokens": 1024,
        "response_format": {"type": "json_object"}, "chat_template_kwargs": {"enable_thinking": False},
    })


def test_preflight_rejects_missing_and_public_revision(tmp_path):
    for env in ({}, {"SAAYA_TRAINING_BASE_ID": server.BASE,
                     "SAAYA_TRAINING_BASE_REVISION": server.PUBLIC_EXPERIMENT}):
        with pytest.raises(ValueError, match="immutable Together"):
            server.engine_args(env)
    with pytest.raises(ValueError, match="bearer token"):
        server.create_app("")


def test_preflight_validates_artifacts_and_binds_engine_to_loopback(tmp_path, monkeypatch):
    commit = "1" * 40
    base = tmp_path / commit
    base.mkdir()
    (base / "config.json").write_text(json.dumps({"architectures": ["Qwen3_5ForConditionalGeneration"]}))
    (base / "model.safetensors").write_bytes(b"synthetic fixture")
    adapter = tmp_path / "adapter"
    adapter.mkdir()
    for name in server.ADAPTER_HASHES:
        (adapter / name).write_bytes(b"synthetic fixture")
    monkeypatch.setattr(server, "ADAPTER_HASHES", {k: server.sha256(adapter / k) for k in server.ADAPTER_HASHES})
    env = {"SAAYA_TRAINING_BASE_ID": server.BASE, "SAAYA_TRAINING_BASE_REVISION": commit,
           "SAAYA_BASE_SNAPSHOT": str(base), "SAAYA_ADAPTER_DIR": str(adapter)}
    command = server.engine_args(env)
    assert command[command.index("--host") + 1] == "127.0.0.1"
    assert command[command.index("--max-lora-rank") + 1] == "64"
    assert command[command.index("--lora-modules") + 1] == f"saaya-adapter={adapter}"
    (adapter / "adapter_config.json").write_bytes(b"changed")
    with pytest.raises(ValueError, match="adapter hash"):
        server.engine_args(env)
