package chess;

import java.util.Objects;

/**
 * Represents a single square position on a chess board
 * <p>
 * Note: You can add to this class, but you may not alter
 * signature of the existing methods.
 */
public class ChessPosition {
    private final int row;
    private final int col;

    public ChessPosition(int row, int col) {
        this.row = row;
        this.col = col;
    }


    /**
     * @return which row this position is in
     * 1 codes for the bottom row
     */
    public int getRow() {
        return row;
    }

    /**
     * @return which column this position is in
     * 1 codes for the left column
     */
    public int getColumn() {
        return col;
    }

    public String posFormat(){
        char column = (char) ('a' + col - 1);
        return "" + column + row;
    }

    public static ChessPosition readPos(String square){
        if(square == null){
            return null;
        }
        square = square.toLowerCase();
        if (!square.matches("[a-h][1-8]")){
            return null;
        }

        int column = square.charAt(0) - 'a' + 1;
        int row = square.charAt(1) - '0';

        return new ChessPosition(row, column);
    }

    @Override
    public boolean equals(Object pos){
        if (this == pos) {
            return true;
        }
        if (pos == null || getClass() != pos.getClass()) {
            return false;
        }
        ChessPosition that = (ChessPosition) pos;
            return  row == that.row && col == that.col;
    }



    @Override
    public int hashCode() {
        return Objects.hash(row, col);
    }

}
