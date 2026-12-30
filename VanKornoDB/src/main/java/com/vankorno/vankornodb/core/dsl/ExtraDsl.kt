/* SPDX-License-Identifier: MPL-2.0 */
package com.vankorno.vankornodb.core.dsl

import com.vankorno.vankornodb.core.data.DbConstants.comma
import com.vankorno.vankornodb.core.data.DslInject
import com.vankorno.vankornodb.core.data.ExtraDslHolder
import com.vankorno.vankornodb.core.data.Field

/** Receiver scope for configuring extra SQL query clauses (JOINs, GROUP BY, HAVING, LIMIT, OFFSET, custom endings).
*/
@DslInject
abstract class ExtraDsl<W> : com.vankorno.vankornodb.core.data.DslWithIdAndRowId<W> {
    internal val query = ExtraDslHolder()
    internal lateinit var context: DslContext<W>
    
    /** Configures table JOIN operations (INNER JOIN, LEFT JOIN) for the query.
    */
    fun joins(                                                          block: JoinDsl<W>.()->Unit
    ) {
        val join = JoinDsl(context).apply(block)
        query.joins += join.clauses
        query.joinArgs += join.args
    }
    
    
    /** Groups query results by the specified [columns] (`GROUP BY col1, col2`).
    */
    fun groupBy(vararg columns: Field<W, *>) { query.groupBy = columns.joinToString(comma) { it.definition.name } }
    
    /** Groups query results using a raw SQL [expression] (`GROUP BY expression`).
    */
    fun groupByRaw(expression: String) { query.groupBy = expression }
    
    
    /** Applies aggregate filtering conditions to grouped results (`HAVING ...`).
    */
    fun having(                                                                  block: W.()->Unit
    ) {
        val predicate = context.table.predicate(context.qualifier, block)
        query.having = predicate.buildStr()
        query.havingArgs = predicate.args.toTypedArray()
    }
    
    /** Applies a raw SQL [expression] and [args] to filter grouped results (`HAVING expression`).
    */
    fun havingRaw(                                                          expression: String,
                                                                           vararg args: String,
    ) {
        query.having = expression
        query.havingArgs = arrayOf(*args)
    }
    
    
    /** Maximum number of rows to return (`LIMIT`).
    */
    var limit by query::limit
    
    /** Number of rows to skip (`OFFSET`).
    */
    var offset by query::offset
    
    /** Custom raw SQL string to append to the end of the query.
    */
    var customEnd by query::customEnd
    
    /** Sets the maximum number of rows to return (`LIMIT`).
    */
    fun limit(value: Int) { limit = value }
    
    /** Sets the number of rows to skip (`OFFSET`).
    */
    fun offset(value: Int) { offset = value }
    
    /** Appends raw SQL to the end of the query.
    */
    fun customEnd(sql: String) { customEnd = sql }
}
