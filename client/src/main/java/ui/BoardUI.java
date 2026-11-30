package ui;

import chess.ChessBoard;
import chess.ChessGame;
import chess.ChessPiece;
import chess.ChessPosition;

import java.util.Collection;
import java.util.List;

public class BoardUI {
    private static String icon(ChessPiece chessPiece){
        if (chessPiece != null){
            var color = chessPiece.getTeamColor();
            var type = chessPiece.getPieceType();
            if (color == ChessGame.TeamColor.WHITE){
                if(type == ChessPiece.PieceType.PAWN){
                    return EscapeSequences.WHITE_PAWN;
                }
                if(type == ChessPiece.PieceType.ROOK){
                    return EscapeSequences.WHITE_ROOK;
                }
                if(type == ChessPiece.PieceType.KNIGHT){
                    return EscapeSequences.WHITE_KNIGHT;
                }
                if(type == ChessPiece.PieceType.BISHOP){
                    return EscapeSequences.WHITE_BISHOP;
                }
                if(type == ChessPiece.PieceType.QUEEN){
                    return EscapeSequences.WHITE_QUEEN;
                }
                if(type == ChessPiece.PieceType.KING){
                    return EscapeSequences.WHITE_KING;
                }
            }else{
                if(type == ChessPiece.PieceType.PAWN){
                    return EscapeSequences.BLACK_PAWN;
                }
                if(type == ChessPiece.PieceType.ROOK){
                    return EscapeSequences.BLACK_ROOK;
                }
                if(type == ChessPiece.PieceType.KNIGHT){
                    return EscapeSequences.BLACK_KNIGHT;
                }
                if(type == ChessPiece.PieceType.BISHOP){
                    return EscapeSequences.BLACK_BISHOP;
                }
                if(type == ChessPiece.PieceType.QUEEN){
                    return EscapeSequences.BLACK_QUEEN;
                }
                if(type == ChessPiece.PieceType.KING){
                    return EscapeSequences.BLACK_KING;
                }
            }
        }
        return EscapeSequences.EMPTY;
    }

    private static void colors(ChessBoard board, int row, int col, Collection<ChessPosition> highlights){
        var piece = board.getPiece(new ChessPosition(row, col));
        String boardColor;
        String playerColor;
        if((row + col) %2 != 0){
            boardColor = EscapeSequences.SET_BG_COLOR_GREEN;
            if(highlights.contains(new ChessPosition(row, col))){
                boardColor = EscapeSequences.SET_BG_COLOR_YELLOW;
            }
        }else{
            boardColor = EscapeSequences.SET_BG_COLOR_DARK_GREEN;
            if(highlights.contains(new ChessPosition(row, col))){
                boardColor = EscapeSequences.SET_BG_COLOR_YELLOW;
            }
        }
        if(piece != null){
            if(piece.getTeamColor() == ChessGame.TeamColor.WHITE){
                playerColor = EscapeSequences.SET_TEXT_COLOR_WHITE;
            }else{
                playerColor = EscapeSequences.SET_TEXT_COLOR_BLACK;
            }
        }else{
            playerColor = EscapeSequences.SET_TEXT_COLOR_MAGENTA;
        }
        System.out.print(boardColor + playerColor + icon(piece));

    }

    private static void makeRow(ChessBoard board, int row, String color, Collection<ChessPosition> highlights){
        System.out.print(EscapeSequences.SET_BG_COLOR_LIGHT_GREY  + EscapeSequences.SET_TEXT_COLOR_BLACK + " " + row + " ");
        if(color.equals("WHITE")){
            for(int col = 1; col <= 8; col++){
                colors(board,row, col,highlights);
            }
        }else{
            for(int col = 8; col >= 1; col--){
                colors(board,row, col, highlights);
            }
        }
        System.out.print(EscapeSequences.SET_BG_COLOR_LIGHT_GREY + EscapeSequences.SET_TEXT_COLOR_BLACK  + " " + row + " ");
        System.out.print(EscapeSequences.RESET_BG_COLOR + EscapeSequences.RESET_TEXT_COLOR);
        System.out.println();
    }

    private static void rowLabels(String color){
        System.out.print(EscapeSequences.SET_BG_COLOR_LIGHT_GREY + EscapeSequences.SET_TEXT_COLOR_BLACK );
        String whiteRows = "    a\u2003 b\u2003 c\u2003 d\u2003 e\u2003 f\u2003 g\u2003 h\u2003   ";
        String blackRows = "    h\u2003 g\u2003 f\u2003 e\u2003 d\u2003 c\u2003 b\u2003 a\u2003   ";
        if (color.equals("WHITE")){
            System.out.print(whiteRows);
        }else{
            System.out.print(blackRows);
        }
        System.out.print(EscapeSequences.RESET_BG_COLOR + EscapeSequences.RESET_TEXT_COLOR);
        System.out.println();

    }

    public static void createBoard(ChessBoard board, String color){
        createBoard(board, color, List.of());

    }

    public static void createBoard(ChessBoard board, String color, Collection<ChessPosition> highlights){
        rowLabels(color);
        if (color.equals("WHITE")){
            for(int row = 8; row >= 1; row--){
                makeRow(board, row, color, highlights);
            }
        }else{
            for(int row = 1; row <= 8; row++){
                makeRow(board, row, color, highlights);
            }
        }
        rowLabels(color);
    }

}
