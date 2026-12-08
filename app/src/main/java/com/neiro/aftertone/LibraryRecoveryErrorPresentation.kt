package com.neiro.aftertone

internal data class LibraryRecoveryErrorPresentation(
    val statusMessage: String?,
    val buttonLabel: String,
    val actionEnabled: Boolean,
) {
    companion object {
        @JvmStatic
        fun create(isBusy: Boolean, statusMessage: String?): LibraryRecoveryErrorPresentation =
            LibraryRecoveryErrorPresentation(
                statusMessage = statusMessage.takeUnless { isBusy },
                buttonLabel = if (isBusy) "Проверяю восстановление…" else "Повторить восстановление",
                actionEnabled = !isBusy,
            )
    }
}
