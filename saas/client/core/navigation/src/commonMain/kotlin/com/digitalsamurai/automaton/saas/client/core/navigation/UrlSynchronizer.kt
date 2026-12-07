package com.digitalsamurai.automaton.saas.client.core.navigation

/**
 * Обновляет отображаемый платформенный URL без изменения навигационного состояния.
 *
 * @param path относительный путь текущего back stack.
 */
expect fun updateUrl(path: String)
