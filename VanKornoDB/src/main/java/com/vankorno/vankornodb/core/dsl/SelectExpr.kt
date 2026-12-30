/* SPDX-License-Identifier: MPL-2.0 */
package com.vankorno.vankornodb.core.dsl

import com.vankorno.vankornodb.dbManagement.data.TypedColumn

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


/** Function type alias for a column selection lambda on receiver scope [W].
*/
typealias ColumnSelector<W, C> = W.()->SelectExpr<W, C>
