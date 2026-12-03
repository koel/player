package phanan.koel.shared.util

private val webUrlPattern = Regex("""^https?://(?:[^/?#@\s]*@)?(\[[^\]\s]+]|[^/?#:@\s\[\]]+)(?::\d*)?(?:[/?#]\S*)?$""", RegexOption.IGNORE_CASE)

/** An http or https address with a host, as podcast feeds and radio streams need. */
val String.isWebUrl: Boolean
    get() = webUrlPattern.matches(trim())
