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
        // Get the number of columns that belong to the table.
        int numColumns = this.table.numColumns();

        // The array for the resulting offsets will always be of length
        // numColumns + 1.
        int[] resultingOffsets = new int[numColumns + 1];
        
        // Figure out which column holds the primary key, find its index, 
        // and set it's offset to -2.
        Column primaryKeyColumn = this.table.primaryKeyColumn();
        int primaryKeyColumnIndex = primaryKeyColumn.getIndex();
        resultingOffsets[primaryKeyColumnIndex] = -2;

        // Find any null column values and set their corresponding offset(s) to -1.
        for (int i = 0; i < numColumns; i++) {
            if (this.columnVals[i] == null) {
                resultingOffsets[i] = -1;
            }
        }

        // Determine if the row contains only primary keys and null values.
        boolean allPrimaryAndNull = allPrimaryAndNullHelper(resultingOffsets);

        // If it does, we only have 1 value left to set: the length of the offset.
        if (allPrimaryAndNull) {
            resultingOffsets[resultingOffsets.length - 1] = 2 * (numColumns + 1);

        // If it doesn't, there is logic to do:
        } else {

            // If the 0th index entry is the primary key, set the element in the 1st index of
            // resultingOffsets to 2 * (numColumns + 1)
            if (resultingOffsets[0] == -2) {
                resultingOffsets[1] = 2 * (numColumns + 1);
            } else {

                // Otherwise, set the 0th index element to  2 * (numColumns + 1).
                resultingOffsets[0] = 2 * (numColumns + 1);
            }

            for (int i = 1; i < resultingOffsets.length; i++) {
                // If this is the first iteration of the loop and the 0th index entry is the primary 
                // key, continue.
                if (resultingOffsets[0] == -2 && i == 1) {
                    continue;
                }

                // Find the previous column that is neither null nor is associated with a primary key.
                Integer validPrevColIndex = null;
                for (int j = i - 1; j >= 0; j--) {
                    if (resultingOffsets[j] != -1 && resultingOffsets[j] != -2) {
                        validPrevColIndex = j;
                        break;
                    }
                }

                // If validPrevColIndex is not null, and the data type associated with that column is a varchar,
                // add the length of the value to the number stored in the appropriate index of resultingOffsets.
                if (validPrevColIndex != null) {
                    Column validPrevCol = this.table.getColumn(validPrevColIndex);
                    if (validPrevCol.getType() == 3) {
                        resultingOffsets[i] = resultingOffsets[validPrevColIndex] + ((String) this.columnVals[validPrevColIndex]).length();

                    // If the value is not a varchar, we can use the getLength() method in the column table to get
                    // the number we need.
                    } else {
                        resultingOffsets[i] = resultingOffsets[validPrevColIndex] + validPrevCol.getLength();
                    }
                } 
            }
        }

        // Set the offsets field to resultingOffsets.
        this.offsets = resultingOffsets;

        // Create RowOutput objects for the two buffers.
        RowOutput keyBufferResult = new RowOutput();
        RowOutput valueBufferResult = new RowOutput();

        // Marshall the key value by using the writeBytes() method and passing in the 
        // relevant string in columnVals.
        keyBufferResult.writeBytes((String) this.columnVals[primaryKeyColumnIndex]);
        
        // Set the key buffer field to what we just did.
        this.keyBuffer = keyBufferResult;

        // Marshall the rest of the values, begging with the offsets, making sure 
        // to use writeShort.
        for (int num : resultingOffsets) {
            valueBufferResult.writeShort(num);
        }

        // Now, the elements in columnVals
        for (int i = 0; i < numColumns; i++) {

            // Skip the primary key column.
            if (i == primaryKeyColumnIndex) {
                continue;
            }
            
            // Following 2 lines gets the type of the current column the loop is on.
            Column currColumn = this.table.getColumn(i);
            int currColumnType = currColumn.getType(); 
            
            // 0 for int, 1 for reals/doubles, 2 for chars, 3 for varchars.
            if (currColumnType == 0) {
                valueBufferResult.writeInt((int) this.columnVals[i]);
            } else if (currColumnType == 1) {
                valueBufferResult.writeDouble((double) this.columnVals[i]);
            } else {
                valueBufferResult.writeBytes((String) this.columnVals[i]);
            }
        }

        // Set the value buffer field to what we just did.
        this.valueBuffer = valueBufferResult;

    }

    public boolean allPrimaryAndNullHelper(int[] arr) {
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
    }
}
