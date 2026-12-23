package com.baidaidai.rootless_store.data.assistant.api.assistant

import com.baidaidai.rootless_store.domain.assistant.model.AssistantJudgeStatus
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject

/** 根据命令合法性标记和 Shell 命令生成各远端 Responses 端口共用的输出约束。 */
internal fun createShellCommandResponseSchema(): JsonObject = buildJsonObject {

    put(
        key = "type",
        value = "object"
    )
    putJsonObject(key = "properties") {
        putJsonObject(key = "status") {
            put(
                key = "type",
                value = "string"
            )
            put(
                key = "enum",
                element = buildJsonArray {
                    AssistantJudgeStatus.entries.forEach { assistantJudgeStatus ->
                        add(
                            element = JsonPrimitive(value = assistantJudgeStatus.name)
                        )
                    }
                }
            )
        }
        putJsonObject(key = "shellCode") {
            putJsonArray(key = "type") {
                add(
                    element = JsonPrimitive(value = "string")
                )
                add(
                    element = JsonPrimitive(value = "null")
                )
            }
        }
    }
    putJsonArray(key = "required") {
        add(
            element = JsonPrimitive(value = "status")
        )
        add(
            element = JsonPrimitive(value = "shellCode")
        )
    }
    put(
        key = "additionalProperties",
        value = false
    )

}
