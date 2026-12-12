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
     * 将扫描结果和 Gateway 整理的展示信息组合为领域模型。
     *
     * @since 2026-12-06
     * @lastModified 2026-12-12
     */
    fun ProcProcessDetailsDto.toProcessDetails(
        processInfo: ProcessInfo,
        displayName: String,
        userDisplayName: String
    ): ProcessDetails {

        return when (processInfo.processType) {

            ProcessType.AndroidPackage -> AndroidProcessDetails(
                pid = processInfo.pid,
                processCmdLine = processInfo.processCmdLine,
                packageName = processInfo.packageName,
                displayNameValue = displayName,
                userDisplayValue = userDisplayName,
                userName = userName,
                userId = userId,
                runningTimeMillis = runningTimeMillis,
                startTimeMillis = startTimeMillis
            )

            ProcessType.LinuxProcess, ProcessType.Unknown -> LinuxProcessDetails(
                pid = processInfo.pid,
                processCmdLine = processInfo.processCmdLine,
                displayNameValue = displayName,
                commandDisplayValue = cmdLine,
                userDisplayValue = userDisplayName,
                userName = userName,
                userId = userId,
                runningTimeMillis = runningTimeMillis,
                startTimeMillis = startTimeMillis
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
