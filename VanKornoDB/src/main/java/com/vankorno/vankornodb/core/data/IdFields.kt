/* SPDX-License-Identifier: MPL-2.0 */
package com.vankorno.vankornodb.core.data

import com.vankorno.vankornodb.core.data.DbConstants.RowID
import com.vankorno.vankornodb.core.data.DbConstants._ID
import com.vankorno.vankornodb.dbManagement.data.LongCol
import com.vankorno.vankornodb.dbManagement.data.lCol

private val idDefinition = lCol(_ID, -1L)
private val rowIdDefinition = lCol(RowID)


/** Provides access to the primary key [Id] field in a table's DSL receiver scope.
*/
interface DslWithId<W> {
    /** Field accessor for the entity's primary key `id` column.
    */
    val Id: Field<W, LongCol>
        get() = Field(
            idDefinition
        )
}


/** Provides access to both the primary key [Id] and SQLite internal [RowId] fields in a table's DSL receiver scope.
*/
interface DslWithIdAndRowId<W> : DslWithId<W> {
    /** Field accessor for SQLite's built-in `ROWID` column.
    */
    val RowId: Field<W, LongCol>
        get() = Field(
            rowIdDefinition
        )
}
