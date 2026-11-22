"""Serve the verified SAAYA adapter through a bearer-authenticated HTTPS gateway."""
import argparse
import hashlib
import hmac
import json
import os
import re
from pathlib import Path

import requests
from fastapi import FastAPI, HTTPException, Request
from starlette.concurrency import run_in_threadpool

ALIAS = "saaya-adapter"
BASE = "togethercomputer/Qwen3.5-4B"
PUBLIC_EXPERIMENT = "851bf6e806efd8d0a36b00ddf55e13ccb7b8cd0a"
CHAT = "/v1/chat/completions"
ENGINE = "http://127.0.0.1:8001" + CHAT
ADAPTER_HASHES = {
    "adapter_config.json": "415923b70c82280df008828ca61d19267b532973e0d16e65856c86d8e3e9e0f9",
    "adapter_model.safetensors": "e53aae43c5a651a1758564f39282580570494746898e9e566d10efc93d358319",
}
LIMIT = 32000


def sha256(path):
    result = hashlib.sha256()
    with path.open("rb") as source:
        for chunk in iter(lambda: source.read(1024 * 1024), b""):
            result.update(chunk)
    return result.hexdigest()


def engine_args(env):
    revision = env.get("SAAYA_TRAINING_BASE_REVISION", "")
    if (env.get("SAAYA_TRAINING_BASE_ID") != BASE or
            not re.fullmatch(r"[0-9a-f]{40}", revision) or revision == PUBLIC_EXPERIMENT):
        raise ValueError("Supply an independently verified immutable Together training-base commit")
    base = Path(env["SAAYA_BASE_SNAPSHOT"]).resolve(strict=True)
    adapter = Path(env["SAAYA_ADAPTER_DIR"]).resolve(strict=True)
    if base.name != revision:
        raise ValueError("Snapshot directory must be named for the verified commit")
    config = json.loads((base / "config.json").read_bytes())
    if "Qwen3_5ForConditionalGeneration" not in config.get("architectures", []):
        raise ValueError("Unexpected base architecture")
    index = base / "model.safetensors.index.json"
    shards = set(json.loads(index.read_bytes())["weight_map"].values()) if index.exists() else {"model.safetensors"}
    if not shards or any(Path(name).name != name or not (base / name).is_file() or
                         not (base / name).stat().st_size for name in shards):
        raise ValueError("The local training base snapshot is missing weights")
    for name, expected in ADAPTER_HASHES.items():
        if sha256(adapter / name) != expected:
            raise ValueError(f"The recorded SAAYA adapter hash does not match {name}")
    return ["vllm", "serve", str(base), "--host", "127.0.0.1", "--port", "8001",
            "--enable-lora", "--max-lora-rank", "64", "--lora-modules", f"{ALIAS}={adapter}",
            "--max-model-len", "4096", "--generation-config", "vllm"]


def engine_completion(payload):
    try:
        with requests.Session() as session:
            session.trust_env = False
            with session.post(ENGINE, json=payload, timeout=(2, 30), stream=True,
                              allow_redirects=False) as response:
                if response.status_code in (429, 503):
                    raise HTTPException(response.status_code, "Inference engine is busy")
                if response.status_code != 200:
                    raise HTTPException(422 if response.status_code == 400 else 502, "Inference engine rejected the request")
                data = bytearray()
                for chunk in response.iter_content(4096):
                    if len(data) + len(chunk) > LIMIT:
                        raise ValueError("Response exceeds limit")
                    data.extend(chunk)
        result = json.loads(data)
        if result["model"] != ALIAS or not isinstance(result["choices"][0]["message"]["content"], str):
            raise ValueError("Unexpected model or malformed response")
        return result
    except requests.ConnectTimeout as exc:
        raise HTTPException(503, "Inference engine unavailable") from exc
    except (requests.Timeout, requests.ConnectionError) as exc:
        raise HTTPException(504, "Inference outcome unavailable") from exc
    except (requests.RequestException, ValueError, KeyError, TypeError, IndexError) as exc:
        raise HTTPException(502, "Invalid inference engine response") from exc


def create_app(token, complete=engine_completion):
    if len(token) < 32 or not token.isascii() or any(ch.isspace() for ch in token):
        raise ValueError("Configure a private bearer token of at least 32 characters")
    app = FastAPI(docs_url=None, redoc_url=None, openapi_url=None)

    @app.post(CHAT)
    async def chat(request: Request):
        supplied = request.headers.get("Authorization", "").encode("utf-8")
        if not hmac.compare_digest(supplied, ("Bearer " + token).encode()):
            raise HTTPException(401, "Authentication required")
        body = bytearray()
        async for chunk in request.stream():
            if len(body) + len(chunk) > LIMIT:
                raise HTTPException(413, "Inference input exceeds limit")
            body.extend(chunk)
        try:
            data = json.loads(body)
            messages = data["messages"]
            if (data["model"] != ALIAS or not isinstance(messages, list) or len(messages) != 2 or
                    any(message["role"] != role or not isinstance(message["content"], str)
                        for message, role in zip(messages, ("system", "user")))):
                raise ValueError("Invalid model or messages")
        except (ValueError, KeyError, TypeError):
            raise HTTPException(422, "Expected the SAAYA adapter alias and two text messages") from None
        # No user-controlled routing, tools, or sampling settings reach the engine.
        return await run_in_threadpool(complete, {
            "model": ALIAS, "messages": [{"role": m["role"], "content": m["content"]} for m in messages],
            "response_format": {"type": "json_object"}, "temperature": 0, "max_tokens": 1024,
            "chat_template_kwargs": {"enable_thinking": False},
        })

    return app


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("command", choices=("preflight", "engine", "gateway"))
    args = parser.parse_args()
    try:
        command = engine_args(os.environ)
        if args.command == "preflight":
            print("Pinned local snapshot and SAAYA adapter files verified.")
        elif args.command == "engine":
            os.execvpe(command[0], command, {
                k: v for k, v in os.environ.items() if k != "SAAYA_INFERENCE_TOKEN"
            } | {"HF_HUB_OFFLINE": "1", "VLLM_ALLOW_RUNTIME_LORA_UPDATING": "False"})
        else:
            import uvicorn

            uvicorn.run(create_app(os.environ["SAAYA_INFERENCE_TOKEN"]),
                        host=os.environ.get("SAAYA_HTTPS_BIND", "0.0.0.0"),
                        port=int(os.environ.get("SAAYA_HTTPS_PORT", "8443")),
                        ssl_certfile=os.environ["SAAYA_TLS_CERT"], ssl_keyfile=os.environ["SAAYA_TLS_KEY"],
                        access_log=False)
    except (ValueError, OSError, KeyError) as exc:
        parser.exit(1, f"Checkpoint server preflight failed ({type(exc).__name__}).\n")


if __name__ == "__main__":
    main()
