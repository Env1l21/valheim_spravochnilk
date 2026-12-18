package com.example.valheim_tutorial.domain

/** Result of a form check: null error means the input is valid. */
data class ValidationResult(val error: String? = null) {
    val isValid get() = error == null
}

/** Input rules for the auth and note forms. */
object Validators {
    const val MIN_PASSWORD = 6
    const val MAX_TITLE = 80
    private val loginPattern = Regex("^[A-Za-z0-9_]{3,20}$")

    fun login(value: String): ValidationResult = when {
        value.isBlank() -> ValidationResult("Введите логин")
        !loginPattern.matches(value) -> ValidationResult("Логин: 3–20 символов, латиница, цифры или _")
        else -> ValidationResult()
    }

    fun password(value: String): ValidationResult = when {
        value.length < MIN_PASSWORD -> ValidationResult("Пароль должен быть не короче $MIN_PASSWORD символов")
        value.none { it.isDigit() } || value.none { it.isLetter() } ->
            ValidationResult("Пароль должен содержать буквы и цифры")
        else -> ValidationResult()
    }

    fun passwordsMatch(password: String, repeat: String): ValidationResult =
        if (password == repeat) ValidationResult() else ValidationResult("Пароли не совпадают")

    fun recoveryWord(value: String): ValidationResult =
        if (value.trim().length < 3) ValidationResult("Кодовое слово — минимум 3 символа") else ValidationResult()

    fun noteTitle(value: String): ValidationResult = when {
        value.isBlank() -> ValidationResult("Введите заголовок")
        value.length > MAX_TITLE -> ValidationResult("Заголовок длиннее $MAX_TITLE символов")
        else -> ValidationResult()
    }

    /** A reminder must be in the future; null means "no reminder" and is valid. */
    fun reminder(remindAt: Long?, now: Long): ValidationResult =
        if (remindAt != null && remindAt <= now) ValidationResult("Время напоминания уже прошло") else ValidationResult()
}
