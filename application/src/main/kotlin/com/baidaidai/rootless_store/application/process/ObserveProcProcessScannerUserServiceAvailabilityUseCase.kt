package com.baidaidai.rootless_store.application.process

import com.baidaidai.rootless_store.domain.process.gateway.ProcProcessScannerUserServiceGateway
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

/**
 * 观察 Shizuku 进程扫描 User Service 的连接状态。
 *
 * @return 表示服务是否已连接的 Flow。
 * @since 2026-12-03
 * @lastModified 2026-12-03
 */
class ObserveProcProcessScannerUserServiceAvailabilityUseCase @Inject constructor(
    private val procProcessScannerUserServiceGateway: ProcProcessScannerUserServiceGateway
) {

    operator fun invoke(): Flow<Boolean> {

        return procProcessScannerUserServiceGateway.observeProcProcessScannerUserServiceAvailability()

    }

}
