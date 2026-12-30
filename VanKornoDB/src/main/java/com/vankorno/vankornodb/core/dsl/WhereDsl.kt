/* SPDX-License-Identifier: MPL-2.0 */
package com.vankorno.vankornodb.core.dsl

import com.vankorno.vankornodb.core.data.ColumnSelector
import com.vankorno.vankornodb.core.data.DbConstants.IN
import com.vankorno.vankornodb.core.data.DbConstants.NOT_IN
import com.vankorno.vankornodb.core.data.DslInject
import com.vankorno.vankornodb.core.data.Field
import com.vankorno.vankornodb.core.data.SelectExpr
import com.vankorno.vankornodb.core.dsl.util.Subquery
import com.vankorno.vankornodb.core.dsl.util.subquery
import com.vankorno.vankornodb.dbManagement.data.*

/** Receiver scope for building type-safe SQL `WHERE` predicates, subqueries, and existence checks.
 *
 * `WhereDsl` allows writing declarative Kotlin blocks that compile into parameterized SQL queries 
 * with automatic parameter binding (`?`) to prevent SQL injection vulnerabilities.
 *
 * ### Key Features
 *
 * - **Basic & Column Comparisons**: Compare columns with static values or other table columns
 *   using operators like [equal], [notEqual], [greater], [greaterEqual], [less], [lessEqual],
 *   and their column-to-column equivalents ([equalCol], [greaterCol], etc.).
 *
 * - **Logical Grouping**: Expressions inside a block are joined by `AND` automatically.
 *   Use [group], [and], and [or] to nest conditions with parentheses `(...)`.
 *
 * - **Substring & Pattern Matching**: Use [contains] / [notContains] (and their `*Any` / `*Col` variants)
 *   for automatic substring search wrapped in `%` wildcards (`LIKE '%value%'`). Use [like] / [notLike]
 *   for explicit SQL pattern matching.
 *
 * - **Set Membership (`IN` / `NOT IN`)**: Filter rows against arrays, lists, varargs, or subqueries using
 *   [equalAny], [notEqualAny], and primitive helpers like [equalAnyOf].
 *
 * - **Subqueries & Existence Checks**: Construct scalar or set-based subqueries with [inSubquery],
 *   correlated table subqueries with [subquery], and existence checks using [exists] and [notExists].
 *
 * - **Raw Escape Hatch**: Inject custom SQL fragments safely using [rawClause].
 *
 * @param W The entity-specific DSL receiver type extending `WhereDsl`.
 */
@DslInject
abstract class WhereDsl<W>(                                     private val context: DslContext<W>
) : com.vankorno.vankornodb.core.data.DslWithIdAndRowId<W> {
    
    /** Combines two column selection expressions into a list for multi-column projections.
    */
    infix fun <C : TypedColumn<*>> SelectExpr<W, C>.then(next: SelectExpr<W, C>) = listOf(this, next)
    
    
    /** Appends a column selection expression to an existing selection list.
    */
    infix fun <C : TypedColumn<*>> List<SelectExpr<W, C>>.then(next: SelectExpr<W, C>) = this + next
    
    
    private val builder get() = context.builder
    
    
    private fun appendGroup(                                                  operator: String,
                                                                                 where: W.()->Unit,
    ) {
        val child = context.table.predicate(context.qualifier, where)
        if (child.clauses.isNotEmpty()) {
            if (operator.isNotEmpty() && builder.clauses.isNotEmpty())
                builder.clauses += operator
            builder.clauses += "(${child.buildStr()})"
            builder.args += child.args
        }
    }
    
    
    /** Appends a raw SQL clause and arguments directly to the WHERE predicate.
    */
    fun rawClause(                                                                 sql: String,
                                                                           vararg args: String,
    ) {
        builder.clauses += (if (builder.clauses.isEmpty()) "" else "AND ") + sql
        builder.args += args
    }
    
    
    private fun likeValues(                                                name: String,
                                                                         values: Array<out String>,
                                                                       positive: Boolean,
    ) {
        builder.multCompareRaw(
            column = name,
            operator = if (positive) " LIKE " else " NOT LIKE ",
            otherCols = Array(values.size) { "?" },
            positive = positive
        )
        builder.args.addAll(values)
    }
    
    
    protected fun <C : TypedColumn<*>> column(definition: C) = Field<W, C>(definition)
    
    
    protected fun <C : TypedColumn<*>> column(                             definitions: List<C>
    ): List<Field<W, C>> =
        object : AbstractList<Field<W, C>>() {
            override val size get() = definitions.size
            override fun get(index: Int) = Field<W, C>(definitions[index])
        }
    
    
    
    
    // --------------------------------------------------------------------------------------- \\
        
    /** Wraps nested conditions inside parentheses `(...)` without prepending an operator.
    */
    fun group(where: W.()->Unit) = appendGroup("", where)
    
    
    /** Wraps nested conditions inside parentheses `(...)` prepended with `AND` (if there's another condition before it).
    */
    fun and(where: W.()->Unit) = appendGroup("AND", where)
    
    
    /** Wraps nested conditions inside parentheses `(...)` prepended with `OR` (if there's another condition before it).
    */
    fun or(where: W.()->Unit) = appendGroup("OR", where)
    
    
    
    
    // --------------------------------------------------------------------------------------- \\
        
    /** Checks if column value is equal to [value] (`column = ?`).
    */
    infix fun <T> Field<W, AscendingColumn<T>>.equal(value: T) = builder.condition(definition.name, "=", value.toWhereArg())
    
    
    /** Checks if column value is not equal to [value] (`column != ?`).
    */
    infix fun <T> Field<W, AscendingColumn<T>>.notEqual(value: T) = builder.condition(definition.name, "!=", value.toWhereArg())
    
    
    /** Checks if numeric column value is greater than [value] (`column > ?`).
    */
    infix fun <T : Number> Field<W, NumberColumn<T>>.greater(value: T) = builder.condition(definition.name, ">", value.toWhereArg())
    
    
    /** Checks if numeric column value is greater than or equal to [value] (`column >= ?`).
    */
    infix fun <T : Number> Field<W, NumberColumn<T>>.greaterEqual(value: T) = builder.condition(definition.name, ">=", value.toWhereArg())
    
    
    /** Checks if numeric column value is less than [value] (`column < ?`).
    */
    infix fun <T : Number> Field<W, NumberColumn<T>>.less(value: T) = builder.condition(definition.name, "<", value.toWhereArg())
    
    
    /** Checks if numeric column value is less than or equal to [value] (`column <= ?`).
    */
    infix fun <T : Number> Field<W, NumberColumn<T>>.lessEqual(value: T) = builder.condition(definition.name, "<=", value.toWhereArg())
    
    
    
    
    // --------------------------------------------------------------------------------------- \\
        
    /** Compares column value for equality with another column (`column = other`).
    */
    infix fun <T> Field<W, AscendingColumn<T>>.equalCol(       other: Field<W, AscendingColumn<T>>
    ) = builder.conditionRaw(
        definition.name, "=", other.definition.name
    )
    
    
    /** Compares column value for inequality with another column (`column != other`).
    */
    infix fun <T> Field<W, AscendingColumn<T>>.notEqualCol(    other: Field<W, AscendingColumn<T>>
    ) = builder.conditionRaw(
        definition.name, "!=", other.definition.name
    )
    
    
    /** Checks if numeric column value is greater than another column (`column > other`).
    */
    infix fun <T : Number> Field<W, NumberColumn<T>>.greaterCol(
                                                                  other: Field<W, NumberColumn<T>>
    ) = builder.conditionRaw(
        definition.name, ">", other.definition.name
    )
    
    
    /** Checks if numeric column value is greater than or equal to another column (`column >= other`).
    */
    infix fun <T : Number> Field<W, NumberColumn<T>>.greaterEqualCol(
                                                                  other: Field<W, NumberColumn<T>>
    ) = builder.conditionRaw(
        definition.name, ">=", other.definition.name
    )
    
    
    /** Checks if numeric column value is less than another column (`column < other`).
    */
    infix fun <T : Number> Field<W, NumberColumn<T>>.lessCol(     other: Field<W, NumberColumn<T>>
    ) = builder.conditionRaw(
        definition.name, "<", other.definition.name
    )
    
    
    /** Checks if numeric column value is less than or equal to another column (`column <= other`).
    */
    infix fun <T : Number> Field<W, NumberColumn<T>>.lessEqualCol(
                                                                  other: Field<W, NumberColumn<T>>
    ) = builder.conditionRaw(
        definition.name, "<=", other.definition.name
    )
    
    
    
    
    // --------------------------------------------------------------------------------------- \\
        
    /** Performs substring search by automatically wrapping [value] in wildcards (`LIKE '%value%'`).
    */
    infix fun Field<W, StrCol>.contains(value: String) = like("%$value%")
    
    
    /** Performs negated substring search by wrapping [value] in wildcards (`NOT LIKE '%value%'`).
    */
    infix fun Field<W, StrCol>.notContains(value: String) = notLike("%$value%")
    
    
    /** Checks if string column contains the substring value of another column (`column LIKE '%' || other || '%'`).
    */
    infix fun Field<W, StrCol>.containsCol(                                other: Field<W, StrCol>
    ) = builder.conditionRaw(
        column = definition.name,
        operator = " LIKE ",
        otherColumn = "'%' || ${other.definition.name} || '%'"
    )
    
    
    /** Checks if string column does not contain the substring value of another column (`column NOT LIKE '%' || other || '%'`).
    */
    infix fun Field<W, StrCol>.notContainsCol(                             other: Field<W, StrCol>
    ) = builder.conditionRaw(
        column = definition.name,
        operator = " NOT LIKE ",
        otherColumn = "'%' || ${other.definition.name} || '%'"
    )
    
    
    /** Checks if string column contains any of the supplied substring [values] using `OR`.
    */
    fun Field<W, StrCol>.containsAny(                                    vararg values: String
    ) = likeAny(*Array(values.size) { "%${values[it]}%" })
    
    
    /** Checks if string column does not contain any of the supplied substring [values] using `AND`.
    */
    fun Field<W, StrCol>.notContainsAny(                                 vararg values: String
    ) = notLikeAny(*Array(values.size) { "%${values[it]}%" })
    
    
    /** Checks if string column contains the substring value of any specified column using `OR`.
    */
    fun Field<W, StrCol>.containsAnyCol(                           vararg others: Field<W, StrCol>
    ) = builder.multCompareRaw(
        column = definition.name,
        operator = " LIKE ",
        otherCols = others.map { "'%' || ${it.definition.name} || '%'" }.toTypedArray(),
        positive = true
    )
    
    
    /** Checks if string column does not contain the substring value of any specified column using `AND`.
    */
    fun Field<W, StrCol>.notContainsAnyCol(                        vararg others: Field<W, StrCol>
    ) = builder.multCompareRaw(
        column = definition.name,
        operator = " NOT LIKE ",
        otherCols = others.map { "'%' || ${it.definition.name} || '%'" }.toTypedArray(),
        positive = false
    )
    
    
    
    
    // --------------------------------------------------------------------------------------- \\
        
    /** Performs SQL pattern matching as-is without adding wildcards (`LIKE value`).
    */
    infix fun Field<W, StrCol>.like(value: String) = builder.condition(definition.name, " LIKE ", value.toWhereArg())
    
    
    /** Performs negated SQL pattern matching as-is without adding wildcards (`NOT LIKE value`).
    */
    infix fun Field<W, StrCol>.notLike(value: String) = builder.condition(definition.name, " NOT LIKE ", value.toWhereArg())
    
    
    /** Performs SQL pattern matching against another column (`column LIKE other`).
    */
    infix fun Field<W, StrCol>.likeCol(other: Field<W, StrCol>) = builder.conditionRaw(definition.name, " LIKE ", other.definition.name)
    
    
    /** Performs negated SQL pattern matching against another column (`column NOT LIKE other`).
    */
    infix fun Field<W, StrCol>.notLikeCol(other: Field<W, StrCol>) = builder.conditionRaw(definition.name, " NOT LIKE ", other.definition.name)
    
    
    /** Checks if string column matches any of the supplied SQL pattern [values] using `OR`.
    */
    fun Field<W, StrCol>.likeAny(vararg values: String) = likeValues(definition.name, values, true)
    
    
    /** Checks if string column does not match any of the supplied SQL pattern [values] using `AND`.
    */
    fun Field<W, StrCol>.notLikeAny(vararg values: String) = likeValues(definition.name, values, false)
    
    
    /** Checks if string column matches any specified column pattern using `OR`.
    */
    fun Field<W, StrCol>.likeAnyCol(                               vararg others: Field<W, StrCol>
    ) = builder.multCompareRaw(
        column = definition.name,
        operator = " LIKE ",
        otherCols = others.map { it.definition.name }.toTypedArray(),
        positive = true
    )
    
    
    /** Checks if string column does not match any specified column pattern using `AND`.
    */
    fun Field<W, StrCol>.notLikeAnyCol(                            vararg others: Field<W, StrCol>
    ) = builder.multCompareRaw(
        column = definition.name,
        operator = " NOT LIKE ",
        otherCols = others.map { it.definition.name }.toTypedArray(),
        positive = false
    )
    
    
    private fun Field<W, *>.compareAny(                                  operator: String,
                                                                           values: Array<out Any?>,
    ) {
        builder.multCompare(definition.name, operator, values) { it.toWhereArg() }
    }
    
    
    
    
    // --------------------------------------------------------------------------------------- \\
        
    /** Checks if column value is contained in the specified [values] array (`column IN (?, ?)`).
    */
    infix fun <T> Field<W, AscendingColumn<T>>.equalAny(values: Array<out T>) = compareAny(IN, values)
    
    
    /** Checks if column value is not contained in the specified [values] array (`column NOT IN (?, ?)`).
    */
    infix fun <T> Field<W, AscendingColumn<T>>.notEqualAny(values: Array<out T>) = compareAny(NOT_IN, values)
    
    
    /** Checks if column value is contained in the specified [values] list (`column IN (?, ?)`).
    */
    infix fun <T> Field<W, AscendingColumn<T>>.equalAny(values: List<T>) = compareAny(IN, values.toTypedArray<Any?>())
    
    
    /** Checks if column value is not contained in the specified [values] list (`column NOT IN (?, ?)`).
    */
    infix fun <T> Field<W, AscendingColumn<T>>.notEqualAny(values: List<T>) = compareAny(NOT_IN, values.toTypedArray<Any?>())
    
    
    /** Checks if Int column value is contained in [values] (`column IN (?, ?)`).
    */
    fun Field<W, IntCol>.equalAnyOf(vararg values: Int) = compareAny(IN, values.toTypedArray())
    
    
    /** Checks if Long column value is contained in [values] (`column IN (?, ?)`).
    */
    fun Field<W, LongCol>.equalAnyOf(vararg values: Long) = compareAny(IN, values.toTypedArray())
    
    
    /** Checks if Float column value is contained in [values] (`column IN (?, ?)`).
    */
    fun Field<W, FloatCol>.equalAnyOf(vararg values: Float) = compareAny(IN, values.toTypedArray())
    
    
    /** Checks if Boolean column value is contained in [values] (`column IN (?, ?)`).
    */
    fun Field<W, BoolCol>.equalAnyOf(vararg values: Boolean) = compareAny(IN, values.toTypedArray())
    
    
    /** Checks if String column value is contained in [values] (`column IN (?, ?)`).
    */
    fun Field<W, StrCol>.equalAnyOf(vararg values: String) = compareAny(IN, values)
    
    
    /** Checks if Int column value is not contained in [values] (`column NOT IN (?, ?)`).
    */
    fun Field<W, IntCol>.notEqualAnyOf(vararg values: Int) = compareAny(NOT_IN, values.toTypedArray())
    
    
    /** Checks if Long column value is not contained in [values] (`column NOT IN (?, ?)`).
    */
    fun Field<W, LongCol>.notEqualAnyOf(vararg values: Long) = compareAny(NOT_IN, values.toTypedArray())
    
    
    /** Checks if Float column value is not contained in [values] (`column NOT IN (?, ?)`).
    */
    fun Field<W, FloatCol>.notEqualAnyOf(vararg values: Float) = compareAny(NOT_IN, values.toTypedArray())
    
    
    /** Checks if Boolean column value is not contained in [values] (`column NOT IN (?, ?)`).
    */
    fun Field<W, BoolCol>.notEqualAnyOf(vararg values: Boolean) = compareAny(NOT_IN, values.toTypedArray())
    
    
    /** Checks if String column value is not contained in [values] (`column NOT IN (?, ?)`).
    */
    fun Field<W, StrCol>.notEqualAnyOf(vararg values: String) = compareAny(NOT_IN, values)
    
    
    
    
    // --------------------------------------------------------------------------------------- \\
        
    /** Checks if column value is equal to the result of a scalar [subquery] (`column = (SELECT ...)`).
    */
    infix fun Field<W, TypedColumn<*>>.equal(subquery: Subquery) = builder.conditionSubquery(definition.name, "=", subquery)
    
    
    /** Checks if column value is not equal to the result of a scalar [subquery] (`column != (SELECT ...)`).
    */
    infix fun Field<W, TypedColumn<*>>.notEqual(subquery: Subquery) = builder.conditionSubquery(definition.name, "!=", subquery)
    
    
    /** Checks if numeric column value is greater than scalar [subquery] (`column > (SELECT ...)`).
    */
    infix fun Field<W, NumberColumn<*>>.greater(subquery: Subquery) = builder.conditionSubquery(definition.name, ">", subquery)
    
    
    /** Checks if numeric column value is greater than or equal to scalar [subquery] (`column >= (SELECT ...)`).
    */
    infix fun Field<W, NumberColumn<*>>.greaterEqual(subquery: Subquery) = builder.conditionSubquery(definition.name, ">=", subquery)
    
    
    /** Checks if numeric column value is less than scalar [subquery] (`column < (SELECT ...)`).
    */
    infix fun Field<W, NumberColumn<*>>.less(subquery: Subquery) = builder.conditionSubquery(definition.name, "<", subquery)
    
    
    /** Checks if numeric column value is less than or equal to scalar [subquery] (`column <= (SELECT ...)`).
    */
    infix fun Field<W, NumberColumn<*>>.lessEqual(subquery: Subquery) = builder.conditionSubquery(definition.name, "<=", subquery)
    
    
    /** Checks if column value is in the result set of a [subquery] (`column IN (SELECT ...)`).
    */
    infix fun Field<W, TypedColumn<*>>.inSubquery(subquery: Subquery) = builder.conditionSubquery(definition.name, IN, subquery)
    
    
    /** Checks if column value is not in the result set of a [subquery] (`column NOT IN (SELECT ...)`).
    */
    infix fun Field<W, TypedColumn<*>>.notInSubquery(subquery: Subquery) = builder.conditionSubquery(definition.name, NOT_IN, subquery)
    
    
    /** Alias for [inSubquery]. Checks if column value is contained in [subquery] result set.
    */
    infix fun Field<W, TypedColumn<*>>.equalAny(subquery: Subquery) = this inSubquery subquery
    
    
    /** Alias for [notInSubquery]. Checks if column value is not contained in [subquery] result set.
    */
    infix fun Field<W, TypedColumn<*>>.notEqualAny(subquery: Subquery) = this notInSubquery subquery
    
    
    /** Checks if column value is in the result set of a subquery created on [column] (`column IN (SELECT ...)`).
    */
    fun <
        I,
        T,
        O : OrderDsl<I, O>,
        X : ExtraDsl<I>
        > Field<W, TypedColumn<T>>.inSubquery(        column: TableColumn<I, O, X, TypedColumn<T>>,
                                                       extra: X.()->Unit = {},
                                                       where: I.()->Unit = {},
    ) = this inSubquery subquery(column, extra = extra, where = where)
    
    
    /** Checks if column value is not in the result set of a subquery created on [column] (`column NOT IN (SELECT ...)`).
    */
    fun <
        I,
        T,
        O : OrderDsl<I, O>,
        X : ExtraDsl<I>
        > Field<W, TypedColumn<T>>.notInSubquery(     column: TableColumn<I, O, X, TypedColumn<T>>,
                                                       extra: X.()->Unit = {},
                                                       where: I.()->Unit = {},
    ) = this notInSubquery subquery(column, extra = extra, where = where)
    
    
    
    
    // --------------------------------------------------------------------------------------- \\
        
    /** Correlates the selected inner and outer columns. With no projection, selects 1 for EXISTS.
    */
    fun <
        I,
        T,
        O : OrderDsl<I, O>,
        X : ExtraDsl<I>
        > subquery(                         outerColumn: Field<W, TypedColumn<T>>,
                                            innerColumn: TableColumn<I, O, X, TypedColumn<T>>,
                                           selectColumn: ColumnSelector<I, TypedColumn<*>>? = null,
                                                orderBy: O.()->Unit = innerColumn.defaultOrder,
                                                  extra: X.()->Unit = {},
                                                  where: I.()->Unit = {},
    ): Subquery {
        val table = innerColumn.table
        val outer = context.qualifier
        val from = table.name
        val qualifier = if (from.equals(outer, ignoreCase = true)) {
                            if (outer.equals("vk_inner", ignoreCase = true))
                                "vk_inner2"
                            else
                                "vk_inner"
                        } else {
                            from
                        }
        val source = if (qualifier == from) from else "$from AS $qualifier"
        val innerName = table.columnSql(innerColumn.selector)
        val outerName = outerColumn.definition.name
        val projection = selectColumn?.let { table.columnSql(it) } ?: "1"
        
        val predicate = table.predicate(qualifier, where)
        val correlation = WhereDslBase()
        correlation.conditionRaw("$qualifier.$innerName", "=", "$outer.$outerName")
        
        if (predicate.clauses.isNotEmpty()) {
            correlation.clauses += "AND (${predicate.buildStr()})"
            correlation.args += predicate.args
        }
        val result = table.render(
            source = source,
            qualifier = qualifier,
            columns = arrayOf(projection),
            where = correlation,
            orderBy = if (selectColumn == null) ({}) else innerColumn.orderWithFallback(orderBy),
            extra = innerColumn.extraWithLimit(extra),
            ignoreTableOrder = selectColumn == null,
        )
        return Subquery(result.query, result.args)
    }
    
    
    /** Checks row existence between tables correlated on [matchColumn] and [equalTo] (`EXISTS (SELECT 1 FROM ...)`).
    */
    fun <
        I,
        T,
        O : OrderDsl<I, O>,
        X : ExtraDsl<I>
        > exists(                                matchColumn: TableColumn<I, O, X, TypedColumn<T>>,
                                                     equalTo: Field<W, TypedColumn<T>>,
                                                       extra: X.()->Unit = {},
                                                       where: I.()->Unit = {},
    ) = exists(subquery(equalTo, matchColumn, extra = extra, where = where))
    
    
    /** Checks row non-existence between tables correlated on [matchColumn] and [equalTo] (`NOT EXISTS (SELECT 1 FROM ...)`).
    */
    fun <
        I,
        T,
        O : OrderDsl<I, O>,
        X : ExtraDsl<I>
        > notExists(                             matchColumn: TableColumn<I, O, X, TypedColumn<T>>,
                                                     equalTo: Field<W, TypedColumn<T>>,
                                                       extra: X.()->Unit = {},
                                                       where: I.()->Unit = {},
    ) = notExists(subquery(equalTo, matchColumn, extra = extra, where = where))
    
    
    /** Appends an `EXISTS (...)` clause for the given [subquery].
    */
    fun exists(subquery: Subquery) = rawClause("EXISTS (${subquery.query})", *subquery.args)
    
    
    /** Appends a `NOT EXISTS (...)` clause for the given [subquery].
    */
    fun notExists(subquery: Subquery) = rawClause("NOT EXISTS (${subquery.query})", *subquery.args)
    
    
    /** Checks if any rows exist in [table] matching [where] (`EXISTS (SELECT 1 FROM table WHERE ...)`).
    */
    fun <I, O : OrderDsl<I, O>, X : ExtraDsl<I>> exists(               table: DslTable<*, I, O, X>,
                                                                       extra: X.()->Unit = {},
                                                                       where: I.()->Unit = {},
    ) = exists(table.existenceQuery(extra, where))
    
    
    /** Checks if no rows exist in [table] matching [where] (`NOT EXISTS (SELECT 1 FROM table WHERE ...)`).
    */
    fun <I, O : OrderDsl<I, O>, X : ExtraDsl<I>> notExists(            table: DslTable<*, I, O, X>,
                                                                       extra: X.()->Unit = {},
                                                                       where: I.()->Unit = {},
    ) = notExists(table.existenceQuery(extra, where))
    
    
    
    
    // --------------------------------------------------------------------------------------- \\
        
    /** Checks if scalar [Subquery] result is equal to [value] (`(SELECT ...) = ?`).
    */
    infix fun Subquery.equal(value: String) = builder.subqueryCondition(this, "=", value.toWhereArg())
    
    
    /** Checks if scalar [Subquery] result is equal to [value] (`(SELECT ...) = ?`).
    */
    infix fun Subquery.equal(value: Boolean) = builder.subqueryCondition(this, "=", value.toWhereArg())
    
    
    /** Checks if scalar [Subquery] result is equal to numeric [value] (`(SELECT ...) = ?`).
    */
    infix fun Subquery.equal(value: Number) = builder.subqueryCondition(this, "=", value.toString())
    
    
    /** Checks if scalar [Subquery] result is not equal to [value] (`(SELECT ...) != ?`).
    */
    infix fun Subquery.notEqual(value: String) = builder.subqueryCondition(this, "!=", value.toWhereArg())
    
    
    /** Checks if scalar [Subquery] result is not equal to [value] (`(SELECT ...) != ?`).
    */
    infix fun Subquery.notEqual(value: Boolean) = builder.subqueryCondition(this, "!=", value.toWhereArg())
    
    
    /** Checks if scalar [Subquery] result is not equal to numeric [value] (`(SELECT ...) != ?`).
    */
    infix fun Subquery.notEqual(value: Number) = builder.subqueryCondition(this, "!=", value.toString())
    
    
    /** Checks if scalar [Subquery] result is greater than numeric [value] (`(SELECT ...) > ?`).
    */
    infix fun Subquery.greater(value: Number) = builder.subqueryCondition(this, ">", value.toString())
    
    
    /** Checks if scalar [Subquery] result is greater than or equal to numeric [value] (`(SELECT ...) >= ?`).
    */
    infix fun Subquery.greaterEqual(value: Number) = builder.subqueryCondition(this, ">=", value.toString())
    
    
    /** Checks if scalar [Subquery] result is less than numeric [value] (`(SELECT ...) < ?`).
    */
    infix fun Subquery.less(value: Number) = builder.subqueryCondition(this, "<", value.toString())
    
    
    /** Checks if scalar [Subquery] result is less than or equal to numeric [value] (`(SELECT ...) <= ?`).
    */
    infix fun Subquery.lessEqual(value: Number) = builder.subqueryCondition(this, "<=", value.toString())
    
    
    /** Compares two scalar subqueries for equality (`(SELECT 1) = (SELECT 2)`).
    */
    infix fun Subquery.equal(other: Subquery) = builder.subqueryConditionSubquery(this, "=", other)
    
    
    /** Compares two scalar subqueries for inequality (`(SELECT 1) != (SELECT 2)`).
    */
    infix fun Subquery.notEqual(other: Subquery) = builder.subqueryConditionSubquery(this, "!=", other)
    
    
    /** Compares scalar subquery against a column for equality (`(SELECT ...) = col`).
    */
    infix fun Subquery.equalCol(other: Field<W, *>) = builder.subqueryConditionRaw(this, "=", other.definition.name)
    
    
    /** Compares scalar subquery against a column for inequality (`(SELECT ...) != col`).
    */
    infix fun Subquery.notEqualCol(other: Field<W, *>) = builder.subqueryConditionRaw(this, "!=", other.definition.name)
    
    
    /** Checks if scalar subquery is greater than a column (`(SELECT ...) > col`).
    */
    infix fun Subquery.greaterCol(other: Field<W, *>) = builder.subqueryConditionRaw(this, ">", other.definition.name)
    
    
    /** Checks if scalar subquery is greater than or equal to a column (`(SELECT ...) >= col`).
    */
    infix fun Subquery.greaterEqualCol(other: Field<W, *>) = builder.subqueryConditionRaw(this, ">=", other.definition.name)
    
    
    /** Checks if scalar subquery is less than a column (`(SELECT ...) < col`).
    */
    infix fun Subquery.lessCol(other: Field<W, *>) = builder.subqueryConditionRaw(this, "<", other.definition.name)
    
    
    /** Checks if scalar subquery is less than or equal to a column (`(SELECT ...) <= col`).
    */
    infix fun Subquery.lessEqualCol(other: Field<W, *>) = builder.subqueryConditionRaw(this, "<=", other.definition.name)
}
