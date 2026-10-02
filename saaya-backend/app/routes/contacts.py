from datetime import datetime, timezone
from typing import Annotated

from bson import ObjectId
from fastapi import APIRouter, Depends, HTTPException, Query, Response, status
from pymongo.collection import Collection

from app.database import get_contacts_collection
from app.auth import CurrentUser
from app.models.contact import (
    ContactCreate,
    ContactResponse,
    ContactsResponse,
    OwnerId,
    serialize_contact,
)


router = APIRouter(prefix="/contacts", tags=["Trusted Circle"])
ContactsCollection = Annotated[Collection, Depends(get_contacts_collection)]


@router.get("", response_model=ContactsResponse)
def get_contacts(
    ownerId: Annotated[OwnerId, Query()],
    collection: ContactsCollection,
    user: CurrentUser,
) -> ContactsResponse:
    owner_id = str(user["_id"])
    if ownerId != owner_id:
        raise HTTPException(403, "Cannot access another user's contacts")
    documents = collection.find({"ownerId": owner_id}).sort([("createdAt", 1), ("_id", 1)])
    return ContactsResponse(contacts=[serialize_contact(document) for document in documents])


@router.post("", response_model=ContactResponse, status_code=status.HTTP_201_CREATED)
def create_contact(contact: ContactCreate, collection: ContactsCollection, user: CurrentUser) -> ContactResponse:
    owner_id = str(user["_id"])
    if contact.ownerId != owner_id:
        raise HTTPException(403, "Cannot create another user's contacts")
    document = contact.model_dump()
    document["ownerId"] = owner_id
    document["createdAt"] = datetime.now(timezone.utc)
    result = collection.insert_one(document)
    document["_id"] = result.inserted_id
    return serialize_contact(document)


@router.delete("/{id}", status_code=status.HTTP_204_NO_CONTENT, response_class=Response)
def delete_contact(id: str, collection: ContactsCollection, user: CurrentUser) -> Response:
    if not ObjectId.is_valid(id):
        raise HTTPException(status_code=400, detail="Invalid contact ID")
    result = collection.delete_one({"_id": ObjectId(id), "ownerId": str(user["_id"])})
    if result.deleted_count == 0:
        raise HTTPException(status_code=404, detail="Contact not found")
    return Response(status_code=status.HTTP_204_NO_CONTENT)
