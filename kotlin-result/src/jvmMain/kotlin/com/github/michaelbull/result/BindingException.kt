package com.github.michaelbull.result

public actual class BindingException : Exception(BINDING_EXCEPTION_MESSAGE) {
    override fun fillInStackTrace(): Throwable {
        return this
    }
}
