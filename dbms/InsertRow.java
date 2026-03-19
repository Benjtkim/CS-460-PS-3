/*
 * InsertRow.java
 *
 * DBMS Implementation
 * 
 * edited by: name and email
 * partner (if any): name and email
 */

import java.io.*;
import java.util.Arrays;

/**
 * A class that represents a row that will be inserted in a table in a
 * relational database.
 *
 * This class contains the code used to marshall the values of the
 * individual columns to a single key-value pair.
 */
public class InsertRow {
    private Table table;           // the table in which the row will be inserted
    private Object[] columnVals;   // the column values to be inserted
    private RowOutput keyBuffer;   // buffer for the marshalled row's key
    private RowOutput valueBuffer; // buffer for the marshalled row's value
    private int[] offsets;         // offsets for header of marshalled row's value
    
    /** Constants for special offsets **/
    /** The field with this offset has a null value. */
    public static final int IS_NULL = -1;
    
    /** The field with this offset is a primary key. */
    public static final int IS_PKEY = -2;
    
    /**
     * Constructs an InsertRow object for a row containing the specified
     * values that is to be inserted in the specified table.
     *
     * @param  t  the table
     * @param  values  the column values for the row to be inserted
     */
    public InsertRow(Table table, Object[] values) {
        this.table = table;
        this.columnVals = values;
        this.keyBuffer = new RowOutput();
        this.valueBuffer = new RowOutput();
        
        // Note that we need one more offset than value,
        // so that we can store the offset of the end of the record.
        this.offsets = new int[values.length + 1];
    }
    
    /**
     * Takes the collection of values for this InsertRow
     * and marshalls them into a key/value pair.
     * 
     * (Note: We include a throws clause because this method will use 
     * methods like writeInt() that the RowOutput class inherits from 
     * DataOutputStream, and those methods could in theory throw that 
     * exception. In reality, an IOException should *not* occur in the
     * context of our RowOutput class.)
     */
    public void marshall() throws IOException {
        /* 
         * PS 3: Implement this method. 
         */

        // Get the number of columns that belong to the table.
        int numColumns = this.table.numColumns();

        // The table for the resulting offsets will always be of length
        // numColumns + 1.
        int[] resultingOffsets = new int[numColumns + 1];
        
        // Figure out which column holds the primary key.
        Column primaryKeyColumn = this.table.primaryKeyColumn();

        // Find the index that is associated with the primary key
        // column and set it's corresponding offset in resultingOffsets to -2.
        // Also, find any null columns and set their corresponding offest(s) to -1.
        for (int i = 0; i <= numColumns; i++) {
            if (this.table.getColumn(i).equals(primaryKeyColumn)) {
                resultingOffsets[i] = -2;
            } else if (this.table.getColumn(i).getValue() == null) {
                resultingOffsets[i] = -1;
            }
        }

        // Determine if the row contains only primary keys and null values.
        boolean allNegOneOrTwo = helperAllNegOneOrTwo(resultingOffsets);

        // If it does, we only have 1 value left to set: the length of the offset.
        if (allNegOneOrTwo) {
            resultingOffsets[-1] = 2 * (numColumns + 1);

        // If it doesn't, there is logic to do:
        } else {
            if (resultingOffsets[0] == -2) {
                resultingOffsets[1] = 2 * (numColumns + 1);
            } else {
                resultingOffsets[0] = 2 * (numColumns + 1);
            }

            for (int i = 1; i < resultingOffsets.length; i++) {
            // Find the previous column that is neither null nor is 
            // associated with the primary key.
            Integer validPrevColIndex = null;
            for (int j = i - 1; j >= 0; j--) {
                Column contender = this.table.getColumn(j);
                if (!contender.equals(primaryKeyColumn) && contender.getValue() != null) {
                    validPrevColIndex = j;
                }
            }
            if (validPrevColIndex != null) {
                Column validPrevCol = this.table.getColumn(validPrevColIndex);
                resultingOffsets[i] = resultingOffsets[validPrevColIndex] + validPrevCol.getLength();
            } 
        }
        }

    }

    public boolean helperAllNegOneOrTwo(int[] arr) {
        for (int i = 0; i < arr.length - 1; i++) {
            if (arr[i] != -1 && arr[i] != -2) {
                return false;
            } 
        } 
        return true;
    }
        
    /**
     * Returns the RowOutput used for the key portion of the marshalled row.
     *
     * @return  the key's RowOutput
     */
    public RowOutput getKeyBuffer() {
        return this.keyBuffer;
    }
    
    /**
     * Returns the RowOutput used for the value portion of the marshalled row.
     *
     * @return  the value's RowOutput
     */
    public RowOutput getValueBuffer() {
        return this.valueBuffer;
    }
    
    /**
     * Returns a String representation of this InsertRow object. 
     *
     * @return  a String for this InsertRow
     */
    public String toString() {
        return "offsets: " + Arrays.toString(this.offsets)
             + "\nkey buffer: " + this.keyBuffer
             + "\nvalue buffer: " + this.valueBuffer;
    }

    public static void main(String[] args) {
        Table movieTable = new Table("Movie");
        Column id = new Column("id", movieTable);
        Column name = new Column("name", movieTable);
        Column runtime = new Column("runtime", movieTable);
        CreateStatement table = new CreateStatement(movieTable, null);
    }
}
