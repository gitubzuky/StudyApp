package com.zure.studyapp.data.models

import kotlinx.serialization.Serializable

@Serializable
data class LoginResponseData(
    val eid: String
)
