package dev.kingssack.volt.annotations

/**
 * Annotation to mark a method as an AI tool.
 *
 * @property name of the action
 * @property description of the action
 */
@Target(AnnotationTarget.FUNCTION)
@Retention(AnnotationRetention.RUNTIME)
annotation class AITool(
    val name: String = "",
    val description: String = "",
)
