import logging
from datetime import datetime, timedelta, timezone

import firebase_admin
from bson import ObjectId
from firebase_admin import credentials, messaging
from firebase_admin.exceptions import InvalidArgumentError


logger = logging.getLogger(__name__)
FIREBASE_PROJECT_ID = "saaya-1d484"


def initialize_fcm(settings):
    if not settings.firebase_service_account_file:
        logger.warning("FCM is disabled: FIREBASE_SERVICE_ACCOUNT_FILE is not configured")
        return None
    try:
        try:
            return firebase_admin.get_app("saaya-fcm")
        except ValueError:
            credential = credentials.Certificate(settings.firebase_service_account_file)
            if credential.project_id != FIREBASE_PROJECT_ID:
                logger.warning("FCM initialization failed: credential project does not match the Android Firebase project")
                return None
            app = firebase_admin.initialize_app(credential,
                                                 {"httpTimeout": 10}, name="saaya-fcm")
            logger.info("FCM initialized; remote authorization and delivery remain unverified")
            return app
    except FileNotFoundError:
        logger.warning("FCM initialization failed: credential file not found")
        return None
    except PermissionError:
        logger.warning("FCM initialization failed: credential file is not readable")
        return None
    except Exception:
        # Never log exception text, credential paths, private keys, or token values.
        logger.warning("FCM initialization failed; incident creation remains available")
        return None


def fcm_readiness(settings, firebase_app):
    """Initialization is local configuration evidence, never proof of FCM delivery."""
    status = ("disabled" if not settings.firebase_service_account_file
              else "initialization_failed" if firebase_app is None else "initialized")
    return {"status": status, "deliveryVerified": False}


def resolve_recipients(database, owner_id: str):
    recipients = {}
    now = datetime.now(timezone.utc)
    for contact in database["trusted_contacts"].find({"ownerId": owner_id}):
        link = database["notification_links"].find_one({"ownerId": owner_id, "contactId": contact["_id"]})
        if link is None or link["recipientId"] == owner_id:
            continue
        recipient = link["recipientId"]
        entry = recipients.setdefault(recipient, {"tokens": [], "contactIds": []})
        entry["contactIds"].append(contact["_id"])
        for device in database["device_tokens"].find({"userId": recipient, "notificationsEnabled": True}):
            if database["auth_sessions"].find_one({"tokenHash": device["sessionHash"], "userId": ObjectId(recipient),
                                                   "expiresAt": {"$gt": now}}) is None:
                continue
            if device["token"] not in entry["tokens"]:
                entry["tokens"].append(device["token"])
    return {user: entry for user, entry in recipients.items() if entry["tokens"]}


class SosNotifier:
    def __init__(self, firebase_app):
        self.firebase_app = firebase_app

    def send(self, database, incident):
        if self.firebase_app is None:
            return
        for recipient, entry in resolve_recipients(database, incident["ownerId"]).items():
            database["incident_notification_recipients"].find_one_and_update(
                {"incidentId": incident["_id"], "recipientId": recipient},
                {"$set": {"ownerId": incident["ownerId"], "contactIds": entry["contactIds"]}},
                upsert=True,
            )
            for offset in range(0, len(entry["tokens"]), 500):
                tokens = entry["tokens"][offset:offset + 500]
                # Data-only allows Android to reject old-account alerts even while backgrounded.
                message = messaging.MulticastMessage(tokens=tokens, data={
                    "type": "SOS", "incidentId": str(incident["_id"]), "recipientId": recipient,
                    "title": "Saaya SOS", "body": "A Trusted Circle contact needs help. Tap to view their incident.",
                }, android=messaging.AndroidConfig(priority="high", ttl=timedelta(minutes=10)))
                try:
                    result = messaging.send_each_for_multicast(message, app=self.firebase_app)
                except Exception:
                    logger.warning("An FCM batch failed; continuing with other recipients")
                    continue
                for token, delivery in zip(tokens, result.responses):
                    if isinstance(delivery.exception, messaging.UnregisteredError):
                        database["device_tokens"].delete_one({"token": token, "userId": recipient})
                    elif isinstance(delivery.exception, (messaging.SenderIdMismatchError, InvalidArgumentError)):
                        # Generated payload is bounded and known-valid; quarantine invalid/mismatched tokens.
                        database["device_tokens"].find_one_and_update(
                            {"token": token, "userId": recipient}, {"$set": {"notificationsEnabled": False}})
                    elif delivery.exception is not None:
                        logger.warning("An FCM delivery failed; incident remains active")


def notify_sos_safely(database, incident, notifier):
    try:
        notifier.send(database, incident)
    except Exception:
        logger.warning("SOS notification delivery failed; incident creation and calling are unaffected")
