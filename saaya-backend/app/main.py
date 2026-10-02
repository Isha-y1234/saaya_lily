from contextlib import asynccontextmanager

from fastapi import FastAPI, Request
from fastapi.middleware.cors import CORSMiddleware
from fastapi.responses import JSONResponse
from pymongo import MongoClient
from pymongo.errors import PyMongoError

from app.config import load_settings
from app.routes.contacts import router
from app.routes.users import router as users_router
from app.routes.incidents import router as incidents_router


@asynccontextmanager
async def lifespan(app: FastAPI):
    settings = load_settings()
    client = MongoClient(
        settings.mongodb_uri,
        connect=False,
        tz_aware=True,
        serverSelectionTimeoutMS=5000,
        connectTimeoutMS=5000,
        socketTimeoutMS=5000,
    )
    try:
        app.state.database = client[settings.mongodb_database]
        app.state.settings = settings
        app.state.database["users"].create_index("googleSub", unique=True)
        app.state.database["auth_sessions"].create_index("tokenHash", unique=True)
        app.state.database["auth_sessions"].create_index("expiresAt", expireAfterSeconds=0)
        app.state.database["incidents"].create_index(
            "ownerId", unique=True, partialFilterExpression={"status": "ACTIVE"}, name="one_active_incident_per_user"
        )
        app.state.database["incidents"].create_index([("ownerId", 1), ("createdAt", -1)])
        yield
    finally:
        client.close()


app = FastAPI(title="Saaya Trusted Circle", lifespan=lifespan)
app.add_middleware(
    CORSMiddleware,
    allow_origin_regex=r"http://(localhost|127\.0\.0\.1|10\.0\.2\.2)(:\d+)?",
    allow_credentials=False,
    allow_methods=["GET", "POST", "DELETE", "PATCH"],
    allow_headers=["Content-Type", "Authorization"],
)
app.include_router(router)
app.include_router(users_router)
app.include_router(incidents_router)


@app.exception_handler(PyMongoError)
async def database_error_handler(request: Request, error: PyMongoError) -> JSONResponse:
    # Never expose connection strings, database internals, or driver error messages.
    return JSONResponse(status_code=503, content={"detail": "Database temporarily unavailable"})


@app.get("/health", tags=["Health"])
def health(request: Request) -> dict[str, str]:
    request.app.state.database.command("ping")
    return {"status": "ok"}
