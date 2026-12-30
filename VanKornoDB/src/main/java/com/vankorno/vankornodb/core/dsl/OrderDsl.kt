/* SPDX-License-Identifier: MPL-2.0 */
package com.vankorno.vankornodb.core.dsl

import com.vankorno.vankornodb.core.data.DbConstants.DESCENDING
import com.vankorno.vankornodb.core.data.DbConstants.RANDOM
import com.vankorno.vankornodb.core.data.DbConstants.comma
import com.vankorno.vankornodb.core.data.DslInject
import com.vankorno.vankornodb.core.data.Field
import com.vankorno.vankornodb.core.data.OrderWhen
import com.vankorno.vankornodb.dbManagement.data.AscendingColumn

/** Receiver scope for building type-safe SQL ORDER BY clauses.
*/
@DslInject
abstract class OrderDsl<W, O : OrderDsl<W, O>> :
    com.vankorno.vankornodb.core.data.DslWithIdAndRowId<W> {
    internal val terms = mutableListOf<String>()
    internal val args = mutableListOf<String>()
    internal lateinit var nested: ()->O
    internal lateinit var context: DslContext<W>
    
    internal fun buildStr() = terms.joinToString(comma)
    
    
    /** Invokes [by] operator overload to order by this column ascending (`column`).
    */
    operator fun Field<W, AscendingColumn<*>>.invoke() = by()
    
    
    /** Orders by this column ascending (`column`).
    */
    fun Field<W, AscendingColumn<*>>.by() { terms += definition.name }
    
    
    /** Orders by this column descending (`column DESC`).
    */
    fun Field<W, AscendingColumn<*>>.flip() { terms += definition.name + DESCENDING }
    
    
    /** Orders by this column descending (`DESC`) if [condition] is true, otherwise ascending (`ASC`).
    */
    fun Field<W, AscendingColumn<*>>.flipIf(condition: Boolean) { if (condition) flip() else by() }
    
    
    /** Adds multiple [columns] to the ordering clause ascending.
    */
    fun col(vararg columns: Field<W, *>) { columns.forEach { terms += it.definition.name } }
    
    
    /** Adds multiple [columns] to the ordering clause descending (`DESC`).
    */
    fun flipAll(vararg columns: Field<W, AscendingColumn<*>>) { columns.forEach { it.flip() } }
    
    
    /** Orders query results randomly (`ORDER BY RANDOM()`).
    */
    fun random() { terms += RANDOM }
    
    
    /** Orders query results randomly (`ORDER BY RANDOM()`).
    */
    fun orderRandomly() = random()
    
    
    /** Appends raw SQL [expressions] verbatim to the ordering clause.
    */
    fun raw(vararg expressions: String) { terms.addAll(expressions) }
    
    
    /** Appends additional ordering terms from a nested ordering [block].
    */
    fun and(                                                                     block: O.()->Unit
    ) {
        val child = nested().apply(block)
        terms += child.terms
        args += child.args
    }
    
    
    /** Wraps nested ordering terms in parentheses `(...)`.
    */
    fun group(                                                                   block: O.()->Unit
    ) {
        val child = nested().apply(block)
        if (child.terms.isNotEmpty()) {
            terms += "(${child.buildStr()})"
            args += child.args
        }
    }
    
    
    /** Creates a conditional order branch pairing [orders] with condition [whens].
    */
    fun orderWhen(                                                              orders: O.()->Unit,
                                                                                 whens: W.()->Unit,
    ) = OrderWhen(orders, whens)
    
    /** Creates a conditional order branch pairing ascending [column] order with condition [whens].
    */
    fun orderWhen(                                            column: Field<W, AscendingColumn<*>>,
                                                               whens: W.()->Unit,
    ) = orderWhen({ column.by() }, whens)
    
    /** Creates a conditional order branch pairing raw SQL order [expression] with condition [whens].
    */
    fun orderWhen(                                                          expression: String,
                                                                                 whens: W.()->Unit,
    ) = orderWhen({ raw(expression) }, whens)
    
    
    
    
    /** Builds a conditional SQL `CASE` ordering clause (`ORDER BY CASE WHEN ... THEN ... ELSE ... END`).
    */
    fun When(                                                     vararg branches: OrderWhen<W, O>,
                                                                             Else: O.()->Unit = {},
    ) {
        val sql = StringBuilder("CASE")
        val bindings = mutableListOf<String>()
        for (branch in branches) {
            val predicate = context.table.predicate(context.qualifier, branch.whens)
            val result = nested().apply(branch.orders)
            sql.append(" WHEN ${predicate.buildStr()} THEN ${result.buildStr()}")
            bindings += predicate.args
            bindings += result.args
        }
        val fallback = nested().apply(Else)
        if (fallback.terms.isNotEmpty()) {
            sql.append(" ELSE ${fallback.buildStr()}")
            bindings += fallback.args
        }
        terms += sql.append(" END").toString()
        args += bindings
    }
}
