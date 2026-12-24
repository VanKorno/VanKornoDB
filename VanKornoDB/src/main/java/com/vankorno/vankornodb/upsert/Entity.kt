/* SPDX-License-Identifier: MPL-2.0 */
package com.vankorno.vankornodb.upsert

import android.database.sqlite.SQLiteDatabase
import com.vankorno.vankornodb.add.addEntity
import com.vankorno.vankornodb.api.DbEntity
import com.vankorno.vankornodb.api.Dbh
import com.vankorno.vankornodb.api.toContentValues
import com.vankorno.vankornodb.core.data.DbConstants._ID
import com.vankorno.vankornodb.core.dsl.DslTable
import com.vankorno.vankornodb.core.dsl.ExtraDsl
import com.vankorno.vankornodb.core.dsl.OrderDsl
import com.vankorno.vankornodb.core.dsl.WhereDsl
import com.vankorno.vankornodb.dbManagement.data.TableInfo
import com.vankorno.vankornodb.get.hasRows
import com.vankorno.vankornodb.misc.wLog


/** Updates matching rows with [entity], or inserts [entity] when no rows match [where].
 * Assigns a new ID on insert when [entity]'s ID is less than 1, and preserves existing row IDs on update when [entity]'s ID is less than 1.
 * Returns the number of updated rows, 1 if inserted, or 0 on failure.
 */
fun <
    T : DbEntity,
    W : WhereDsl<W>,
    O : OrderDsl<W, O>,
    X : ExtraDsl<W>
    > Dbh.upsertEntity(                                      table: DslTable<TableInfo<T>, W, O, X>,
                                                            entity: T,
                                                             where: W.()->Unit,
): Int = readWrite(0, "upsertEntity") { db ->
    db.upsertEntity(table = table, entity = entity, where = where)
}


/** Updates matching rows with [entity], or inserts [entity] when no rows match [where].
 * Assigns a new ID on insert when [entity]'s ID is less than 1, and preserves existing row IDs on update when [entity]'s ID is less than 1.
 * Returns the number of updated rows, 1 if inserted, or 0 on failure.
 */
fun <
    T : DbEntity,
    W : WhereDsl<W>,
    O : OrderDsl<W, O>,
    X : ExtraDsl<W>
    > SQLiteDatabase.upsertEntity(                           table: DslTable<TableInfo<T>, W, O, X>,
                                                            entity: T,
                                                             where: W.()->Unit,
): Int {
    val cv = toContentValues(entity, table.info.schema)
    if (entity.id < 1L)
        cv.remove(_ID)
    
    if (cv.size() == 0) {
        if (hasRows(table, where = where)) return 0 //\/\/\/\/\/\
        return if (addEntity(table, entity) != -1L) 1 else 0 //\/\/\/\/\/\
    }
    
    val predicate = table.where(where)
    val updatedRowCount = update(table.name, cv, predicate.query, predicate.args)
    if (updatedRowCount > 1) {
        // region LOG
            wLog("upsertEntity: $updatedRowCount rows updated in '${table.name}'. You may want to set more specific conditions if you want to update a single row.")
        // endregion
    }
    if (updatedRowCount > 0) return updatedRowCount //\/\/\/\/\/\
    
    val rowId = addEntity(table, entity)
    return if (rowId != -1L) 1 else 0
}
