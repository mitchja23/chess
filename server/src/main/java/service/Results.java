package service;

import chess.ChessGame;

import java.util.Collection;

public final class Results {

    private Results() {
    }
    public record GameSummary(int gameID, String whiteUsername, String blackUsername, String gameName){
    }
    public record AuthResult(String username, String authToken) {
    }
    public record CreateGameResult(int gameID) {
    }
    public record ListGamesResult(Collection<GameSummary> games) {
    }
    public record ConnectResult(ChessGame game, String username, ChessGame.TeamColor color){
    }
    public record MoveResult(ChessGame game, String username, String status){
    }
    public record ErrorResult(String message){
    }


}
