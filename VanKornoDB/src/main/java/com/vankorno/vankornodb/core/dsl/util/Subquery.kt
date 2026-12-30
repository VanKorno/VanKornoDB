/* SPDX-License-Identifier: MPL-2.0 */
package com.vankorno.vankornodb.core.dsl.util

import com.vankorno.vankornodb.core.dsl.ExtraDsl
import com.vankorno.vankornodb.core.dsl.OrderDsl
import com.vankorno.vankornodb.core.dsl.TableColumns

class Subquery(                                             val query: String,
                                                             val args: Array<String> = emptyArray(),
) {
    override fun equals(                                                         other: Any?
    ): Boolean {
        if (this === other) return true //\/\/\/\/\/\
        if (other !is Subquery) return false //\/\/\/\/\/\
        return query == other.query && args.contentEquals(other.args)
    }
    
    override fun hashCode(): Int {
        var result = query.hashCode()
        result = 31 * result + args.contentHashCode()
        return result
    }
    
    override fun toString(): String = "Subquery(query='$query', args=${args.contentToString()})"
}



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
