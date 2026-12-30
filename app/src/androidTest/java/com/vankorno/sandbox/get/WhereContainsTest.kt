package com.vankorno.sandbox.get

import androidx.test.filters.MediumTest
import com.vankorno.sandbox.BaseAndroidTest
import com.vankorno.sandbox._entities.testEntity.TestEntity
import com.vankorno.sandbox._entities.testEntity._TestEntity
import com.vankorno.vankornodb.add.addEntities
import com.vankorno.vankornodb.api.DbRuntime.dbh
import com.vankorno.vankornodb.delete.clearTable
import com.vankorno.vankornodb.get.id.getIDs
import com.vankorno.vankornodb.newTable.createTable
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

private const val TableName = "WhereContainsTestTable"
private val Table = _TestEntity.tableNamed(TableName)

@MediumTest
class WhereContainsTest : BaseAndroidTest() {
    
    @Before
    fun setupTable() {
        dbh.createTable(Table)
        dbh.clearTable(Table)
    }
    
    
    @Test
    fun containsSubstringsInDatabase() {
        dbh.addEntities(Table, listOf(
            TestEntity(id = 1L, name = "apple_tag_news"),
            TestEntity(id = 2L, name = "banana_tag_tech"),
            TestEntity(id = 3L, name = "cherry_category_food"),
        ))
        
        val matchingIds = dbh.getIDs(Table) { Name contains "tag" }
        assertEquals(listOf(1L, 2L), matchingIds)
        
        val notMatchingIds = dbh.getIDs(Table) { Name notContains "tag" }
        assertEquals(listOf(3L), notMatchingIds)
    }
    
    
    @Test
    fun containsVsLikeWithoutWildcards() {
        dbh.addEntities(Table, listOf(
            TestEntity(id = 1L, name = "tag"),
            TestEntity(id = 2L, name = "my_tag_item"),
        ))
        
        val likeExactIds = dbh.getIDs(Table) { Name like "tag" }
        assertEquals(listOf(1L), likeExactIds)
        
        val containsSubStringIds = dbh.getIDs(Table) { Name contains "tag" }
        assertEquals(listOf(1L, 2L), containsSubStringIds)
    }
    
    
    @Test
    fun containsAnyAndNotContainsAny() {
        dbh.addEntities(Table, listOf(
            TestEntity(id = 1L, name = "alpha_food"),
            TestEntity(id = 2L, name = "beta_tech"),
            TestEntity(id = 3L, name = "gamma_art"),
            TestEntity(id = 4L, name = "delta_music"),
        ))
        
        val anyMatchingIds = dbh.getIDs(Table) { Name.containsAny("food", "art") }
        assertEquals(listOf(1L, 3L), anyMatchingIds)
        
        val notAnyMatchingIds = dbh.getIDs(Table) { Name.notContainsAny("food", "art") }
        assertEquals(listOf(2L, 4L), notAnyMatchingIds)
    }
    
    
    @Test
    fun containsColAndNotContainsCol() {
        dbh.addEntities(Table, listOf(
            TestEntity(id = 1L, name = "hello_world_test", str1 = "world"),
            TestEntity(id = 2L, name = "hello_universe_test", str1 = "world"),
        ))
        
        val containsColIds = dbh.getIDs(Table) { Name containsCol Str1 }
        assertEquals(listOf(1L), containsColIds)
        
        val notContainsColIds = dbh.getIDs(Table) { Name notContainsCol Str1 }
        assertEquals(listOf(2L), notContainsColIds)
    }
    
    
    @Test
    fun containsAnyColAndNotContainsAnyCol() {
        dbh.addEntities(Table, listOf(
            TestEntity(id = 1L, name = "cat_dog_mouse", str1 = "dog", str2 = "bird"),
            TestEntity(id = 2L, name = "elephant_bird_fish", str1 = "dog", str2 = "bird"),
            TestEntity(id = 3L, name = "lion_tiger_bear", str1 = "dog", str2 = "bird"),
        ))
        
        val containsAnyColIds = dbh.getIDs(Table) { Name.containsAnyCol(Str1, Str2) }
        assertEquals(listOf(1L, 2L), containsAnyColIds)
        
        val notContainsAnyColIds = dbh.getIDs(Table) { Name.notContainsAnyCol(Str1, Str2) }
        assertEquals(listOf(3L), notContainsAnyColIds)
    }
}
