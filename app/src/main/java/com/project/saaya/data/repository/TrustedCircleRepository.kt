package com.project.saaya.data.repository

import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.project.saaya.data.model.TrustedContact
import com.project.saaya.data.remote.SaayaApiService
import retrofit2.HttpException
import retrofit2.Response

/** Maps the FastAPI JSON contract to the existing UI/domain model. */
interface TrustedContactJsonMapper {
    fun decodeContacts(payload: JsonElement): List<TrustedContact>
    fun encodeNewContact(contact: TrustedContact, ownerId: String): JsonElement
}

object FastApiTrustedContactJsonMapper : TrustedContactJsonMapper {
    override fun decodeContacts(payload: JsonElement): List<TrustedContact> {
        val contacts = payload.asJsonObject.get("contacts")
        require(contacts != null && contacts.isJsonArray) { "Invalid contacts response" }
        return contacts.asJsonArray.map { element ->
            val contact = element.asJsonObject
            TrustedContact(
                name = contact.requiredString("name"),
                relation = contact.requiredString("relation"),
                phone = contact.requiredString("phone"),
                initials = contact.requiredString("initials"),
                id = contact.requiredString("_id")
            )
        }
    }

    override fun encodeNewContact(contact: TrustedContact, ownerId: String): JsonElement =
        JsonObject().apply {
            addProperty("ownerId", ownerId)
            addProperty("name", contact.name)
            addProperty("relation", contact.relation)
            addProperty("phone", contact.phone)
            addProperty("initials", contact.initials)
        }

    private fun JsonObject.requiredString(field: String): String {
        val value = get(field)
        require(value != null && value.isJsonPrimitive && value.asJsonPrimitive.isString) {
            "Invalid contact field: $field"
        }
        return value.asString.also { require(it.isNotBlank()) { "Empty contact field: $field" } }
    }
}

class TrustedCircleRepository(
    private val api: SaayaApiService,
    private val mapper: TrustedContactJsonMapper,
    private val ownerId: String
) {
    init {
        require(ownerId.isNotBlank()) { "Owner ID must not be blank" }
    }

    suspend fun loadContacts(): List<TrustedContact> {
        val response = api.getContacts(ownerId)
        response.requireSuccess()
        val payload = response.body()
            ?: error("Contacts response has no JSON body")
        return mapper.decodeContacts(payload)
    }

    suspend fun addContact(contact: TrustedContact) {
        api.addContact(mapper.encodeNewContact(contact, ownerId)).requireSuccess()
    }

    /** Use the backend _id, never a name or phone number. */
    suspend fun deleteContact(id: String) {
        require(id.isNotBlank()) { "Contact ID must not be blank" }
        api.deleteContact(id).requireSuccess()
    }

    private fun Response<*>.requireSuccess() {
        if (!isSuccessful) throw HttpException(this)
    }
}
