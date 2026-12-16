/* SPDX-License-Identifier: MPL-2.0 */
package com.vankorno.vankornodb.dbManagement.migration

import android.database.sqlite.SQLiteDatabase
import com.vankorno.vankornodb.api.migrateMultiStep
import com.vankorno.vankornodb.core.data.DbConstants.EntityVersion
import com.vankorno.vankornodb.core.data.DbConstants.EntityVersionTableName
import com.vankorno.vankornodb.core.data.DbConstants._Name
import com.vankorno.vankornodb.dbManagement.data.BaseEntityMeta
import com.vankorno.vankornodb.get.noty.getIntNoty
import com.vankorno.vankornodb.misc.dLog
import com.vankorno.vankornodb.misc.eLog
import com.vankorno.vankornodb.set.noty.setNoty

abstract class DbMigratorInternal(                               val db: SQLiteDatabase,
                                              private val allEntityMeta: Collection<BaseEntityMeta>,
) {
    /**
     * Automatically migrate all entities limited to a single table
     * (those with a non-null [BaseEntityMeta.limitedToTable]).
     */
    fun migrateSingleTableEntities() {
        // region LOG
            dLog("migrateSingleTableEntities() runs")
        // endregion
        for (entity in allEntityMeta) {
            if (entity.limitedToTable != null)
                migrateSingleTableEntity(entity)
        }
    }
    
    
    /**
     * Migrate one entity limited to a single table.
     * (with a non-null [BaseEntityMeta.limitedToTable]).
     */
    fun migrateSingleTableEntity(                                        entityMeta: BaseEntityMeta
    ) {
        val oldVer = db.getIntNoty(EntityVersionTableName, EntityVersion, _Name, entityMeta.dbRowName)
        val newVer = entityMeta.currVersion
        val table = entityMeta.limitedToTable ?: return //\/\/\
        if (oldVer < 1 || newVer < 1) {
            // region LOG
                eLog("migrateSingleTableEntity(): Invalid version detected for table $table (oldVer = $oldVer, newVer = $newVer). Aborting migration.")
            // endregion
            return //\/\/\/\/\/\
        }
        // region LOG
        if (oldVer != newVer)
            dLog("Migrating $table. oldVer = $oldVer, newVer = $newVer")
        // endregion
        db.migrateMultiStep(table, oldVer, entityMeta)
        
        db.setNoty(newVer, EntityVersionTableName, EntityVersion, _Name, entityMeta.dbRowName)
    }
    
    
    
    /**
     * Migrate multiple tables that use the same entity.
     */
    fun migrateTables(                                                  tables: List<String>,
                                                                    entityMeta: BaseEntityMeta,
                                                              doAfterEachTable: (String)->Unit = {},
    ) {
        if (tables.isEmpty()) {
            // region LOG
                dLog("migrateTables() did not receive any tables. Returns without doing anything.")
            // endregion
            return //\/\/\/\/\/\
        }
        val dbRowName = entityMeta.dbRowName
        // region LOG
            dLog("migrateTables(): Migrating tables that use the $dbRowName entity...")
        // endregion
        val oldVer = db.getIntNoty(EntityVersionTableName, EntityVersion, _Name, dbRowName)
        val newVer = entityMeta.currVersion
        if (oldVer < 1 || newVer < 1) {
            // region LOG
                eLog("migrateTables(): Invalid version detected for entity $dbRowName (oldVer = $oldVer, newVer = $newVer). Aborting migration.")
            // endregion
            return //\/\/\/\/\/\
        }
        
        for (tableName in tables) {
            migrateTable(tableName, oldVer, entityMeta, doAfterEachTable)
        }
        // region LOG
            dLog("migrateTables(): Finished migrating $dbRowName tables. Setting the new entity version ($newVer)...")
        // endregion
        db.setNoty(newVer, EntityVersionTableName, EntityVersion, _Name, dbRowName)
    }
    
    
    fun migrateTable(                                                    table: String,
                                                                        oldVer: Int,
                                                                    entityMeta: BaseEntityMeta,
                                                              doAfterEachTable: (String)->Unit = {},
    ) {
        val newVer = entityMeta.currVersion
        if (oldVer < 1 || newVer < 1) {
            // region LOG
                eLog("migrateTable(): Invalid version detected for table $table (oldVer = $oldVer, newVer = $newVer). Aborting migration.")
            // endregion
            return //\/\/\/\/\/\
        }
        db.migrateMultiStep(table, oldVer, entityMeta)
        
        doAfterEachTable(table)
    }
    
    
    
    
    
    
    
    
}
