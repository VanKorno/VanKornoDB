/* SPDX-License-Identifier: MPL-2.0 */
package com.vankorno.vankornodb.get

import android.database.sqlite.SQLiteDatabase
import com.vankorno.vankornodb.api.Dbh
import com.vankorno.vankornodb.core.dsl.ExtraDsl
import com.vankorno.vankornodb.core.dsl.OrderDsl
import com.vankorno.vankornodb.core.dsl.TableColPair
import com.vankorno.vankornodb.core.dsl.TableColumn
import com.vankorno.vankornodb.core.dsl.TableColumns
import com.vankorno.vankornodb.dbManagement.data.TypedColumn
import com.vankorno.vankornodb.get.internal.getTypedVal

/** Retrieves a pair of values from a column pair projection of the first matching row.
 * Returns null if no row matches or if values cannot be read.
 */
inline fun <
    W,
    O : OrderDsl<W, O>,
    X : ExtraDsl<W>,
    reified A,
    reified B
    > Dbh.getPair(                                             colPair: TableColPair<W, O, X, A, B>,
                                                      noinline orderBy: O.()->Unit = colPair.defaultOrder,
                                                        noinline extra: X.()->Unit = {},
                                                        noinline where: W.()->Unit = {},
): Pair<A, B>? = read(null, "getPair") { db ->
    db.getPair(colPair, orderBy, extra, where)
}

/** Retrieves a pair of values from a column pair projection of the first matching row.
 * Returns null if no row matches or if values cannot be read.
 */
inline fun <
    W,
    O : OrderDsl<W, O>,
    X : ExtraDsl<W>,
    reified A,
    reified B
    > SQLiteDatabase.getPair(                                  colPair: TableColPair<W, O, X, A, B>,
                                                      noinline orderBy: O.()->Unit = colPair.defaultOrder,
                                                        noinline extra: X.()->Unit = {},
                                                        noinline where: W.()->Unit = {},
): Pair<A, B>? = getPair(colPair as TableColumns<W, O, X, *>, orderBy, extra, where)




/** Retrieves a pair of values from two specified columns of the first matching row.
 * Returns null if no row matches or if values cannot be read.
 */
inline fun <
    W,
    O : OrderDsl<W, O>,
    X : ExtraDsl<W>,
    reified A,
    reified B
    > Dbh.getPair(                                                colA: TableColumn<W, O, X, TypedColumn<A>>,
                                                                  colB: TableColumn<W, O, X, TypedColumn<B>>,
                                                      noinline orderBy: O.()->Unit = colA.defaultOrder,
                                                        noinline extra: X.()->Unit = {},
                                                        noinline where: W.()->Unit = {},
): Pair<A, B>? = read(null, "getPair") { db ->
    db.getPair(colA, colB, orderBy, extra, where)
}

/** Retrieves a pair of values from two specified columns of the first matching row.
 * Returns null if no row matches or if values cannot be read.
 */
inline fun <
    W,
    O : OrderDsl<W, O>,
    X : ExtraDsl<W>,
    reified A,
    reified B
    > SQLiteDatabase.getPair(                                     colA: TableColumn<W, O, X, TypedColumn<A>>,
                                                                  colB: TableColumn<W, O, X, TypedColumn<B>>,
                                                          noinline orderBy: O.()->Unit = colA.defaultOrder,
                                                            noinline extra: X.()->Unit = {},
                                                            noinline where: W.()->Unit = {},
): Pair<A, B>? {
    val columns = TableColumns(colA.table, arrayOf(colA.selector, colB.selector), colA.defaultOrder)
    return getPair(columns, orderBy, extra, where)
}




/** Retrieves a pair of values from the first matching row using a 2-column projection.
 * Returns null if no row matches or if values cannot be read.
 */
inline fun <
    W,
    O : OrderDsl<W, O>,
    X : ExtraDsl<W>,
    reified A,
    reified B
    > Dbh.getPair(                                             columns: TableColumns<W, O, X, *>,
                                                      noinline orderBy: O.()->Unit = columns.defaultOrder,
                                                        noinline extra: X.()->Unit = {},
                                                        noinline where: W.()->Unit = {},
): Pair<A, B>? = read(null, "getPair") { db ->
    db.getPair(columns, orderBy, extra, where)
}

/** Retrieves a pair of values from the first matching row using a 2-column projection.
 * Returns null if no row matches or if values cannot be read.
 */
inline fun <
    W,
    O : OrderDsl<W, O>,
    X : ExtraDsl<W>,
    reified A,
    reified B
    > SQLiteDatabase.getPair(                                  columns: TableColumns<W, O, X, *>,
                                                      noinline orderBy: O.()->Unit = columns.defaultOrder,
                                                        noinline extra: X.()->Unit = {},
                                                        noinline where: W.()->Unit = {},
): Pair<A, B>? = useCursor(
    columns, orderBy = orderBy, where = where,
    extra = {
        extra()
        limit = 1
    }
) { cursor ->
    if (!cursor.moveToFirst()) return@useCursor null //\/\/\/\/\/\
    
    val valA = cursor.getTypedVal<A>(0) ?: return@useCursor null //\/\/\/\/\/\
    val valB = cursor.getTypedVal<B>(1) ?: return@useCursor null //\/\/\/\/\/\
    valA to valB
}




/** Retrieves a list of value pairs from a column pair projection for all matching rows.
 */
inline fun <
    W,
    O : OrderDsl<W, O>,
    X : ExtraDsl<W>,
    reified A,
    reified B
    > Dbh.getPairs(                                            colPair: TableColPair<W, O, X, A, B>,
                                                      noinline orderBy: O.()->Unit = colPair.defaultOrder,
                                                        noinline extra: X.()->Unit = {},
                                                        noinline where: W.()->Unit = {},
): List<Pair<A, B>> = read(emptyList(), "getPairs") { db ->
    db.getPairs(colPair, orderBy, extra, where)
}

/** Retrieves a list of value pairs from a column pair projection for all matching rows.
 */
inline fun <
    W,
    O : OrderDsl<W, O>,
    X : ExtraDsl<W>,
    reified A,
    reified B
    > SQLiteDatabase.getPairs(                                 colPair: TableColPair<W, O, X, A, B>,
                                                      noinline orderBy: O.()->Unit = colPair.defaultOrder,
                                                        noinline extra: X.()->Unit = {},
                                                        noinline where: W.()->Unit = {},
): List<Pair<A, B>> = getPairs(colPair as TableColumns<W, O, X, *>, orderBy, extra, where)




/** Retrieves a list of value pairs from two specified columns for all matching rows.
 */
inline fun <
    W,
    O : OrderDsl<W, O>,
    X : ExtraDsl<W>,
    reified A,
    reified B
    > Dbh.getPairs(                                               colA: TableColumn<W, O, X, TypedColumn<A>>,
                                                                  colB: TableColumn<W, O, X, TypedColumn<B>>,
                                                      noinline orderBy: O.()->Unit = colA.defaultOrder,
                                                        noinline extra: X.()->Unit = {},
                                                        noinline where: W.()->Unit = {},
): List<Pair<A, B>> = read(emptyList(), "getPairs") { db ->
    db.getPairs(colA, colB, orderBy, extra, where)
}

/** Retrieves a list of value pairs from two specified columns for all matching rows.
 */
inline fun <
    W,
    O : OrderDsl<W, O>,
    X : ExtraDsl<W>,
    reified A,
    reified B
    > SQLiteDatabase.getPairs(                                    colA: TableColumn<W, O, X, TypedColumn<A>>,
                                                                  colB: TableColumn<W, O, X, TypedColumn<B>>,
                                                          noinline orderBy: O.()->Unit = colA.defaultOrder,
                                                            noinline extra: X.()->Unit = {},
                                                            noinline where: W.()->Unit = {},
): List<Pair<A, B>> {
    val columns = TableColumns(colA.table, arrayOf(colA.selector, colB.selector), colA.defaultOrder)
    return getPairs(columns, orderBy, extra, where)
}




/** Retrieves a list of value pairs using a 2-column projection for all matching rows.
 */
inline fun <
    W,
    O : OrderDsl<W, O>,
    X : ExtraDsl<W>,
    reified A,
    reified B
    > Dbh.getPairs(                                            columns: TableColumns<W, O, X, *>,
                                                      noinline orderBy: O.()->Unit = columns.defaultOrder,
                                                        noinline extra: X.()->Unit = {},
                                                        noinline where: W.()->Unit = {},
): List<Pair<A, B>> = read(emptyList(), "getPairs") { db ->
    db.getPairs(columns, orderBy, extra, where)
}

/** Retrieves a list of value pairs using a 2-column projection for all matching rows.
 */
inline fun <
    W,
    O : OrderDsl<W, O>,
    X : ExtraDsl<W>,
    reified A,
    reified B
    > SQLiteDatabase.getPairs(                                 columns: TableColumns<W, O, X, *>,
                                                      noinline orderBy: O.()->Unit = columns.defaultOrder,
                                                        noinline extra: X.()->Unit = {},
                                                        noinline where: W.()->Unit = {},
): List<Pair<A, B>> = useCursor(columns, orderBy = orderBy, extra = extra, where = where) { cursor ->
    if (!cursor.moveToFirst()) return@useCursor emptyList() //\/\/\/\/\/\
    
    val list = ArrayList<Pair<A, B>>(cursor.count)
    do {
        val valA = cursor.getTypedVal<A>(0) ?: continue //\/\/\
        val valB = cursor.getTypedVal<B>(1) ?: continue //\/\/\
        list += valA to valB
    } while (cursor.moveToNext())
    
    list
}
