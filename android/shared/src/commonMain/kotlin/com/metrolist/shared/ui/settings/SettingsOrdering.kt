package com.metrolist.shared.ui.settings

/**
 * Applies [SettingsLayout] to a page's groups.
 *
 * The order of every section and of every row inside a section lives in the
 * layout table, in one place, so this helper holds no list of its own: a section
 * that collects the options fitting nowhere else closes the page, a row the
 * table does not name keeps its declaration position, and everything else
 * follows the table.
 */
internal fun List<SettingsGroupRegistration>.prioritized(page: SettingsPageId): List<SettingsGroupRegistration> {
    val sectionOrder = SettingsLayout.sectionOrder(page)
    return sortedWith(
        compareBy(
            { SettingsLayout.isTrailing(it.id) },
            { sectionOrder.indexOf(it.id).takeIf { index -> index >= 0 } ?: Int.MAX_VALUE },
        ),
    ).map { group ->
        val rowOrder = SettingsLayout.rowOrder(page, group.id)
        group.copy(
            items =
                group.items.sortedBy {
                    rowOrder.indexOf(it.id).takeIf { index -> index >= 0 } ?: Int.MAX_VALUE
                },
        )
    }
}
