package com.baidaidai.rootless_store.domain.process.gateway

import kotlinx.coroutines.flow.Flow

interface ProcProcessScannerUserServiceGateway {

    fun startProcProcessScannerUserService()

    fun observeProcProcessScannerUserServiceAvailability(): Flow<Boolean>

}
