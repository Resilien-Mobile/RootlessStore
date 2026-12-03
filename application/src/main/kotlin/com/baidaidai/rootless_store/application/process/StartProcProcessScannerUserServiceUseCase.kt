package com.baidaidai.rootless_store.application.process

import com.baidaidai.rootless_store.domain.process.gateway.ProcProcessScannerUserServiceGateway
import javax.inject.Inject

/**
 * 请求启动并绑定 Shizuku 进程扫描 User Service。
 *
 * 返回成功表示绑定请求已发出，不代表服务已连接。
 *
 * @return 请求成功时返回 Unit，发生异常时返回失败结果。
 * @since 2026-12-03
 * @lastModified 2026-12-03
 */
class StartProcProcessScannerUserServiceUseCase @Inject constructor(
    private val procProcessScannerUserServiceGateway: ProcProcessScannerUserServiceGateway
) {

    operator fun invoke(): Result<Unit> = runCatching {

        procProcessScannerUserServiceGateway.startProcProcessScannerUserService()

    }

}
