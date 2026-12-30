/* SPDX-License-Identifier: MPL-2.0 */
package com.vankorno.vankornodb.core.dsl

import com.vankorno.vankornodb.api.DbEntity
import com.vankorno.vankornodb.core.data.QueryWithArgs
import com.vankorno.vankornodb.core.data.Subquery
import com.vankorno.vankornodb.dbManagement.data.AscendingColumn
import com.vankorno.vankornodb.dbManagement.data.TableInfo
import com.vankorno.vankornodb.dbManagement.data.TypedColumn
import com.vankorno.vankornodb.set.dsl.SetDsl

@DslMarker
@Target(AnnotationTarget.CLASS, AnnotationTarget.TYPE)
@Retention(AnnotationRetention.BINARY)
annotation class DslInject


/** Base class for column selection expressions in VanKorno DSL.
*/
sealed class SelectExpr<W, out C : TypedColumn<*>>(internal val sql: String)


/** Field expression wrapper for a typed column definition [C] in receiver scope [W].
*/
class Field<W, out C : TypedColumn<*>> internal constructor(     internal val definition: C
) : SelectExpr<W, C>(definition.name)

private class RawExpr<W>(sql: String) : SelectExpr<W, Nothing>(sql)

/** Emits the supplied SQL string verbatim in a column selection.
*/
fun <W> raw(sql: String): SelectExpr<W, Nothing> = RawExpr(sql)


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
    
    
    internal fun fieldOrder(                        descending: Boolean,
                                                      selector: W.()->Field<W, AscendingColumn<*>>,
    ): O.()->Unit {
        val field = table.selectionScope().selector()
        return if (descending) ({ field.flip() }) else ({ field.by() })
    }
    
    
    /** Returns a new selection ordered by ascending [field] unless the query supplies its own order.
    */
    open fun orderBy(                                    field: W.()->Field<W, AscendingColumn<*>>
    ): TableColumns<W, O, X, C> = TableColumns(
        table = table,
        selectors = selectors,
        defaultOrder = fieldOrder(descending = false, selector = field),
        defaultLimit = defaultLimit,
    )
    
    
    /** Returns a new selection ordered by descending [field] unless the query supplies its own order.
    */
    open fun orderFlip(                                  field: W.()->Field<W, AscendingColumn<*>>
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
    open fun orderIf(                                condition: Boolean,
                                                         field: W.()->Field<W, AscendingColumn<*>>,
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
    override fun orderBy(                                field: W.()->Field<W, AscendingColumn<*>>
    ): TableColumn<W, O, X, C> = TableColumn(
        table = table,
        selector = selector,
        defaultOrder = fieldOrder(descending = false, selector = field),
        defaultLimit = defaultLimit
    )
    
    
    /** Returns a new selection ordered by descending [field].
    */
    override fun orderFlip(                              field: W.()->Field<W, AscendingColumn<*>>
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
    override fun orderIf(                            condition: Boolean,
                                                         field: W.()->Field<W, AscendingColumn<*>>,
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
    override fun orderBy(                                field: W.()->Field<W, AscendingColumn<*>>
    ): TableColPair<W, O, X, A, B> = TableColPair(
        table = table,
        selectorA = selectorA,
        selectorB = selectorB,
        defaultOrder = fieldOrder(descending = false, selector = field),
        defaultLimit = defaultLimit
    )
    
    
    /** Returns a new selection ordered by descending [field].
    */
    override fun orderFlip(                              field: W.()->Field<W, AscendingColumn<*>>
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
    override fun orderIf(                            condition: Boolean,
                                                         field: W.()->Field<W, AscendingColumn<*>>,
    ): TableColPair<W, O, X, A, B> =
        if (condition) orderBy(field) else this
}


/** Function type alias for a column selection lambda on receiver scope [W].
*/
typealias ColumnSelector<W, C> = W.()->SelectExpr<W, C>



/** The library supplies one context to each generated receiver.
*/
class DslContext<W> internal constructor(                    internal val table: MiniDslTable<*, W>,
                                                           internal val builder: WhereDslBase,
                                                         internal val qualifier: String,
)


/** A physical table, its mapping, and the factory for its generated entity receiver.
*/
open class MiniDslTable<out I : TableInfo<*>, W> internal constructor(
                                                                       val info: I,
                                                           internal val factory: (DslContext<W>)->W,
) {
    val name get() = info.name
    
    
    internal fun predicate(                                                  qualifier: String,
                                                                                 block: W.()->Unit,
    ): WhereDslBase {
        val state = WhereDslBase()
        factory(DslContext(this, state, qualifier)).block()
        return state
    }
    
    /** Evaluates a WHERE predicate block and returns the rendered query string with argument parameters.
    */
    fun where(                                                                   block: W.()->Unit
    ): QueryWithArgs {
        val predicate = predicate(name, block)
        return QueryWithArgs(predicate.buildStr(), predicate.args.toTypedArray())
    }
    
    /** Applies update actions in set scope [S].
    */
    fun <S : SetDsl<W>> set(                                                   factory: (W)->S,
                                                                               actions: S.()->Unit,
    ) = factory(selectionScope()).apply(actions).ops
    
    
    internal fun selectionScope() = factory(DslContext(this, WhereDslBase(), name))
    
    
    /** Selects one schema descriptor for APIs that accept a typed column directly.
    */
    fun <C : TypedColumn<*>> select(                                     column: W.()->Field<W, C>
    ): C =
        selectionScope().column().definition
    
    
    
    internal fun columnSql(column: ColumnSelector<W, *>): String = selectionScope().column().sql
    
    
    internal fun select(                     columns: Array<out ColumnSelector<W, TypedColumn<*>>>
    ): Array<String> {
        val scope = selectionScope()
        return Array(columns.size) { idx -> columns[idx](scope).sql }
    }
}


/** Table descriptor with query building capabilities, order factories, and limit options.
*/
open class DslTable<
    out I : TableInfo<*>,
    W,
    O : OrderDsl<W, O>,
    X : ExtraDsl<W>
    > internal constructor(                                             info: I,
                                                                     factory: (DslContext<W>)->W,
                                                    private val orderFactory: (W)->O,
                                                    private val extraFactory: (W)->X,
                                                     internal val tableOrder: (O.()->Unit)? = null,
                                                      private val tableLimit: Int? = null,
) : MiniDslTable<I, W>(info, factory) {
    
    /** Returns a table whose reads use [count] as their default row limit.
    */
    fun limit(count: Int): DslTable<I, W, O, X> = DslTable(info, factory, orderFactory, extraFactory, tableOrder, count)
    
    
    
    /** Returns a table whose reads default to ascending order by [field].
    */
    fun orderBy(                                         field: W.()->Field<W, AscendingColumn<*>>
    ): DslTable<I, W, O, X> {
        val selected = selectionScope().field()
        return DslTable(info, factory, orderFactory, extraFactory, { selected.by() }, tableLimit)
    }
    
    
    /** Returns a table whose reads default to descending order by [field].
    */
    fun orderFlip(                                       field: W.()->Field<W, AscendingColumn<*>>
    ): DslTable<I, W, O, X> {
        val selected = selectionScope().field()
        return DslTable(info, factory, orderFactory, extraFactory, { selected.flip() }, tableLimit)
    }
    
    
    /** Returns a table whose reads default to ascending order by primary key `Id`.
    */
    fun orderById(): DslTable<I, W, O, X> =
        DslTable(info, factory, orderFactory, extraFactory, { Id.by() }, tableLimit)
    
    
    /** Returns a table whose reads default to descending order by primary key `Id`.
    */
    fun orderByIdFlipped(): DslTable<I, W, O, X> =
        DslTable(info, factory, orderFactory, extraFactory, { Id.flip() }, tableLimit)
    
    
    /** Returns a table whose reads default to order by [field] if [condition] is true.
    */
    fun orderIf(                                     condition: Boolean,
                                                         field: W.()->Field<W, AscendingColumn<*>>,
    ): DslTable<I, W, O, X> = if (condition) orderBy(field) else this
    
    
    
    /** Creates a single-column table projection ([TableColumn]).
    */
    fun <C : TypedColumn<*>> col(                                      block: ColumnSelector<W, C>
    ): TableColumn<W, O, X, C> {
        val selected = selectionScope().block()
        return TableColumn(this, selector = { selected })
    }
    
    
    /** Creates a two-column pair table projection ([TableColPair]).
    */
    fun <A, B> colPair(
                   block: W.()->Pair<SelectExpr<W, TypedColumn<A>>, SelectExpr<W, TypedColumn<B>>>
    ): TableColPair<W, O, X, A, B> {
        val (first, second) = selectionScope().block()
        return TableColPair(this, selectorA = { first }, selectorB = { second })
    }
    
    
    /** Creates a multi-column table projection ([TableColumns]).
    */
    fun <C : TypedColumn<*>> columns(                          block: W.()->List<SelectExpr<W, C>>
    ): TableColumns<W, O, X, C> {
        val selected = selectionScope().block()
        
        require(selected.isNotEmpty()) { "An explicit projection must contain at least one column" }
        
        val selectors = Array<ColumnSelector<W, C>>(selected.size) { idx ->
            val column = selected[idx]
            { column }
        }
        return TableColumns(this, selectors)
    }
    
    
    
    internal fun query(       columns: Array<out ColumnSelector<W, TypedColumn<*>>> = emptyArray(),
                              orderBy: O.()->Unit = {},
                                extra: X.()->Unit = {},
                                where: W.()->Unit = {},
    ): QueryWithArgs {
        val names = if (columns.isEmpty())
                        arrayOf("*")
                    else
                        select(columns)
        return render(name, name, names, predicate(name, where), orderBy, extra)
    }
    
    
    
    internal fun existenceQuery(                                            extra: X.()->Unit = {},
                                                                            where: W.()->Unit = {},
    ): Subquery {
        val result = render(
            source = name,
            qualifier = name,
            columns = arrayOf("1"),
            where = predicate(name, where),
            orderBy = {},
            extra = extra,
            ignoreTableOrder = true,
        )
        return Subquery(result.query, result.args)
    }
    
    
    
    internal fun render(                                                   source: String,
                                                                        qualifier: String,
                                                                          columns: Array<String>,
                                                                            where: WhereDslBase,
                                                                          orderBy: O.()->Unit,
                                                                            extra: X.()->Unit,
                                                                 ignoreTableOrder: Boolean = false,
    ): QueryWithArgs {
        val context = DslContext(this, WhereDslBase(), qualifier)
        val scope = factory(context)
        fun ordering(): O = orderFactory(scope).also {
            it.context = context
            it.nested = ::ordering
        }
        val options = extraFactory(scope)
        options.context = context
        if (tableLimit != null) options.limit = tableLimit
        options.extra()
        val order = ordering().apply(orderBy)
        if (order.terms.isEmpty() && !ignoreTableOrder) tableOrder?.invoke(order)
        return getQuery(source, columns, order, options.query, where)
    }
}


/** Full table descriptor including update/set factories.
*/
class FullDslTable<
    out I : TableInfo<*>,
    W,
    O : OrderDsl<W, O>,
    X : ExtraDsl<W>,
    S : SetDsl<W>
    > internal constructor(                                               info: I,
                                                                         where: (DslContext<W>)->W,
                                                                         order: (W)->O,
                                                                         extra: (W)->X,
                                                       internal val setFactory: (W)->S,
) : DslTable<I, W, O, X>(info, where, order, extra)


/** Binds table metadata with DSL receiver factories.
*/
fun <
    E : DbEntity,
    I : TableInfo<E>,
    W : WhereDsl<W>,
    O : OrderDsl<W, O>,
    X : ExtraDsl<W>
    > I.withDsl(                                                          where: (DslContext<W>)->W,
                                                                          order: (W)->O,
                                                                          extra: (W)->X,
) = DslTable(this, where, order, extra)

/** Binds table metadata with DSL receiver factories including set scope.
*/
fun <
    E : DbEntity,
    I : TableInfo<E>,
    W : WhereDsl<W>,
    O : OrderDsl<W, O>,
    X : ExtraDsl<W>,
    S : SetDsl<W>
    > I.withDsl(                                                          where: (DslContext<W>)->W,
                                                                          order: (W)->O,
                                                                          extra: (W)->X,
                                                                            set: (W)->S,
) = FullDslTable(this, where, order, extra, set)
