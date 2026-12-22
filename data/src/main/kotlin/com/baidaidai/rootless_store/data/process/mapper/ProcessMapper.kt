package com.baidaidai.rootless_store.data.process.mapper

import com.baidaidai.rootless_store.data.process.shizuku.dto.ProcCmdlineDto
import com.baidaidai.rootless_store.data.process.shizuku.dto.ProcProcessDetailsDto
import com.baidaidai.rootless_store.data.process.shizuku.dto.ProcessTypeDto
import com.baidaidai.rootless_store.domain.process.model.AndroidProcessDetails
import com.baidaidai.rootless_store.domain.process.model.LinuxProcessDetails
import com.baidaidai.rootless_store.domain.process.model.ProcessInfo
import com.baidaidai.rootless_store.domain.process.model.ProcessDetails
import com.baidaidai.rootless_store.domain.process.model.ProcessType

object ProcessMapper {

    /**
     * 将当前 PID 的查询结果和展示信息组合为详情模型，父进程只保留有效 PID。
     *
     * @param processPid 本次查询的进程 PID。
     * @param processType 根据当前命令行和应用信息识别的进程类型。
     * @param packageName 当前进程所属应用包名；未识别到应用时为 null。
     * @param displayName 进程展示名称。
     * @param userDisplayName 用户名和 UID 的展示文本。
     * @return 供详情页展示及操作使用的当前进程信息。
     * @since 2026-12-06
     * @lastModified 2026-12-22
     */
    fun ProcProcessDetailsDto.toProcessDetails(
        processPid: Int,
        processType: ProcessType,
        packageName: String?,
        displayName: String,
        userDisplayName: String
    ): ProcessDetails {

        // 操作 1：保留有效 PPID，过滤无父进程及指向当前进程的值。
        val processParentPid = parentPid?.takeIf { pid -> pid > 0 && pid != processPid }

        // 操作 2：按当前进程类型组装详情，命令行直接使用本次查询结果。
        return when (processType) {

            ProcessType.AndroidPackage -> AndroidProcessDetails(
                pid = processPid,
                processCmdLine = cmdLine,
                packageName = packageName,
                displayNameValue = displayName,
                userDisplayValue = userDisplayName,
                userName = userName,
                userId = userId,
                runningTimeMillis = runningTimeMillis,
                startTimeMillis = startTimeMillis,
                parentPid = processParentPid
            )

            ProcessType.LinuxProcess, ProcessType.Unknown -> LinuxProcessDetails(
                pid = processPid,
                processCmdLine = cmdLine,
                displayNameValue = displayName,
                commandDisplayValue = cmdLine,
                userDisplayValue = userDisplayName,
                userName = userName,
                userId = userId,
                runningTimeMillis = runningTimeMillis,
                startTimeMillis = startTimeMillis,
                parentPid = processParentPid,
                processType = processType
            )

        }

    }

    fun ProcCmdlineDto.toProcessInfo(): ProcessInfo {

        val processType = when (processType) {

            ProcessTypeDto.LinuxProcess -> ProcessType.LinuxProcess
            ProcessTypeDto.AndroidPackage -> ProcessType.AndroidPackage
            ProcessTypeDto.Unknown -> ProcessType.Unknown

        }

        return ProcessInfo(
            pid = pid,
            packageName = packageName,
            processType = processType,
            processCmdLine = processCmdLine
        )

    }

}
