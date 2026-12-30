/* SPDX-License-Identifier: MPL-2.0 */
package com.vankorno.vankornodb.core.dsl

import com.vankorno.vankornodb.core.data.Subquery

/** Constructs a standalone [Subquery] projection for the specified [columns] and optional query clauses.
 */
fun <W, O : OrderDsl<W, O>, X : ExtraDsl<W>> subquery(
                                                         columns: TableColumns<W, O, X, *>,
                                                         orderBy: O.()->Unit = columns.defaultOrder,
                                                           extra: X.()->Unit = {},
                                                           where: W.()->Unit = {},
): Subquery {
    val result = columns.table.query(
        columns = columns.selectors,
        orderBy = columns.orderWithFallback(orderBy),
        extra = columns.extraWithLimit(extra),
        where = where
    )
    return Subquery(result.query, result.args)
}
