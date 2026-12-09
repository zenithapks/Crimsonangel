package tachiyomi.core.common.util.lang

import kotlinx.coroutines.suspendCancellableCoroutine
import rx.Observable
import rx.Subscriber
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

suspend fun <T> Observable<T>.awaitSingle(): T {
    return suspendCancellableCoroutine { continuation ->
        val subscription = single().subscribe(object : Subscriber<T>() {
            override fun onCompleted() {}
            override fun onError(e: Throwable) {
                if (!continuation.isCancelled) {
                    continuation.resumeWithException(e)
                }
            }
            override fun onNext(t: T) {
                if (!continuation.isCancelled) {
                    continuation.resume(t)
                }
            }
        })
        continuation.invokeOnCancellation {
            subscription.unsubscribe()
        }
    }
}
