package model;

import chess.ChessGame;

public record GameData(int gameID, String whiteUsername, String blackUsername, String gameName, ChessGame game) {

    public ChessGame.TeamColor userColor(String username){
        if(username.equals(whiteUsername())){
            return  ChessGame.TeamColor.WHITE;
        }else if(username.equals(blackUsername())){
            return ChessGame.TeamColor.BLACK;
        }else{
            return null;
        }
    }

}
