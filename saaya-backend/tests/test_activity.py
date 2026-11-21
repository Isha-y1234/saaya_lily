import json
from datetime import datetime, timezone
from uuid import uuid4

import pytest

from app import analysis
from test_evidence import s3

BASE = "/activity/evidence"


def capture(kind="note", **changes):
    return {"kind": kind, "requestId": str(uuid4()), "capturedAt": "2026-11-22T12:00:00.123456Z",
            "details": "Private user statement", **changes}


def test_note_without_incident_owner_only_and_idempotent(client, database, sign_in):
    _, owner, _ = sign_in("activity-owner")
    _, stranger, _ = sign_in("activity-stranger")
    body = capture(latitude=25.0, longitude=76.0)
    assert client.post(BASE, json=body).status_code == 401
    response = client.post(BASE, headers=owner, json=body)
    assert response.status_code == 200, response.text
    assert response.headers["Cache-Control"] == "private, no-store"
    item = response.json()["item"]
    assert item["latitude"] == 25 and item["longitude"] == 76
    assert client.post(BASE, headers=owner, json=body).json()["item"] == item
    assert client.post(BASE, headers=owner, json={**body, "details": "different"}).status_code == 409
    assert client.get(BASE, headers=owner).json()["items"] == [item]
    assert client.get(BASE, headers=stranger).json()["items"] == []
    for operation in ("download", "archive", "complete", "analysis", "assets"):
        payload = {"consent": True} if operation == "analysis" else None
        if operation == "assets":
            payload = {"kind": "frame", "fileSize": 32, "sha256": "1" * 64, "offsetMs": 0, "consent": True}
        assert client.post(f"{BASE}/{item['id']}/{operation}", headers=stranger, json=payload).status_code == 404
    assert client.post(f"{BASE}/{item['id']}/archive", headers=owner).status_code == 200
    assert not client.get(BASE, headers=owner).json()["items"]
    assert not database["incidents"].documents and not database["evidence"].documents


@pytest.mark.parametrize("kind,mime,prefix", [
    ("photo", "image/jpeg", b"\xff\xd8\xff"),
    ("video", "video/mp4", b"0000ftyp0000"),
    ("audio", "audio/wav", b"RIFF0000WAVE"),
])
def test_media_retry_and_version_pinned_download(client, database, sign_in, s3, kind, mime, prefix):
    _, owner, _ = sign_in("activity-media")
    body = capture(kind, fileSize=46)
    grant = client.post(BASE, headers=owner, json=body).json()
    assert not grant["complete"] and grant["headers"]["Content-Type"] == mime
    eid = grant["evidenceId"]
    assert client.post(f"{BASE}/{eid}/complete", headers=owner).status_code == 409
    assert client.post(BASE, headers=owner, json=body).json()["evidenceId"] == eid
    s3.head = {"ContentLength": 46, "ContentType": mime, "VersionId": "fixture-version",
               "Metadata": {"evidence-id": eid}, "LastModified": datetime.now(timezone.utc)}
    s3.prefix = b"invalid"
    assert client.post(f"{BASE}/{eid}/complete", headers=owner).status_code == 409
    s3.prefix = prefix.ljust(32, b"0")
    saved = client.post(f"{BASE}/{eid}/complete", headers=owner)
    assert saved.status_code == 200, saved.text
    assert saved.json()["uploadedAt"] and "objectKey" not in saved.json()
    assert client.post(BASE, headers=owner, json=body).json()["complete"]
    assert client.post(f"{BASE}/{eid}/download", headers=owner).status_code == 200
    params = s3.calls[-1][1]["Params"]
    assert params["Bucket"] == "saaya-evidence" and params["VersionId"] == "fixture-version"
    assert params["Key"].startswith("evidence/activity/")
    assert len(database["activity_evidence"].documents) == 1


def test_note_analysis_reuses_cloudflare_report_without_incident(client, sign_in, monkeypatch):
    _, owner, _ = sign_in("activity-analysis")
    item = client.post(BASE, headers=owner, json=capture()).json()["item"]
    path = f"{BASE}/{item['id']}/analysis"
    assert client.post(path, headers=owner, json={"consent": False}).status_code == 422
    expected = {"observations": [], "interpretations": [], "uncertainties": ["Only a user statement was supplied"],
                "evidenceReferences": [item["id"]], "confidence": "unverified"}
    monkeypatch.setattr(analysis, "cloud_configuration", lambda: None)

    def invoke(payload):
        assert payload["kind"] == "report" and payload["model"] == analysis.TEXT
        assert json.loads(payload["context"])["evidenceId"] == item["id"]
        return {"status": "ok", "result": expected}

    monkeypatch.setattr(analysis, "invoke", invoke)
    result = client.post(path, headers=owner, json={"consent": True}).json()["analysis"]
    assert result["state"] == "COMPLETE"
    assert result["report"] == expected


def test_activity_vision_checkpoint_is_independent_of_incident_jobs(client, database, sign_in, s3, monkeypatch):
    _, owner, _ = sign_in("activity-vision")
    grant = client.post(BASE, headers=owner, json=capture("photo", fileSize=32)).json()
    parent = f"{BASE}/{grant['evidenceId']}"
    s3.head = {"ContentLength": 32, "ContentType": "image/jpeg", "VersionId": "verified",
               "Metadata": {"evidence-id": grant["evidenceId"]}, "LastModified": datetime.now(timezone.utc)}
    assert client.post(parent + "/complete", headers=owner).status_code == 200
    body = {"kind": "frame", "fileSize": 32, "offsetMs": 0, "sha256": "1" * 64, "consent": True}
    asset = client.post(parent + "/assets", headers=owner, json=body).json()["assetId"]
    s3.head["Metadata"]["evidence-id"] = asset
    assert client.post(parent + f"/assets/{asset}/complete", headers=owner).status_code == 200
    monkeypatch.setattr(analysis, "cloud_configuration", lambda: None)
    calls = []

    def invoke(payload):
        calls.append(payload)
        return {"status": "ok", "result": {"observations": ["One frame"]}}

    monkeypatch.setattr(analysis, "invoke", invoke)
    run = {"assetIds": [asset], "consent": True}
    ready = client.post(parent + "/analysis", headers=owner, json=run).json()["analysis"]
    assert ready["state"] == "READY"
    assert ready["stages"][0]["sourceTimestamp"] == "2026-11-22T12:00:00.123000+00:00"
    waiting = client.post(parent + "/analysis", headers=owner, json=run).json()["analysis"]
    assert waiting["state"] == "COMPLETE"
    assert len(calls) == 2 and calls[0]["model"] == analysis.VISION and calls[0]["versionId"] == "verified"
    assert calls[1]["model"] == analysis.TEXT
    assert not database["analysis_jobs"].documents and not database["analysis_assets"].documents


def test_definite_failure_requires_explicit_retry(client, sign_in, monkeypatch):
    _, owner, _ = sign_in("activity-retry")
    item = client.post(BASE, headers=owner, json=capture()).json()["item"]
    path = f"{BASE}/{item['id']}/analysis"
    monkeypatch.setattr(analysis, "cloud_configuration", lambda: None)
    calls = []

    def invoke(payload):
        calls.append(payload)
        return {"status": "unavailable", "reason": "Fixture failure"}

    monkeypatch.setattr(analysis, "invoke", invoke)
    consent = {"consent": True}
    assert client.post(path, headers=owner, json=consent).json()["analysis"]["state"] == "FAILED"
    assert client.post(path, headers=owner, json=consent).json()["analysis"]["attempt"] == 0
    assert len(calls) == 1
    assert client.post(path, headers=owner, json={**consent, "retry": True}).json()["analysis"]["attempt"] == 1
    assert len(calls) == 2


def test_adaption_is_used_only_after_explicit_analysis_consent(client, sign_in, monkeypatch):
    from app import activity_adaption

    _, owner, _ = sign_in("activity-adaption")
    calls = []

    def interpret(context, identity):
        calls.append(json.loads(context))
        assert calls[-1]["evidenceId"] == identity
        return {"observations": [], "interpretations": [], "uncertainties": ["Only a user statement was supplied"],
                "evidenceReferences": [identity], "provider": "Adaption-trained SAAYA"}

    monkeypatch.setattr(activity_adaption, "interpret", interpret)
    item = client.post(BASE, headers=owner, json=capture()).json()["item"]
    assert not calls
    path = f"{BASE}/{item['id']}/analysis"
    assert client.post(path, headers=owner, json={"consent": False}).status_code == 422
    assert not calls
    report = client.post(path, headers=owner, json={"consent": True}).json()["analysis"]
    assert report["state"] == "COMPLETE" and report["report"]["provider"] == "Adaption-trained SAAYA"
    assert len(calls) == 1
