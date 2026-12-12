package com.baidaidai.rootless_store.data.process.mapper

import com.baidaidai.rootless_store.data.process.shizuku.dto.ProcCmdlineDto
import com.baidaidai.rootless_store.data.process.shizuku.dto.ProcProcessDetailsDto
import com.baidaidai.rootless_store.data.process.shizuku.dto.ProcessTypeDto
import com.baidaidai.rootless_store.domain.process.model.ProcessInfo
import com.baidaidai.rootless_store.domain.process.model.ProcessDetails
import com.baidaidai.rootless_store.domain.process.model.ProcessType

object ProcessMapper {

    /**
     * 将扫描结果和 Gateway 整理的展示信息组合为领域模型。
     *
     * @since 2026-12-06
     * @lastModified 2026-12-12
     */
    fun ProcProcessDetailsDto.toProcessDetails(
        processInfo: ProcessInfo,
        displayName: String,
        processDisplayName: String,
        userDisplayName: String
    ): ProcessDetails {

        return ProcessDetails(
            pid = processInfo.pid,
            processCmdLine = processInfo.processName,
            packageName = processInfo.packageName,
            processType = processInfo.processType,
            processIdentity = processInfo.processIdentity,
            displayValue = displayName,
            processDisplayValue = processDisplayName,
            userDisplayValue = userDisplayName,
            commandDisplayValue = command,
            userName = userName,
            userId = userId,
            runningTimeMillis = runningTimeMillis,
            startTimeMillis = startTimeMillis
        )

    }

    fun ProcCmdlineDto.toProcessInfo(): ProcessInfo {

        val processType = when (processType) {

            ProcessTypeDto.LinuxProcess -> ProcessType.LinuxProcess
            ProcessTypeDto.AndroidPackage -> ProcessType.AndroidPackage
            ProcessTypeDto.Unknown -> ProcessType.Unknown

        }

        return ProcessInfo(
            pid = pid,
            processName = processName,
            packageName = packageName,
            processType = processType,
            processIdentity = processIdentity
        )

    }

}
