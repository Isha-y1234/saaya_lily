package com.project.saaya.data.model

/** Backend ID is empty only for a new contact that has not been saved yet. */
data class TrustedContact(
    val name: String,
    val relation: String,
    val phone: String,
    val initials: String,
    val id: String = ""
)
