/* SPDX-License-Identifier: MPL-2.0 */
package com.vankorno.vankornodb.get.id

import android.database.sqlite.SQLiteDatabase
import com.vankorno.vankornodb.api.Dbh
import com.vankorno.vankornodb.core.dsl.ExtraDsl
import com.vankorno.vankornodb.core.dsl.OrderDsl
import com.vankorno.vankornodb.core.dsl.TableColPair
import com.vankorno.vankornodb.core.dsl.WhereDsl
import com.vankorno.vankornodb.get.getPair
import com.vankorno.vankornodb.get.getPairs

/** Retrieves a pair of values from a column pair projection for the row with passed [id].
 * Returns null if no row matches or if values cannot be read.
 */
inline fun <
    W : WhereDsl<W>,
    O : OrderDsl<W, O>,
    X : ExtraDsl<W>,
    reified A,
    reified B
    > Dbh.getPairById(                                          id: Long,
                                                           colPair: TableColPair<W, O, X, A, B>,
): Pair<A, B>? = getPair(colPair) { Id equal id }

/** Retrieves a pair of values from a column pair projection for the row with passed [id].
 * Returns null if no row matches or if values cannot be read.
 */
inline fun <
    W : WhereDsl<W>,
    O : OrderDsl<W, O>,
    X : ExtraDsl<W>,
    reified A,
    reified B
    > SQLiteDatabase.getPairById(                               id: Long,
                                                           colPair: TableColPair<W, O, X, A, B>,
): Pair<A, B>? = getPair(colPair) { Id equal id }




/** Retrieves a list of value pairs from a column pair projection for rows matching passed [ids].
 */
inline fun <
    W : WhereDsl<W>,
    O : OrderDsl<W, O>,
    X : ExtraDsl<W>,
    reified A,
    reified B
    > Dbh.getPairsByIds(                                       ids: List<Long>,
                                                           colPair: TableColPair<W, O, X, A, B>,
                                                  noinline orderBy: O.()->Unit = colPair.defaultOrder,
): List<Pair<A, B>> = getPairs(colPair, orderBy = orderBy) { Id equalAny ids }

/** Retrieves a list of value pairs from a column pair projection for rows matching passed [ids].
 */
inline fun <
    W : WhereDsl<W>,
    O : OrderDsl<W, O>,
    X : ExtraDsl<W>,
    reified A,
    reified B
    > SQLiteDatabase.getPairsByIds(                            ids: List<Long>,
                                                           colPair: TableColPair<W, O, X, A, B>,
                                                  noinline orderBy: O.()->Unit = colPair.defaultOrder,
): List<Pair<A, B>> = getPairs(colPair, orderBy = orderBy) { Id equalAny ids }
