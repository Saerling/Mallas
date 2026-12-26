package java.lang.ref

class WeakReference<T : Any>(private val v: T) { fun get(): T? = v }
