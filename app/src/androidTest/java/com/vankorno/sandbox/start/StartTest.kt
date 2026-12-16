package com.vankorno.sandbox.start

import androidx.test.filters.MediumTest
import com.vankorno.sandbox.BaseAndroidTest
import com.vankorno.sandbox._entities.EntityMeta
import com.vankorno.vankornodb.api.DbRuntime.dbh
import com.vankorno.vankornodb.core.data.DbConstants.EntityVersionTableName
import com.vankorno.vankornodb.dbManagement.migration.data.EntityVersion
import com.vankorno.vankornodb.dbManagement.migration.data._EntityVersion
import com.vankorno.vankornodb.get.getFirstEntity
import com.vankorno.vankornodb.get.tableExists
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

private val VersionsTable = _EntityVersion.tableNamed(EntityVersionTableName)

@MediumTest
class StartTest() : BaseAndroidTest() {
    
    @Test
    fun versionTableCreated() {
        assertTrue(dbh.tableExists(EntityVersionTableName))
    }
    
    @Test
    fun rowCreated() {
        val firstRow = dbh.getFirstEntity(VersionsTable)
        assertTrue(firstRow != null)
    }
    
    @Test
    fun correctVersionVals() {
        val firstRow = dbh.getFirstEntity(VersionsTable, default = EntityVersion())
        
        val target = EntityVersion(
            name = EntityMeta.TestEntt.dbRowName,
            version = 3,
            id = 1
        )
        assertEquals(firstRow.name, target.name)
        assertEquals(firstRow.version, target.version)
        assertEquals(firstRow.id, target.id)
    }
    
    
    
    
}
