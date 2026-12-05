package com.baidaidai.rootless_store.data.process.gateway

import IProcProcessScanner
import android.content.ComponentName
import android.content.ServiceConnection
import android.os.IBinder
import android.util.Log
import com.baidaidai.rootless_store.data.process.shizuku.ProcProcessScanner
import com.baidaidai.rootless_store.domain.process.gateway.ProcProcessScannerUserServiceGateway
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import rikka.shizuku.Shizuku
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.time.Duration.Companion.milliseconds

@Singleton
class ProcProcessScannerUserServiceGatewayImpl @Inject constructor(

) : ProcProcessScannerUserServiceGateway {

    private var procProcessScannerUserService: IProcProcessScanner? = null

    private val procProcessScannerConnectionObject = object : ServiceConnection {

        override fun onServiceConnected(
            name: ComponentName?,
            binder: IBinder?
        ) {

            procProcessScannerUserService = IProcProcessScanner.Stub.asInterface(binder)

        }

        override fun onServiceDisconnected(
            name: ComponentName?
        ) {

            procProcessScannerUserService = null

        }

    }

    /**
     * 请求绑定 Shizuku 进程扫描 User Service。
     *
     * 发起绑定不代表服务已经连接；连接结果由 ServiceConnection 更新。
     *
     * @since 2026-12-03
     * @lastModified 2026-12-03
     */
    override fun startProcProcessScannerUserService() {

        val args = Shizuku.UserServiceArgs(
            ComponentName(
                "com.baidaidai.rootless_store",
                ProcProcessScanner::class.java.name
            )
        )
            .processNameSuffix("proc_process_scanner")
            .tag("proc_process_scanner_service")
            .version(3)
            .daemon(true)

        Shizuku.bindUserService(args, procProcessScannerConnectionObject)
        Log.d(
            "ShizukuEndpointManager",
            "Start to bind ProcProcessScanner UserService"
        )

    }

    /**
     * 获取当前已连接的进程扫描 User Service。
     *
     * @return 已连接的 scanner；尚未连接或已断开时返回 null。
     * @since 2026-12-03
     * @lastModified 2026-12-03
     */
    fun findProcProcessScannerUserService(

    ): IProcProcessScanner? {

        return procProcessScannerUserService

    }

    /**
     * 每三秒观察进程扫描 User Service 是否已连接。
     *
     * @return 表示当前 scanner 引用是否存在的 Flow。
     * @since 2026-12-03
     * @lastModified 2026-12-03
     */
    override fun observeProcProcessScannerUserServiceAvailability(

    ): Flow<Boolean> = flow {

        while (true) {

            emit(
                value = procProcessScannerUserService != null
            )
            delay(3000.milliseconds)

        }

    }

}
