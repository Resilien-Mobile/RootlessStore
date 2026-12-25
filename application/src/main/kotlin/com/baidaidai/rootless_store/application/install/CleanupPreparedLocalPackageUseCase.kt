package com.baidaidai.rootless_store.application.install

import com.baidaidai.rootless_store.data.plugin.preparation.LocalPackagePreparation
import javax.inject.Inject

/**
 * 在安装结束或用户取消时，清理本地包准备阶段使用的缓存目录。
 *
 * @lastModified 2026-12-25
 */
class CleanupPreparedLocalPackageUseCase @Inject constructor(
    private val localPackagePreparation: LocalPackagePreparation
) {

    suspend operator fun invoke(
    ){

        localPackagePreparation.cleanupPackageDirectory()

    }

}
