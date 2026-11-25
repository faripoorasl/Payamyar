package app.clearsms.domain.model

/** Outcome of running the categorization priority chain on a message. */
data class CategorizationResult(
    val category: Category,
    val subCategory: SubCategory? = null,
    val extracted: Map<String, String> = emptyMap(),
    /**
     * Rule extracts resolved to typed values (see [ExtractedValue]); keys
     * whose captures failed to parse as their declared/inferred type are
     * absent here but still present raw in [extracted].
     */
    val typed: Map<String, ExtractedValue> = emptyMap(),
    val matchedRuleId: String? = null,
    /**
     * Secondary pill membership (fa fork, fa.7): set when a MIXED body - a
     * real bill or transaction that ALSO carries a marketing block - must
     * surface under the Ads pill in addition to its primary [category].
     * Only [Category.PROMOTIONAL] today; null for every pure message.
     */
    val secondaryCategory: Category? = null,
)
