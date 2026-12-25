package com.baidaidai.rootless_store.core.util

import com.github.michaelbull.result.Result

/**
 * 对成功或失败的结果执行一次清理，并返回原结果。
 *
 * @param action 处理结果前要执行的清理操作。
 * @return 当前结果。
 * @since 2026-12-25
 * @lastModified 2026-12-25
 */
inline fun <T> kotlin.Result<T>.onFinally(
    action: () -> Unit
): kotlin.Result<T> = also { action() }

/**
 * 对带有错误类型的成功或失败结果执行一次清理，并返回原结果。
 *
 * @param action 处理结果前要执行的清理操作。
 * @return 当前结果。
 * @since 2026-12-25
 * @lastModified 2026-12-25
 */
inline fun <V, E> Result<V, E>.onFinally(
    action: () -> Unit
): Result<V, E> = also { action() }
