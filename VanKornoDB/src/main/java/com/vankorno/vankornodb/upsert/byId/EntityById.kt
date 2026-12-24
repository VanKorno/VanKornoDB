/* SPDX-License-Identifier: MPL-2.0 */
package com.vankorno.vankornodb.upsert.byId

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
import com.vankorno.vankornodb.get.id.getNextIDs
import com.vankorno.vankornodb.misc.wLog


/** Updates the row matching [id] with [entity], or inserts [entity] when no row matches.
 * When [id] is less than 1, inserts [entity] with a newly assigned ID.
 * Returns the upserted row ID, or -1 on failure.
 */
fun <
    T : DbEntity,
    W : WhereDsl<W>,
    O : OrderDsl<W, O>,
    X : ExtraDsl<W>
    > Dbh.upsertEntityById(                                     id: Long,
                                                             table: DslTable<TableInfo<T>, W, O, X>,
                                                            entity: T,
): Long = readWrite(-1L, "upsertEntityById") { db ->
    db.upsertEntityById(id = id, table = table, entity = entity)
}

/** Updates the row matching [id] with [entity], or inserts [entity] when no row matches.
 * When [id] is less than 1, inserts [entity] with a newly assigned ID.
 * Returns the upserted row ID, or -1 on failure.
 */
fun <
    T : DbEntity,
    W : WhereDsl<W>,
    O : OrderDsl<W, O>,
    X : ExtraDsl<W>
    > SQLiteDatabase.upsertEntityById(                          id: Long,
                                                             table: DslTable<TableInfo<T>, W, O, X>,
                                                            entity: T,
): Long {
    if (id < 1L) {
        val target = if (entity.id >= 1L)
                         table.info.schema.withId(entity, id)
                     else
                         entity
        return addEntity(table, target) //\/\/\/\/\/\
    }
    val target = if (entity.id != id) table.info.schema.withId(entity, id) else entity
    val cv = toContentValues(target, table.info.schema)
    if (cv.size() == 0) return -1L //\/\/\/\/\/\
    
    cv.put(_ID, id)
    
    val predicate = table.where { Id equal id }
    val updatedRowCount = update(table.name, cv, predicate.query, predicate.args)
    if (updatedRowCount > 0) return id //\/\/\/\/\/\
    
    val rowId = insert(table.name, null, cv)
    if (rowId == -1L) {
        // region LOG
            wLog("upsertEntityById() FAILED to insert entity: $target")
        // endregion
    }
    return rowId
}



/** Updates the row matching [entity]'s ID with [entity], or inserts [entity] when no row matches.
 * When [entity]'s ID is less than 1, inserts [entity] with a newly assigned ID.
 * Returns the upserted row ID, or -1 on failure.
 */
fun <
    T : DbEntity,
    W : WhereDsl<W>,
    O : OrderDsl<W, O>,
    X : ExtraDsl<W>
    > Dbh.upsertEntityById(                                  table: DslTable<TableInfo<T>, W, O, X>,
                                                            entity: T,
): Long = upsertEntityById(id = entity.id, table = table, entity = entity)

/** Updates the row matching [entity]'s ID with [entity], or inserts [entity] when no row matches.
 * When [entity]'s ID is less than 1, inserts [entity] with a newly assigned ID.
 * Returns the upserted row ID, or -1 on failure.
 */
fun <
    T : DbEntity,
    W : WhereDsl<W>,
    O : OrderDsl<W, O>,
    X : ExtraDsl<W>
    > SQLiteDatabase.upsertEntityById(                       table: DslTable<TableInfo<T>, W, O, X>,
                                                            entity: T,
): Long = upsertEntityById(id = entity.id, table = table, entity = entity)



/** Upserts [entities] by each entity's ID, assigning new IDs to entries whose IDs are less than 1.
 * Explicit positive IDs in the batch are reserved before allocating any new IDs.
 * Returns the row IDs in input order, with -1 for each failed insert.
 */
fun <
    T : DbEntity,
    W : WhereDsl<W>,
    O : OrderDsl<W, O>,
    X : ExtraDsl<W>
    > Dbh.upsertEntitiesById(                                table: DslTable<TableInfo<T>, W, O, X>,
                                                          entities: List<T>,
): List<Long> = readWrite(emptyList(), "upsertEntitiesById") { db ->
    db.upsertEntitiesById(table, entities)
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
    > SQLiteDatabase.upsertEntitiesById(                     table: DslTable<TableInfo<T>, W, O, X>,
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
            val assignedId = newIDs.next()
            val modified = table.info.schema.withId(entity, assignedId)
            val cv = toContentValues(modified, table.info.schema)
            if (cv.size() == 0) return@map -1L //\/\/\/\/\/\
            
            cv.put(_ID, assignedId)
            val rowId = insert(table.name, null, cv)
            if (rowId == -1L) {
                // region LOG
                    wLog("upsertEntitiesById() FAILED to insert entity: $modified")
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
                    wLog("upsertEntitiesById() FAILED to insert entity: $entity")
                // endregion
            }
            rowId
        }
    }
}



/** Vararg overload of [upsertEntitiesById]. Returns row IDs in input order.
 */
fun <
    T : DbEntity,
    W : WhereDsl<W>,
    O : OrderDsl<W, O>,
    X : ExtraDsl<W>
    > Dbh.upsertEntitiesById(                                table: DslTable<TableInfo<T>, W, O, X>,
                                                   vararg entities: T,
): List<Long> = upsertEntitiesById(table, entities.toList())

/** Vararg overload of [upsertEntitiesById]. Returns row IDs in input order.
 */
fun <
    T : DbEntity,
    W : WhereDsl<W>,
    O : OrderDsl<W, O>,
    X : ExtraDsl<W>
    > SQLiteDatabase.upsertEntitiesById(                     table: DslTable<TableInfo<T>, W, O, X>,
                                                   vararg entities: T,
): List<Long> = upsertEntitiesById(table, entities.toList())
