package com.neiro.aftertone.storage

import com.neiro.aftertone.model.LibraryStateDecodeException

internal enum class LibraryRecoveryStage(
    val code: String,
    val label: String,
) {
    CHECK_AUDIO_DIRECTORY("NM-RCV-01", "проверка папки приложения"),
    READ_JOURNAL("NM-RCV-02", "чтение журнала восстановления"),
    CLEAN_ORPHANED_ITEMS("NM-RCV-03", "очистка незавершённых остатков"),
    READ_LIBRARY_STATE("NM-RCV-04", "чтение сохранённой медиатеки"),
    VERIFY_RESTORED_COPY("NM-RCV-05", "проверка восстановленной копии"),
    CLEAN_PREVIOUS_GENERATION("NM-RCV-06", "очистка старой копии"),
    CLEAN_REPLACED_ASSETS("NM-RCV-07", "очистка заменённых файлов"),
    CLEAN_STAGING_COPY("NM-RCV-08", "очистка временной копии"),
    REMOVE_RECOVERY_JOURNAL("NM-RCV-09", "завершение журнала восстановления"),
    RESTORE_PREVIOUS_STATE("NM-RCV-10", "возврат предыдущего состояния"),
    RECONCILE_LIBRARY_STATE("NM-RCV-11", "сверка сохранённого состояния"),
    DECODE_LIBRARY_STATE("NM-RCV-12", "проверка структуры сохранённой медиатеки"),
    VALIDATE_LOCAL_TRACKS("NM-RCV-13", "проверка локальных аудиофайлов"),
    VALIDATE_COLLECTION_STATE("NM-RCV-14", "сверка плейлистов и избранного"),
    UNKNOWN("NM-RCV-XX", "неизвестный этап"),
}

internal data class LibraryRecoveryDiagnostic(
    val stage: LibraryRecoveryStage,
    val errorTypes: List<String>,
    val subcodeSuffix: String? = null,
) {
    fun phoneSummary(): String {
        val errors = errorTypes.takeIf { it.isNotEmpty() }?.joinToString(" → ")
            ?: "операция не завершилась"
        val code = if (stage == LibraryRecoveryStage.DECODE_LIBRARY_STATE && subcodeSuffix != null) {
            stage.code + subcodeSuffix
        } else {
            stage.code
        }
        return "Код для сообщения в чат: $code — ${stage.label} — $errors"
    }

    companion object {
        private val safeErrorTypes = setOf(
            "IOException",
            "FileNotFoundException",
            "EOFException",
            "FileSystemException",
            "SecurityException",
            "IllegalStateException",
            "IllegalArgumentException",
            "UnsupportedOperationException",
            "NullPointerException",
            "IndexOutOfBoundsException",
            "ClassCastException",
            "LibraryCollectionStateDecodeException",
            "CancellationException",
            "RuntimeException",
            "Exception",
        )

        fun from(stage: LibraryRecoveryStage, error: Throwable?): LibraryRecoveryDiagnostic {
            val types = mutableListOf<String>()
            val visited = mutableSetOf<Throwable>()
            var current = error
            var subcodeSuffix: String? = null
            while (current != null && types.size < MAX_ERROR_TYPES && visited.add(current)) {
                if (current is LibraryStateDecodeException) {
                    if (stage == LibraryRecoveryStage.DECODE_LIBRARY_STATE) {
                        subcodeSuffix = current.failure.diagnosticSuffix
                    }
                    types += "IllegalArgumentException"
                    current = current.cause
                    continue
                }
                val name = current.javaClass.simpleName
                types += name.takeIf { it in safeErrorTypes } ?: "OtherError"
                current = current.cause
            }
            return LibraryRecoveryDiagnostic(stage, types.toList(), subcodeSuffix)
        }

        private const val MAX_ERROR_TYPES = 3
    }
}
