package phanan.koel.shared.util

/** Last.fm wikis, biographies and episode descriptions: paragraphs and line breaks kept, markup and links dropped. */
val String.plainText: String
    get() = replace(Regex("<br\\s*/?>|</p>", RegexOption.IGNORE_CASE), "\n")
        .replace(Regex("<[^>]+>"), "")
        .replace("&quot;", "\"")
        .replace("&#39;", "'")
        .replace("&nbsp;", " ")
        .replace("&amp;", "&")
        .replace(Regex("\n{3,}"), "\n\n")
        .trim()
