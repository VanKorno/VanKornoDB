package com.vankorno.sandbox.upsert

import androidx.test.filters.MediumTest
import com.vankorno.sandbox.BaseAndroidTest
import com.vankorno.sandbox._entities.testEntity.TestEntity
import com.vankorno.sandbox._entities.testEntity._TestEntity
import com.vankorno.vankornodb.add.addEntities
import com.vankorno.vankornodb.add.addEntity
import com.vankorno.vankornodb.api.DbRuntime.dbh
import com.vankorno.vankornodb.delete.clearTable
import com.vankorno.vankornodb.get.getEntities
import com.vankorno.vankornodb.get.getEntity
import com.vankorno.vankornodb.get.getRowCount
import com.vankorno.vankornodb.get.id.getEntityById
import com.vankorno.vankornodb.newTable.createTable
import com.vankorno.vankornodb.upsert.upsertEntities
import com.vankorno.vankornodb.upsert.upsertEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

private const val TableName = "UpsertEntityTestTable"
private val Table = _TestEntity.tableNamed(TableName)

@MediumTest
class UpsertEntityTest : BaseAndroidTest() {
    
    @Before
    fun setupTable() {
        dbh.createTable(Table)
        dbh.clearTable(Table)
    }
    
    
    @Test
    fun upsertEntityWithWhereInsertsWithNewIdWhenNoMatch() {
        val insertedCount = dbh.upsertEntity(
            Table,
            TestEntity(name = "Arthur", int1 = 10, str1 = "king"),
        ) {
            Name equal "Arthur"
        }
        
        assertEquals(1, insertedCount)
        assertEquals(1, dbh.getRowCount(Table))
        
        val stored = dbh.getEntity(Table) { Name equal "Arthur" }
        assertNotNull(stored)
        assertEquals(1L, stored!!.id)
        assertEquals(10, stored.int1)
        assertEquals("king", stored.str1)
    }
    
    
    @Test
    fun upsertEntityWithWhereInsertsWithExplicitIdWhenNoMatch() {
        val insertedCount = dbh.upsertEntity(
            Table,
            TestEntity(id = 42L, name = "Lancelot", int1 = 99),
        ) {
            Name equal "Lancelot"
        }
        
        assertEquals(1, insertedCount)
        val stored = dbh.getEntityById(42L, Table)
        assertNotNull(stored)
        assertEquals("Lancelot", stored!!.name)
        assertEquals(99, stored.int1)
    }
    
    
    @Test
    fun upsertEntityWithWhereUpdatesAndPreservesExistingIdWhenEntityIdInvalid() {
        val existingId = dbh.addEntity(
            Table,
            TestEntity(id = 7L, name = "Merlin", int1 = 1, str1 = "old"),
        )
        assertEquals(7L, existingId)
        
        val updatedCount = dbh.upsertEntity(
            Table,
            TestEntity(id = -1L, name = "Merlin", int1 = 77, str1 = "new"),
        ) {
            Name equal "Merlin"
        }
        
        assertEquals(1, updatedCount)
        assertEquals(1, dbh.getRowCount(Table))
        
        val stored = dbh.getEntityById(7L, Table)
        assertNotNull(stored)
        assertEquals(7L, stored!!.id)
        assertEquals(77, stored.int1)
        assertEquals("new", stored.str1)
    }
    
    
    @Test
    fun upsertEntityWithWhereUpdatesMultipleMatchingRows() {
        dbh.addEntities(
            Table,
            TestEntity(id = 1L, name = "Guard1", str1 = "watch", int1 = 1),
            TestEntity(id = 2L, name = "Guard2", str1 = "watch", int1 = 2),
            TestEntity(id = 3L, name = "Blacksmith", str1 = "forge", int1 = 3),
        )
        
        val updatedCount = dbh.upsertEntity(
            Table,
            TestEntity(id = -1L, name = "Knight", str1 = "patrol", int1 = 50),
        ) {
            Str1 equal "watch"
        }
        
        assertEquals(2, updatedCount)
        assertEquals(3, dbh.getRowCount(Table))
        
        val guard1 = dbh.getEntityById(1L, Table)!!
        val guard2 = dbh.getEntityById(2L, Table)!!
        val smith = dbh.getEntityById(3L, Table)!!
        
        assertEquals(1L, guard1.id)
        assertEquals("Knight", guard1.name)
        assertEquals("patrol", guard1.str1)
        assertEquals(50, guard1.int1)
        
        assertEquals(2L, guard2.id)
        assertEquals("Knight", guard2.name)
        assertEquals("patrol", guard2.str1)
        assertEquals(50, guard2.int1)
        
        assertEquals("Blacksmith", smith.name)
        assertEquals(3, smith.int1)
    }
    
    
    @Test
    fun upsertEntityWithoutWhereAssignsNewIdsWhenIdInvalid() {
        val id1 = dbh.upsertEntity(Table, TestEntity(name = "First", int1 = 1))
        val id2 = dbh.upsertEntity(Table, TestEntity(name = "Second", int1 = 2))
        
        assertEquals(1L, id1)
        assertEquals(2L, id2)
        assertEquals(2, dbh.getRowCount(Table))
        
        assertEquals("First", dbh.getEntityById(1L, Table)?.name)
        assertEquals("Second", dbh.getEntityById(2L, Table)?.name)
    }
    
    
    @Test
    fun upsertEntityWithoutWhereInsertsThenUpdatesByEntityId() {
        val insertedId = dbh.upsertEntity(
            Table,
            TestEntity(id = 15L, name = "Gawain", int1 = 5, bool1 = false),
        )
        assertEquals(15L, insertedId)
        assertEquals(1, dbh.getRowCount(Table))
        assertEquals(5, dbh.getEntityById(15L, Table)?.int1)
        
        val updatedId = dbh.upsertEntity(
            Table,
            TestEntity(id = 15L, name = "Sir Gawain", int1 = 55, bool1 = true),
        )
        assertEquals(15L, updatedId)
        assertEquals(1, dbh.getRowCount(Table))
        
        val stored = dbh.getEntityById(15L, Table)
        assertNotNull(stored)
        assertEquals("Sir Gawain", stored!!.name)
        assertEquals(55, stored.int1)
        assertTrue(stored.bool1)
    }
    
    
    @Test
    fun upsertEntitiesHandlesEmptyList() {
        val result = dbh.upsertEntities(Table, emptyList())
        
        assertTrue(result.isEmpty())
        assertEquals(0, dbh.getRowCount(Table))
    }
    
    
    @Test
    fun upsertEntitiesUpdatesExistingInsertsNewAndReservesExplicitIds() {
        dbh.addEntities(
            Table,
            TestEntity(id = 1L, name = "Existing1", int1 = 10),
            TestEntity(id = 2L, name = "Existing2", int1 = 20),
        )
        
        val resultIds = dbh.upsertEntities(
            Table,
            listOf(
                TestEntity(id = 1L, name = "Updated1", int1 = 100),
                TestEntity(id = -1L, name = "Auto1", int1 = 30),
                TestEntity(id = 3L, name = "Explicit3", int1 = 40),
                TestEntity(id = -1L, name = "Auto2", int1 = 50),
            ),
        )
        
        assertEquals(4, resultIds.size)
        assertEquals(1L, resultIds[0])
        assertEquals(3L, resultIds[2])
        assertEquals(resultIds.size, resultIds.toSet().size)
        assertTrue(resultIds[1] > 3L)
        assertTrue(resultIds[3] > 3L)
        
        assertEquals(5, dbh.getRowCount(Table))
        assertEquals("Updated1", dbh.getEntityById(1L, Table)?.name)
        assertEquals(100, dbh.getEntityById(1L, Table)?.int1)
        assertEquals("Existing2", dbh.getEntityById(2L, Table)?.name)
        assertEquals("Explicit3", dbh.getEntityById(3L, Table)?.name)
        assertEquals("Auto1", dbh.getEntityById(resultIds[1], Table)?.name)
        assertEquals("Auto2", dbh.getEntityById(resultIds[3], Table)?.name)
    }
    
    
    @Test
    fun upsertEntitiesVarargWorks() {
        dbh.addEntity(Table, TestEntity(id = 10L, name = "Old10", int1 = 1))
        
        val resultIds = dbh.upsertEntities(
            Table,
            TestEntity(id = 10L, name = "New10", int1 = 10),
            TestEntity(id = 20L, name = "New20", int1 = 20),
            TestEntity(id = -1L, name = "Auto", int1 = 30),
        )
        
        assertEquals(3, resultIds.size)
        assertEquals(10L, resultIds[0])
        assertEquals(20L, resultIds[1])
        assertTrue(resultIds[2] > 20L)
        
        val all = dbh.getEntities(Table.orderById())
        assertEquals(3, all.size)
        assertEquals("New10", all[0].name)
        assertEquals("New20", all[1].name)
        assertEquals("Auto", all[2].name)
    }
    
    
    @Test
    fun sqlDatabaseUpsertOverloadsWorkDirectly() {
        val result = dbh.readWrite(default = false, "sqlDatabaseUpsertOverloadsWorkDirectly") { db ->
            val whereInserted = db.upsertEntity(
                Table,
                TestEntity(name = "DbWhere", int1 = 1),
            ) {
                Name equal "DbWhere"
            }
            val whereUpdated = db.upsertEntity(
                Table,
                TestEntity(name = "DbWhere", int1 = 2),
            ) {
                Name equal "DbWhere"
            }
            val idInserted = db.upsertEntity(
                Table,
                TestEntity(id = 5L, name = "DbId", int1 = 5),
            )
            val idUpdated = db.upsertEntity(
                Table,
                TestEntity(id = 5L, name = "DbIdUpdated", int1 = 55),
            )
            val batchListIds = db.upsertEntities(
                Table,
                listOf(
                    TestEntity(id = 5L, name = "DbBatch5", int1 = 500),
                    TestEntity(id = 6L, name = "DbBatch6", int1 = 600),
                ),
            )
            val batchVarargIds = db.upsertEntities(
                Table,
                TestEntity(id = 6L, name = "DbVararg6", int1 = 601),
                TestEntity(id = 7L, name = "DbVararg7", int1 = 701),
            )
            
            assertEquals(1, whereInserted)
            assertEquals(1, whereUpdated)
            assertEquals(5L, idInserted)
            assertEquals(5L, idUpdated)
            assertEquals(listOf(5L, 6L), batchListIds)
            assertEquals(listOf(6L, 7L), batchVarargIds)
            true
        }
        
        assertTrue(result)
        assertEquals(4, dbh.getRowCount(Table))
        assertEquals(2, dbh.getEntityById(1L, Table)?.int1)
        assertEquals("DbBatch5", dbh.getEntityById(5L, Table)?.name)
        assertEquals("DbVararg6", dbh.getEntityById(6L, Table)?.name)
        assertEquals("DbVararg7", dbh.getEntityById(7L, Table)?.name)
    }
}
