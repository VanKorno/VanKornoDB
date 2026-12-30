/* SPDX-License-Identifier: MPL-2.0 */
package com.vankorno.vankornodb.core.dsl

import com.vankorno.vankornodb.core.data.ColumnSelector
import com.vankorno.vankornodb.core.data.Field
import com.vankorno.vankornodb.dbManagement.data.AscendingColumn
import com.vankorno.vankornodb.dbManagement.data.TypedColumn

/** Multi-column projection bound to a table, with optional default ordering and limit options.
*/
open class TableColumns<
    W, O : OrderDsl<W, O>, X : ExtraDsl<W>, out C : TypedColumn<*>
    > @PublishedApi internal constructor(
                                 @PublishedApi internal val table: DslTable<*, W, O, X>,
                             @PublishedApi internal val selectors: Array<out ColumnSelector<W, C>>,
                          @PublishedApi internal val defaultOrder: O.()->Unit = {},
                          @PublishedApi internal val defaultLimit: Int? = null,
) {
    internal fun extraWithLimit(                                                 extra: X.()->Unit
    ): X.()->Unit {
        val count = defaultLimit ?: return extra //\/\/\/\/\/\
        return {
            limit = count
            extra()
        }
    }
    
    
    /** Returns a new selection using [count] as its default row limit.
    */
    open fun limit(count: Int): TableColumns<W, O, X, C> = TableColumns(table, selectors, defaultOrder, count)
    
    
    internal fun orderWithFallback(                                            orderBy: O.()->Unit
    ): O.()->Unit =
        if (orderBy === defaultOrder) orderBy else fun O.() {
            orderBy()
            if (terms.isEmpty()) defaultOrder()
        }
    
    
    internal fun fieldOrder(                       descending: Boolean,
                                                     selector: W.()-> Field<W, AscendingColumn<*>>,
    ): O.()->Unit {
        val field = table.selectionScope().selector()
        return if (descending) ({ field.flip() }) else ({ field.by() })
    }
    
    
    /** Returns a new selection ordered by ascending [field] unless the query supplies its own order.
    */
    open fun orderBy(                                   field: W.()-> Field<W, AscendingColumn<*>>
    ): TableColumns<W, O, X, C> = TableColumns(
        table = table,
        selectors = selectors,
        defaultOrder = fieldOrder(descending = false, selector = field),
        defaultLimit = defaultLimit,
    )
    
    
    /** Returns a new selection ordered by descending [field] unless the query supplies its own order.
    */
    open fun orderFlip(                                 field: W.()-> Field<W, AscendingColumn<*>>
    ): TableColumns<W, O, X, C> = TableColumns(
        table = table,
        selectors = selectors,
        defaultOrder = fieldOrder(descending = true, selector = field),
        defaultLimit = defaultLimit
    )
    
    
    /** Returns a new selection ordered ascending by primary key `Id`.
    */
    open fun orderById(): TableColumns<W, O, X, C> =
        TableColumns(table, selectors, { Id.by() }, defaultLimit)
    
    
    /** Returns a new selection ordered descending by primary key `Id`.
    */
    open fun orderByIdFlipped(): TableColumns<W, O, X, C> =
        TableColumns(table, selectors, { Id.flip() }, defaultLimit)
    
    
    /** Returns a new selection ordered by [field] if [condition] is true.
    */
    open fun orderIf(                               condition: Boolean,
                                                        field: W.()-> Field<W, AscendingColumn<*>>,
    ): TableColumns<W, O, X, C> =
        if (condition) orderBy(field) else this
}


/** Single-column projection bound to a table.
*/
class TableColumn<
    W, O : OrderDsl<W, O>, X : ExtraDsl<W>, out C : TypedColumn<*>
    > @PublishedApi internal constructor(                              table: DslTable<*, W, O, X>,
                                         @PublishedApi internal val selector: ColumnSelector<W, C>,
                                                                defaultOrder: O.()->Unit = {},
                                                                defaultLimit: Int? = null,
) : TableColumns<W, O, X, C>(
    table, arrayOf(selector), defaultOrder, defaultLimit
) {
    /** Returns a new selection using [count] as its default row limit.
    */
    override fun limit(count: Int): TableColumn<W, O, X, C> = TableColumn(table, selector, defaultOrder, count)
    
    
    /** Returns a new selection ordered by ascending [field].
    */
    override fun orderBy(                               field: W.()-> Field<W, AscendingColumn<*>>
    ): TableColumn<W, O, X, C> = TableColumn(
        table = table,
        selector = selector,
        defaultOrder = fieldOrder(descending = false, selector = field),
        defaultLimit = defaultLimit
    )
    
    
    /** Returns a new selection ordered by descending [field].
    */
    override fun orderFlip(                             field: W.()-> Field<W, AscendingColumn<*>>
    ): TableColumn<W, O, X, C> = TableColumn(
        table = table,
        selector = selector,
        defaultOrder = fieldOrder(descending = true, selector = field),
        defaultLimit = defaultLimit
    )
    
    
    /** Returns a new selection ordered ascending by primary key `Id`.
    */
    override fun orderById(): TableColumn<W, O, X, C> =
        TableColumn(table, selector, { Id.by() }, defaultLimit)
    
    
    /** Returns a new selection ordered descending by primary key `Id`.
    */
    override fun orderByIdFlipped(): TableColumn<W, O, X, C> =
        TableColumn(table, selector, { Id.flip() }, defaultLimit)
    
    
    /** Returns a new selection ordered by [field] if [condition] is true.
    */
    override fun orderIf(                           condition: Boolean,
                                                        field: W.()-> Field<W, AscendingColumn<*>>,
    ): TableColumn<W, O, X, C> =
        if (condition) orderBy(field) else this
}


/** Two-column pair projection bound to a table, retaining types [A] and [B].
*/
class TableColPair<
    W, O : OrderDsl<W, O>, X : ExtraDsl<W>, A, B
    > @PublishedApi internal constructor(                 table: DslTable<*, W, O, X>,
                           @PublishedApi internal val selectorA: ColumnSelector<W, TypedColumn<A>>,
                           @PublishedApi internal val selectorB: ColumnSelector<W, TypedColumn<B>>,
                                                   defaultOrder: O.()->Unit = {},
                                                   defaultLimit: Int? = null,
) : TableColumns<W, O, X, TypedColumn<*>>(
    table, arrayOf(selectorA, selectorB), defaultOrder, defaultLimit
) {
    /** Returns a new selection using [count] as its default row limit.
    */
    override fun limit(                                                          count: Int
    ): TableColPair<W, O, X, A, B> =
        TableColPair(table, selectorA, selectorB, defaultOrder, count)
    
    
    /** Returns a new selection ordered by ascending [field].
    */
    override fun orderBy(                               field: W.()-> Field<W, AscendingColumn<*>>
    ): TableColPair<W, O, X, A, B> = TableColPair(
        table = table,
        selectorA = selectorA,
        selectorB = selectorB,
        defaultOrder = fieldOrder(descending = false, selector = field),
        defaultLimit = defaultLimit
    )
    
    
    /** Returns a new selection ordered by descending [field].
    */
    override fun orderFlip(                             field: W.()-> Field<W, AscendingColumn<*>>
    ): TableColPair<W, O, X, A, B> = TableColPair(
        table = table,
        selectorA = selectorA,
        selectorB = selectorB,
        defaultOrder = fieldOrder(descending = true, selector = field),
        defaultLimit = defaultLimit
    )
    
    
    /** Returns a new selection ordered ascending by primary key `Id`.
    */
    override fun orderById(): TableColPair<W, O, X, A, B> =
        TableColPair(table, selectorA, selectorB, { Id.by() }, defaultLimit)
    
    
    /** Returns a new selection ordered descending by primary key `Id`.
    */
    override fun orderByIdFlipped(): TableColPair<W, O, X, A, B> =
        TableColPair(table, selectorA, selectorB, { Id.flip() }, defaultLimit)
    
    
    /** Returns a new selection ordered by [field] if [condition] is true.
    */
    override fun orderIf(                           condition: Boolean,
                                                        field: W.()-> Field<W, AscendingColumn<*>>,
    ): TableColPair<W, O, X, A, B> =
        if (condition) orderBy(field) else this
}
