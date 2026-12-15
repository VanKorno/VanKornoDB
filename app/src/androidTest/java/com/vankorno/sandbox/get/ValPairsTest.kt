package com.vankorno.sandbox.get

import androidx.test.filters.MediumTest
import com.vankorno.sandbox.BaseAndroidTest
import com.vankorno.sandbox._entities.testEntity.TestEntity
import com.vankorno.sandbox._entities.testEntity._TestEntity
import com.vankorno.vankornodb.add.addEntities
import com.vankorno.vankornodb.api.DbRuntime.dbh
import com.vankorno.vankornodb.delete.clearTable
import com.vankorno.vankornodb.get.getPair
import com.vankorno.vankornodb.get.getPairs
import com.vankorno.vankornodb.get.id.getPairById
import com.vankorno.vankornodb.get.id.getPairsByIds
import com.vankorno.vankornodb.newTable.createTable
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

private const val TableName = "ValPairsTestTable"
private val Table = _TestEntity.tableNamed(TableName)

@MediumTest
class ValPairsTest : BaseAndroidTest() {
    
    @Before
    fun setupTable() {
        dbh.createTable(Table)
        dbh.clearTable(Table)
        
        val entities = List(5) { idx ->
            val id = (idx + 1).toLong()
            TestEntity(
                id = id,
                name = "Item $id",
                int1 = id.toInt() * 10,
            )
        }
        dbh.addEntities(Table, entities)
    }
    
    
    @Test
    fun getPairWithColPair() {
        val pair: Pair<Long, String>? = dbh.getPair(
            Table.colPair { Id to Name },
            where = { Id equal 4L },
        )
        
        assertNotNull(pair)
        assertEquals(4L, pair!!.first)
        assertEquals("Item 4", pair.second)
    }
    
    
    @Test
    fun getPairByIdTest() {
        val pair: Pair<Long, String>? = dbh.getPairById(
            3L,
            Table.colPair { Id to Name },
        )
        
        assertNotNull(pair)
        assertEquals(3L, pair!!.first)
        assertEquals("Item 3", pair.second)
    }
    
    
    @Test
    fun getPairReturnsNullWhenNoMatch() {
        val pair: Pair<Long, String>? = dbh.getPair(
            Table.colPair { Id to Name },
            where = { Id equal 99L },
        )
        
        assertNull(pair)
    }
    
    
    @Test
    fun getPairsWithColPair() {
        val pairs: List<Pair<Long, String>> = dbh.getPairs(
            Table.colPair { Id to Name },
            orderBy = { Id.by() },
        )
        
        assertEquals(5, pairs.size)
        assertEquals(1L to "Item 1", pairs[0])
        assertEquals(5L to "Item 5", pairs[4])
    }
    
    
    @Test
    fun getPairsByIdsTest() {
        val pairs: List<Pair<Long, String>> = dbh.getPairsByIds(
            listOf(1L, 3L, 5L),
            Table.colPair { Id to Name },
            orderBy = { Id.by() },
        )
        
        assertEquals(3, pairs.size)
        assertEquals(1L to "Item 1", pairs[0])
        assertEquals(3L to "Item 3", pairs[1])
        assertEquals(5L to "Item 5", pairs[2])
    }
    
    
    @Test
    fun getPairsWithColPairAndWhere() {
        val pairs: List<Pair<String, Int>> = dbh.getPairs(
            Table.colPair { Name to Int1 },
            orderBy = { Int1.by() },
            where = { Int1 greater 20 },
        )
        
        assertEquals(3, pairs.size)
        assertEquals("Item 3" to 30, pairs[0])
        assertEquals("Item 4" to 40, pairs[1])
        assertEquals("Item 5" to 50, pairs[2])
    }
    
    
    @Test
    fun getPairsReturnsEmptyListWhenNoMatch() {
        val pairs: List<Pair<Long, String>> = dbh.getPairs(
            Table.colPair { Id to Name },
            where = { Int1 greater 999 },
        )
        
        assertEquals(0, pairs.size)
    }
}
