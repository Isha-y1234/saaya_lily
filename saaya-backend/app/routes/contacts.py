from datetime import datetime, timezone
from typing import Annotated

from bson import ObjectId
from fastapi import APIRouter, Depends, HTTPException, Query, Response, status
from pymongo.collection import Collection

from app.database import get_contacts_collection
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
) -> ContactsResponse:
    documents = collection.find({"ownerId": ownerId}).sort([("createdAt", 1), ("_id", 1)])
    return ContactsResponse(contacts=[serialize_contact(document) for document in documents])


@router.post("", response_model=ContactResponse, status_code=status.HTTP_201_CREATED)
def create_contact(contact: ContactCreate, collection: ContactsCollection) -> ContactResponse:
    document = contact.model_dump()
    document["createdAt"] = datetime.now(timezone.utc)
    result = collection.insert_one(document)
    document["_id"] = result.inserted_id
    return serialize_contact(document)


@router.delete("/{id}", status_code=status.HTTP_204_NO_CONTENT, response_class=Response)
def delete_contact(id: str, collection: ContactsCollection) -> Response:
    if not ObjectId.is_valid(id):
        raise HTTPException(status_code=400, detail="Invalid contact ID")
    result = collection.delete_one({"_id": ObjectId(id)})
    if result.deleted_count == 0:
        raise HTTPException(status_code=404, detail="Contact not found")
    return Response(status_code=status.HTTP_204_NO_CONTENT)
