package com.baidaidai.rootless_store.data.assistant.model.assistant

import com.baidaidai.rootless_store.data.assistant.api.dto.AssistantDto
import com.baidaidai.rootless_store.domain.assistant.error.AssistantError
import com.github.michaelbull.result.Result

/** 推理可能耗时，调用方应使用协程。 */
interface AssistantApi {

    /**
     * 不限制输出格式，返回模型的纯文本答复，供调试时使用。
     */
    suspend fun resolveUnmaskedResponse(
        prompt: String
    ): Result<String, AssistantError>

    /**
     * 将用户描述转换为带有合法性标记的 Shell 命令。
     * 远端结果无法解析时返回错误。
     * 判定为 illegal 时丢弃命令内容。
     */
    suspend fun resolveMaskedResponse(
        prompt: String
    ): Result<AssistantDto, AssistantError>

}
