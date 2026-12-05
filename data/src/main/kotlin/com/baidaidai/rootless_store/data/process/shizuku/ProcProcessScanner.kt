package com.baidaidai.rootless_store.data.process.shizuku

import android.content.Context
import androidx.annotation.Keep
import IProcProcessScanner
import IProcProcessScannerCallback
import com.baidaidai.rootless_store.data.process.shizuku.dto.ProcCmdlineDto
import com.baidaidai.rootless_store.data.process.shizuku.dto.ProcessTypeDto
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.io.File

class ProcProcessScanner @Keep constructor(
    private val context: Context
) : IProcProcessScanner.Stub() {

    // States
    // 原始(进程,pid)键值对
    @Volatile
    private var procCmdlineByPid: Map<Int, String> = emptyMap()

    // PackageName通常不会变动，为了最佳能效，不建议进行更新，而是通过cache缓存
    private var installedPackageNameCache: Set<String>? = null

    /**
     * 将 procCmdline给转成标准的List格式
     *
     * 并返回符合ProcCmdLineDto的数据
     *
     * 会进行初步判断Linux Process
     */
    internal val processList: List<ProcCmdlineDto>
        get() = procCmdlineByPid
            .toSortedMap()
            .map { (processId, cmdline) ->

                val processIdentity = cmdline.takeIf { processCommand ->

                    processCommand.isNotBlank()

                }

                if (cmdline.startsWith(prefix = "/")) {

                    ProcCmdlineDto(
                        pid = processId,
                        processName = cmdline,
                        packageName = null,
                        processType = ProcessTypeDto.LinuxProcess,
                        processIdentity = processIdentity
                    )

                } else {

                    ProcCmdlineDto(
                        pid = processId,
                        processName = cmdline,
                        packageName = null,
                        processType = ProcessTypeDto.Unknown,
                        processIdentity = processIdentity
                    )

                }

            }

    // Values
    private val packageManager = context.packageManager
    private val coroutineScope = CoroutineScope(
        context = SupervisorJob() + Dispatchers.IO
    )


    override fun scan(
        callback: IProcProcessScannerCallback
    ) {

        coroutineScope.launch {

            // 先更新 /proc 缓存，再解析进程类型。
            updateProcCmdlineCache()
            callback.onResult(
                resolveProcessList()
            )

        }

    }

    /**
     * 读 /proc/[0-9]+/cmdline
     * 遍历映射，并缓存 procCmdlineByPid = (pid,processName)
     */
    internal fun updateProcCmdlineCache() {

        // 每轮扫描构建完整快照，避免已退出进程继续留在上轮缓存中。
        val currentProcCmdlineByPid = HashMap<Int, String>()
        val processDirectories = File("/proc").listFiles().orEmpty()

        processDirectories.forEach { processDirectory ->

            val processId = processDirectory.name.toIntOrNull() ?: return@forEach
            val cmdlineFile = File(processDirectory, "cmdline")

            val cmdline = runCatching {
                cmdlineFile.readText()
                    .trimEnd(chars = charArrayOf('\u0000'))
                    .replace(oldChar = '\u0000', newChar = ' ')
            }.getOrNull() ?: return@forEach

            currentProcCmdlineByPid[processId] = cmdline
        }

        procCmdlineByPid = currentProcCmdlineByPid

    }

    internal fun listInstalledPackageNames(): List<String> =
        packageManager
            .getInstalledApplications(0)
            .map{ applicationInfo ->

                applicationInfo.packageName

            }

    /**
     * 第二步原始数据清洗
     *
     * 可预热packageNameSet，并进行Android Package的摘选
     *
     * @return 二次处理过的，区分过AndroidPackage和Unknow的List<ProcCmdlineDto>
     */
    internal fun resolveProcessList(
    ): List<ProcCmdlineDto> {

        // 副作用代码，需特别关心
        // 用于预热或拾取已安装的软件packageName
        val installedPackageNameSet = installedPackageNameCache
            ?: listInstalledPackageNames()
                .toHashSet()
                .also { installedPackageNameCache = it }

        // 将非 Linux 命令行与已安装包名匹配，生成最终进程分类。
        return processList.map { processInfo ->

            if (processInfo.processType == ProcessTypeDto.LinuxProcess) {

                processInfo

            } else {

                val processName = processInfo.processName
                val packageName = processName?.substringBefore(delimiter = ':')

                if (packageName != null && packageName in installedPackageNameSet) {

                    processInfo.copy(
                        processName = null,
                        packageName = packageName,
                        processType = ProcessTypeDto.AndroidPackage
                    )

                } else {

                    processInfo.copy(
                        processType = ProcessTypeDto.Unknown
                    )

                }

            }

        }

    }

}
