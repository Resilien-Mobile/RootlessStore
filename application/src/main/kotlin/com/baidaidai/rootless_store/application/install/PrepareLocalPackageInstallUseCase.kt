package com.baidaidai.rootless_store.application.install

import com.baidaidai.rootless_store.data.plugin.preparation.LocalPackagePreparation
import com.baidaidai.rootless_store.domain.install.model.PreparedLocalPackage
import com.baidaidai.rootless_store.domain.plugin.error.PluginError
import com.github.michaelbull.result.Result
import javax.inject.Inject

/**
 * 准备所选的安装包，返回可直接安装的文件和签名确认信息。
 *
 * @lastModified 2026-12-25
 */
class PrepareLocalPackageInstallUseCase @Inject constructor(
    private val localPackagePreparation: LocalPackagePreparation
) {

    /**
     * 将文件选择器返回的安装包交给本地包准备组件。
     *
     * @param packageUri 安装包 URI 的字符串表示。
     * @return 可安装的本地文件与签名确认信息，或准备错误。
     */
    suspend operator fun invoke(
        packageUri: String
    ): Result<PreparedLocalPackage, PluginError> {

        return localPackagePreparation.prepare(
            packageUri = packageUri
        )

    }

}
