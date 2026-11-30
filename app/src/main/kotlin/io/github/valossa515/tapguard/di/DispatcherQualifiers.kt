package io.github.valossa515.tapguard.di

import javax.inject.Qualifier

/** Marca o `Dispatchers.IO`: leituras que bloqueiam, como a do inventário de apps. */
@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class IoDispatcher

/** Marca o `Dispatchers.Default`: trabalho de CPU, como o laço de coletores e score da varredura. */
@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class DefaultDispatcher
