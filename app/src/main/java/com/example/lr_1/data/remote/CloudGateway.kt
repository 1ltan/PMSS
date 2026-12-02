package com.example.lr_1.data.remote

import com.example.lr_1.domain.RemoteCommand

internal interface CloudGateway {
    suspend fun upload(id: Long, payload: SensorPayload)
    suspend fun readRemoteCommand(): RemoteCommand?
}

internal class RetrofitCloudGateway(
    private val api: CloudApi,
    private val uploadPath: String,
    private val commandPath: String,
) : CloudGateway {
    override suspend fun upload(id: Long, payload: SensorPayload) {
        val response = api.upload(uploadPath, payload)
        check(response.isSuccessful) { "HTTP ${response.code()} під час синхронізації" }
    }

    override suspend fun readRemoteCommand(): RemoteCommand = api.readCommand(commandPath).toDomainCommand()
}
