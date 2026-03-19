package com.zure.studyapp.data.mappers

import com.zure.studyapp.data.models.LoginResponseData
import com.zure.studyapp.domain.entities.LoginEntity

object LoginMapper {
    fun mapToEntity(responseData: LoginResponseData): LoginEntity {
        return LoginEntity(
            evaluatorId = responseData.eid
        )
    }
}
