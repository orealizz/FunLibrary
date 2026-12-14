package su.funtime.library.validation.rule.impl

import su.funtime.library.validation.Validator

fun <C : Collection<*>> Validator<C>.notEmpty(message: String = "Коллекция не должна быть пустой") =
    check(message, "not_empty") { it.isNotEmpty() }

fun <C : Collection<*>> Validator<C>.size(min: Int, max: Int, message: String = "Ожидается от $min до $max элементов") {
    require(min >= 0 && max >= min) { "Некорректные границы размера" }
    check(message, "size") { it.size in min..max }
}

fun <C : Collection<*>> Validator<C>.unique(message: String = "Элементы не должны повторяться") =
    check(message, "unique") { it.toSet().size == it.size }

fun <E, C : Collection<E>> Validator<C>.each(block: Validator<E>.() -> Unit) {
    val nested = Validator<E>(block)
    rule { items, context ->
        items.forEachIndexed { index, item -> nested.validate(item, context.index(index)) }
    }
}
