package com.manicpanic82.survivor.domain

/**
 * Typed result wrapper for domain operations.
 * Propagates DomainError instead of throwing exceptions.
 */
sealed class AppResult<out T> {
    data class Success<out T>(val data: T) : AppResult<T>()
    data class Failure(val error: DomainError) : AppResult<Nothing>()

    inline fun <R> map(transform: (T) -> R): AppResult<R> = when (this) {
        is Success -> Success(transform(data))
        is Failure -> this
    }

    inline fun onSuccess(action: (T) -> Unit): AppResult<T> {
        if (this is Success) action(data)
        return this
    }

    inline fun onFailure(action: (DomainError) -> Unit): AppResult<T> {
        if (this is Failure) action(error)
        return this
    }
}

/**
 * Domain errors that can occur during offline-first operations.
 * These are pure Kotlin objects with no Android dependencies.
 */
sealed class DomainError(val message: String) {
    /**
     * The requested resource or capability requires network connectivity
     * that is unavailable. The user should be informed that this feature
     * cannot work offline.
     */
    object OfflineUnavailable : DomainError("This feature requires connectivity and is unavailable offline")

    /**
     * Accuracy has been reduced due to missing GPS, stale data, or other factors.
     * The feature may still work but with reduced reliability.
     */
    object DegradedAccuracy : DomainError("Accuracy is reduced")

    /**
     * Input validation failed or the operation is not permitted.
     */
    object ValidationDenied : DomainError("Validation failed")

    /**
     * The operation requires explicit user confirmation before proceeding.
     */
    object ConfirmationRequired : DomainError("Confirmation required")

    /**
     * A downloaded resource (model pack, knowledge pack, map) is corrupted
     * or failed integrity verification.
     */
    object CorruptResource : DomainError("Resource is corrupted or invalid")

    /**
     * Storage is exhausted and the operation cannot proceed.
     */
    object StorageExhausted : DomainError("Storage exhausted")

    /**
     * The user cancelled the operation.
     */
    object CancelledByUser : DomainError("Cancelled by user")

    /**
     * No AI model is available (not installed, failed to load, or incompatible).
     */
    object NoModelAvailable : DomainError("No AI model available")

    /**
     * Required permission was denied by the user.
     */
    object PermissionDenied : DomainError("Permission denied")

    /**
     * The requested region's data pack is not installed.
     */
    object RegionNotInstalled : DomainError("Region data not installed")

    /**
     * The device does not support the requested capability.
     */
    object UnsupportedCapability : DomainError("Capability not supported on this device")
}
