package java.text

@JsFun("(s) => s.normalize('NFD')") private external fun nfd(s: String): String
object Normalizer { enum class Form { NFD }; fun normalize(s: String, f: Form): String = nfd(s) }
