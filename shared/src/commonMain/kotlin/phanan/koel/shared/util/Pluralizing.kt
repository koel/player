package phanan.koel.shared.util

fun pluralized(count: Int, singular: String): String = "$count ${if (count == 1) singular else "${singular}s"}"
