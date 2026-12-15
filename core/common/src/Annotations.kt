package kotlinx.datetime

/**
 * Marker for experimental `kotlinx-datetime` API entries that may be removed or arbitrarily changed in the future.
 *
 * It is not recommended to use API entries marked with this from libraries.
 * Whereas it is often possible to provide graceful migration for client code and ensure minimal source compatibility
 * breakage,
 * when a library depends on an API that gets changed or removed,
 * the only recourse may be to recompile the library and publish a new version.
 */
@MustBeDocumented
@Retention(value = AnnotationRetention.BINARY)
@Target(
    AnnotationTarget.CLASS,
    AnnotationTarget.ANNOTATION_CLASS,
    AnnotationTarget.PROPERTY,
    AnnotationTarget.FIELD,
    AnnotationTarget.LOCAL_VARIABLE,
    AnnotationTarget.VALUE_PARAMETER,
    AnnotationTarget.CONSTRUCTOR,
    AnnotationTarget.FUNCTION,
    AnnotationTarget.PROPERTY_GETTER,
    AnnotationTarget.PROPERTY_SETTER,
    AnnotationTarget.TYPEALIAS
)
@RequiresOptIn(
    level = RequiresOptIn.Level.WARNING,
    message = "This kotlinx-datetime API is experimental and may be removed or changed arbitrarily in the future."
)
public annotation class ExperimentalDateTimeApi

/**
 * Marker for [TimeZone]-related interfaces and open classes whose custom implementations may break in the future.
 *
 * Using an instance of a class or an interface marked with this annotation should be stable;
 * on the other hand, custom implementations of this class or interface may change their behavior or break entirely
 * with a newer version of `kotlinx-datetime`.
 *
 * The API for defining custom time zones or timezone databases may change significantly in response to user feedback,
 * making the current sets of methods to implement obsolete.
 */
@MustBeDocumented
@Retention(value = AnnotationRetention.BINARY)
@Target(AnnotationTarget.CLASS)
@RequiresOptIn(
    level = RequiresOptIn.Level.WARNING,
    message = "Inheriting from `TimeZone` or `TimeZoneDatabase` is experimental. " +
        "In the future, new methods may appear, or the requirements for the existing ones may become stronger."
)
public annotation class ExperimentalForInheritanceTimeZoneApi

/**
 * Marker for [TransitionHandler]-related API entries that may break in the future.
 *
 * Some parts of the [TransitionHandler] API relevant to very advanced usage scenarios
 * are not yet set in stone and may have to change.
 * Consider using predefined [TransitionHandler] constants such as [TransitionHandler.USE_OFFSET_BEFORE] instead,
 * as they do not require opting into this marker.
 */
@MustBeDocumented
@Retention(value = AnnotationRetention.BINARY)
@Target(
    AnnotationTarget.CLASS,
    AnnotationTarget.ANNOTATION_CLASS,
    AnnotationTarget.PROPERTY,
    AnnotationTarget.FIELD,
    AnnotationTarget.LOCAL_VARIABLE,
    AnnotationTarget.VALUE_PARAMETER,
    AnnotationTarget.CONSTRUCTOR,
    AnnotationTarget.FUNCTION,
    AnnotationTarget.PROPERTY_GETTER,
    AnnotationTarget.PROPERTY_SETTER,
    AnnotationTarget.TYPEALIAS
)
@RequiresOptIn(
    level = RequiresOptIn.Level.WARNING,
    message = "The specific API of transition handlers is experimental and may be removed " +
        "or changed arbitrarily in the future. " +
        "The name `TransitionHandler` and the built-in implementations are stable."
)
public annotation class ExperimentalTransitionHandlerApi
