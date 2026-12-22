package com.baidaidai.rootless_store.data.process.shizuku

import android.content.Context
import android.os.SystemClock
import android.system.Os
import android.system.OsConstants
import androidx.annotation.Keep
import IProcProcessScanner
import IProcProcessScannerCallback
import com.baidaidai.rootless_store.data.process.shizuku.dto.ProcCmdlineDto
import com.baidaidai.rootless_store.data.process.shizuku.dto.ProcProcessDetailsDto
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

                val processCmdLine = cmdline.takeIf { processCommand ->

                    processCommand.isNotBlank()

                }

                if (cmdline.startsWith(prefix = "/")) {

                    ProcCmdlineDto(
                        pid = processId,
                        packageName = null,
                        processType = ProcessTypeDto.LinuxProcess,
                        processCmdLine = processCmdLine
                    )

                } else {

                    ProcCmdlineDto(
                        pid = processId,
                        packageName = null,
                        processType = ProcessTypeDto.Unknown,
                        processCmdLine = processCmdLine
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
     * 依次读取 /proc/<pid> 中的命令行、UID、父进程 PID 和启动时刻，
     * 根据 UID 查询用户名，并将启动时刻换算为运行时长和启动时间。
     *
     * 各项信息独立读取，某项读取失败时仅将对应字段保留为空。
     *
     * @param processPid 要查询的进程 PID。
     * @return 进程详情；进程目录不存在时返回 null。
     * @since 2026-12-06
     * @lastModified 2026-12-22
     */
    override fun findProcessDetails(
        processPid: Int
    ): ProcProcessDetailsDto? {

        // 操作 1：确认 /proc/<pid> 目录存在，进程已退出时直接返回。
        val processDirectory = File("/proc", processPid.toString())
        if (!processDirectory.isDirectory) {
            return null
        }

        // 操作 2：读取 cmdline，将参数之间的空字符替换为空格，得到完整命令行。
        val command = runCatching {

            File(processDirectory, "cmdline")
                .readText()
                .trimEnd(chars = charArrayOf('\u0000'))
                .replace(oldChar = '\u0000', newChar = ' ')
                .takeIf { processCommand -> processCommand.isNotBlank() }

        }.getOrNull()

        // 操作 3：读取 status 的 Uid 行，取第一个值作为进程所属用户的 UID。
        val userId = runCatching {

            File(processDirectory, "status")
                .useLines { statusLines ->

                    statusLines
                        .firstOrNull { statusLine -> statusLine.startsWith(prefix = "Uid:") }
                        ?.substringAfter(delimiter = ':')
                        ?.trim()
                        ?.split(regex = Regex("\\s+"))
                        ?.firstOrNull()
                        ?.toIntOrNull()

                }

        }.getOrNull()

        // 操作 4：调用 id -nu，将 UID 转换为用户名；查询失败时保留 UID。
        val userName = userId?.let { processUserId ->

            runCatching {

                val userNameProcess = ProcessBuilder(
                    "/system/bin/id",
                    "-nu",
                    processUserId.toString()
                )
                    .redirectErrorStream(true)
                    .start()
                val userNameOutput = userNameProcess.inputStream.bufferedReader().use { reader ->

                    reader.readText().trim()

                }
                if (userNameProcess.waitFor() == 0) {
                    userNameOutput.takeIf { name -> name.isNotBlank() }
                } else {
                    null
                }

            }.getOrNull()

        }

        // 操作 5：读取 stat 的第 4 项 PPID，获取父进程 PID。
        // 第 2 项进程名称可以包含空格和括号，最后一个右括号后从第 3 项开始，PPID 对应索引 1。
        val parentPid = runCatching {

            File(processDirectory, "stat")
                .readText()
                .substringAfterLast(delimiter = ')', missingDelimiterValue = "")
                .trim()
                .split(regex = Regex("\\s+"))
                .getOrNull(index = 1)
                ?.toIntOrNull()
                ?.takeIf { processParentPid -> processParentPid >= 0 }

        }.getOrNull()

        // 操作 6：单独读取 stat 的第 22 项 starttime，获取从开机到进程启动经过的时钟节拍数。
        // 同样跳过进程名称，从第 3 项开始计数后，starttime 对应索引 19。
        val processStartClockTicks = runCatching {

            File(processDirectory, "stat")
                .readText()
                .substringAfterLast(delimiter = ')', missingDelimiterValue = "")
                .trim()
                .split(regex = Regex("\\s+"))
                .getOrNull(index = 19)
                ?.toLongOrNull()

        }.getOrNull()

        // 操作 7：查询系统每秒的时钟节拍数，供启动时刻换算使用。
        val clockTicksPerSecond = runCatching {

            Os.sysconf(OsConstants._SC_CLK_TCK)

        }.getOrNull()?.takeIf { clockTicks -> clockTicks > 0 }

        // 操作 8：将启动时刻的节拍数换算为“开机后多少毫秒启动”。
        val processStartElapsedMillis = if (processStartClockTicks != null && clockTicksPerSecond != null) {
            processStartClockTicks * 1_000L / clockTicksPerSecond
        } else {
            null
        }

        // 操作 9：用当前开机时长减去进程启动时刻，得到运行时长。
        val elapsedRealtimeMillis = SystemClock.elapsedRealtime()
        val runningTimeMillis = processStartElapsedMillis
            ?.let { startElapsedMillis -> elapsedRealtimeMillis - startElapsedMillis }
            ?.takeIf { runningTime -> runningTime >= 0 }

        // 操作 10：用当前时间减去运行时长，得到可用于日期展示的启动时间戳。
        val startTimeMillis = runningTimeMillis?.let { runningTime ->

            System.currentTimeMillis() - runningTime

        }

        // 操作 11：组装当前进程详情 DTO；父进程只返回 PPID，供点击路由后按需查询。
        return ProcProcessDetailsDto(
            cmdLine = command,
            userName = userName,
            userId = userId,
            runningTimeMillis = runningTimeMillis,
            startTimeMillis = startTimeMillis,
            parentPid = parentPid
        )

    }

    /**
     * 读 /proc/[0-9]+/cmdline
     * 遍历映射，并缓存 procCmdlineByPid = (pid, cmdline)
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

                val processCmdLine = processInfo.processCmdLine
                val packageName = processCmdLine?.substringBefore(delimiter = ':')

                if (packageName != null && packageName in installedPackageNameSet) {

                    processInfo.copy(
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
