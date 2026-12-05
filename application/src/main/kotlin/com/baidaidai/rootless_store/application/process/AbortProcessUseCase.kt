package com.baidaidai.rootless_store.application.process

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import com.baidaidai.rootless_store.application.R

import com.baidaidai.rootless_store.domain.process.error.ProcessError
import com.baidaidai.rootless_store.domain.process.gateway.ProcessGateway
import com.github.michaelbull.result.Err
import com.github.michaelbull.result.Ok
import com.github.michaelbull.result.Result
import com.github.michaelbull.result.getOrElse
import javax.inject.Inject

class AbortProcessUseCase @Inject constructor(
    @ApplicationContext private val context: Context,
    private val processGateway: ProcessGateway
) {

    suspend operator fun invoke(
        progressPid: Int
    ): Result<Unit, ProcessError> {

        val processKillResult = runCatching {
            processGateway.killProcessByShizuku(progressPid)
        }.getOrElse { throwable ->
            return Err(
                ProcessError(
                    errorMessage = context.getString(R.string.process_abort_shizuku_error_title),
                    errorCause = throwable.stackTraceToString(),
                    errorCompanion = context.getString(R.string.process_abort_shizuku_error_description)
                )
            )
        }

        val isProcessKilled = processKillResult
            .getOrElse { shizukuError ->
                return Err(
                    ProcessError(
                        errorMessage = context.getString(R.string.process_abort_shizuku_error_title),
                        errorCause = shizukuError.errorCause,
                        errorCompanion = shizukuError.errorCompanion
                    )
                )
            }

        return if (isProcessKilled) {
            Ok(Unit)
        }else{
            Err(
                ProcessError(
                    errorMessage = context.getString(R.string.process_abort_permission_denied_title),
                    errorCompanion = context.getString(R.string.process_abort_permission_denied_description)
                )
            )
        }

    }

}
