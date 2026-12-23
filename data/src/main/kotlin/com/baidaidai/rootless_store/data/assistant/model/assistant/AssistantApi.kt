package com.baidaidai.rootless_store.data.assistant.model.assistant

import com.baidaidai.rootless_store.data.assistant.api.dto.AssistantDto
import com.baidaidai.rootless_store.domain.assistant.error.AssistantError
import com.github.michaelbull.result.Result

/**
 * 本地和远端推理共用的协程接口，由提供器根据当前配置选择具体实现。
 * 实现负责将阻塞推理切换到合适的工作线程，调用方通过协程等待结果。
 *
 * @lastModified 2026-12-23
 */
interface AssistantApi {

    /**
     * 不限制输出格式，返回模型的纯文本答复，供调试时使用。
     *
     * @param prompt 用户输入的推理请求。
     * @return 模型文本答复或推理错误。
     * @lastModified 2026-12-23
     */
    suspend fun resolveUnmaskedResponse(
        prompt: String
    ): Result<String, AssistantError>

    /**
     * 将用户描述转换为带有合法性标记的 Shell 命令。
     * 判定为 illegal 时丢弃命令内容。
     *
     * @param prompt 用户输入的命令生成请求。
     * @return 按约定格式解析的命令结果或推理错误。
     * @lastModified 2026-12-23
     */
    suspend fun resolveMaskedResponse(
        prompt: String
    ): Result<AssistantDto, AssistantError>

}
