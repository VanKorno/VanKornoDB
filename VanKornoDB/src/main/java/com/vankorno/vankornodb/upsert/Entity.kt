/* SPDX-License-Identifier: MPL-2.0 */
package com.vankorno.vankornodb.upsert

import android.database.sqlite.SQLiteDatabase
import com.vankorno.vankornodb.add.addEntity
import com.vankorno.vankornodb.add.addEntityWithoutIdCheck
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
import com.vankorno.vankornodb.get.id.getNextIDs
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




/** Updates the row matching [entity]'s ID with [entity], or inserts [entity] when no row matches.
 * Assigns a new ID on insert when [entity]'s ID is less than 1.
 * Returns the upserted row ID, or -1 on failure.
 */
fun <
    T : DbEntity,
    W : WhereDsl<W>,
    O : OrderDsl<W, O>,
    X : ExtraDsl<W>
    > Dbh.upsertEntity(                                      table: DslTable<TableInfo<T>, W, O, X>,
                                                            entity: T,
): Long = readWrite(-1L, "upsertEntity") { db ->
    db.upsertEntity(table = table, entity = entity)
}


/** Updates the row matching [entity]'s ID with [entity], or inserts [entity] when no row matches.
 * Assigns a new ID on insert when [entity]'s ID is less than 1.
 * Returns the upserted row ID, or -1 on failure.
 */
fun <
    T : DbEntity,
    W : WhereDsl<W>,
    O : OrderDsl<W, O>,
    X : ExtraDsl<W>
    > SQLiteDatabase.upsertEntity(                           table: DslTable<TableInfo<T>, W, O, X>,
                                                            entity: T,
): Long {
    if (entity.id < 1L) return addEntity(table, entity) //\/\/\/\/\/\
    
    val cv = toContentValues(entity, table.info.schema)
    if (cv.size() == 0) return -1L //\/\/\/\/\/\
    
    val predicate = table.where { Id equal entity.id }
    val updatedRowCount = update(table.name, cv, predicate.query, predicate.args)
    if (updatedRowCount > 0) return entity.id //\/\/\/\/\/\
    
    val rowId = insert(table.name, null, cv)
    if (rowId == -1L) {
        // region LOG
            wLog("upsertEntity() FAILED to insert entity: $entity")
        // endregion
    }
    return rowId
}




/** Upserts [entities] by each entity's ID, assigning new IDs to entries whose IDs are less than 1.
 * Explicit positive IDs in the batch are reserved before allocating any new IDs.
 * Returns the row IDs in input order, with -1 for each failed insert.
 */
fun <
    T : DbEntity,
    W : WhereDsl<W>,
    O : OrderDsl<W, O>,
    X : ExtraDsl<W>
    > Dbh.upsertEntities(                                    table: DslTable<TableInfo<T>, W, O, X>,
                                                          entities: List<T>,
): List<Long> = readWrite(emptyList(), "upsertEntities") { db ->
    db.upsertEntities(table, entities)
}


/** Upserts [entities] by each entity's ID, assigning new IDs to entries whose IDs are less than 1.
 * Explicit positive IDs in the batch are reserved before allocating any new IDs.
 * Returns the row IDs in input order, with -1 for each failed insert.
 */
fun <
    T : DbEntity,
    W : WhereDsl<W>,
    O : OrderDsl<W, O>,
    X : ExtraDsl<W>
    > SQLiteDatabase.upsertEntities(                         table: DslTable<TableInfo<T>, W, O, X>,
                                                          entities: List<T>,
): List<Long> {
    if (entities.isEmpty()) return emptyList() //\/\/\/\/\/\
    
    val newIDs = getNextIDs(
        table = table,
        count = entities.count { it.id < 1L },
        reservedIDs = entities.filter { it.id > 0L }.map { it.id }.toSet(),
    ).iterator()
    
    return entities.map { entity ->
        if (entity.id < 1L) {
            val modified = table.info.schema.withId(entity, newIDs.next())
            val rowId = addEntityWithoutIdCheck(table, modified)
            if (rowId == -1L) {
                // region LOG
                    wLog("upsertEntities() FAILED to insert entity: $modified")
                // endregion
            }
            rowId
        } else {
            val cv = toContentValues(entity, table.info.schema)
            if (cv.size() == 0) return@map -1L //\/\/\/\/\/\
            
            val predicate = table.where { Id equal entity.id }
            val updatedRowCount = update(table.name, cv, predicate.query, predicate.args)
            if (updatedRowCount > 0) return@map entity.id //\/\/\/\/\/\
            
            val rowId = insert(table.name, null, cv)
            if (rowId == -1L) {
                // region LOG
                    wLog("upsertEntities() FAILED to insert entity: $entity")
                // endregion
            }
            rowId
        }
    }
}




/** Vararg overload of [upsertEntities]. Returns row IDs in input order.
 */
fun <
    T : DbEntity,
    W : WhereDsl<W>,
    O : OrderDsl<W, O>,
    X : ExtraDsl<W>
    > Dbh.upsertEntities(                                    table: DslTable<TableInfo<T>, W, O, X>,
                                                   vararg entities: T,
): List<Long> = upsertEntities(table, entities.toList())


/** Vararg overload of [upsertEntities]. Returns row IDs in input order.
 */
fun <
    T : DbEntity,
    W : WhereDsl<W>,
    O : OrderDsl<W, O>,
    X : ExtraDsl<W>
    > SQLiteDatabase.upsertEntities(                         table: DslTable<TableInfo<T>, W, O, X>,
                                                   vararg entities: T,
): List<Long> = upsertEntities(table, entities.toList())
