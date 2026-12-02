package service;

import chess.ChessGame;
import chess.ChessMove;
import chess.InvalidMoveException;
import dataaccess.AuthDAO;
import dataaccess.DataAccessException;
import dataaccess.GameDAO;
import model.AuthData;
import model.GameData;



public class GameplayService {

    private final GameDAO gameDAO;
    private final AuthDAO authDAO;

    public GameplayService(GameDAO gameDAO, AuthDAO authDAO){
        this.gameDAO = gameDAO;
        this.authDAO = authDAO;
    }

    private record AuthAndGame(AuthData auth, GameData data) {
    }

    private AuthAndGame validate(String authToken, Integer gameID)
            throws DataAccessException, BadRequestException, UnauthorizedException {
        if(gameID == null){
            throw new BadRequestException("Game does not exist");
        }
        AuthData auth = authDAO.getAuth(authToken);

        if (auth == null) {
            throw new UnauthorizedException("Not logged in");
        }
        GameData data = gameDAO.getGame(gameID);
        if (data == null) {
            throw new BadRequestException("Game does not exist");
        }
        return new AuthAndGame(auth, data);

    }

    public String resign(String authToken, Integer gameID)
            throws DataAccessException, BadRequestException, UnauthorizedException {
        AuthAndGame valid = validate(authToken, gameID);
        AuthData auth = valid.auth();
        GameData data = valid.data();

        String username = auth.username();
        ChessGame.TeamColor color = data.userColor(username);
        if (color == null) {
            throw new BadRequestException("Observers can't resign");
        }

        if (data.game().isGameOver()) {
            throw new BadRequestException("Game is over");
        }

        data.game().setGameOver(true);
        gameDAO.updateGame(data);
        return username;

    }

    public String leave(String authToken, Integer gameID)
            throws DataAccessException, BadRequestException, UnauthorizedException {
        AuthAndGame valid = validate(authToken, gameID);

        AuthData auth = valid.auth();
        GameData data = valid.data();

        String username = auth.username();
        ChessGame.TeamColor color = data.userColor(username);

        if (color == ChessGame.TeamColor.WHITE) {
            GameData game = new GameData(data.gameID(), null, data.blackUsername(), data.gameName(), data.game());
            gameDAO.updateGame(game);
        } else if (color == ChessGame.TeamColor.BLACK) {
            GameData game = new GameData(data.gameID(), data.whiteUsername(), null, data.gameName(), data.game());
            gameDAO.updateGame(game);
        }

        return username;

    }

    public Results.ConnectResult connect(String authToken, Integer gameID)
            throws DataAccessException, BadRequestException, UnauthorizedException {
        AuthAndGame valid = validate(authToken, gameID);

        AuthData auth = valid.auth();
        GameData data = valid.data();
        String username = auth.username();
        ChessGame.TeamColor color = data.userColor(username);

        return new Results.ConnectResult(data.game(), username, color);
    }

    public Results.MoveResult move(String authToken, Integer gameID, ChessMove move)
            throws DataAccessException, BadRequestException, UnauthorizedException {
        if(move == null){
            throw  new BadRequestException("Missing move");
        }

        AuthAndGame valid = validate(authToken, gameID);

        AuthData auth = valid.auth();
        GameData data = valid.data();

        if (data.game().isGameOver()) {
            throw  new BadRequestException("Game is over");
        }

        String username = auth.username();
        ChessGame.TeamColor color = data.userColor(username);
        if (color == null) {
            throw new BadRequestException("Observers can't make moves");

        }
        if (data.game().getTeamTurn() != color) {
            throw new BadRequestException("Not your turn");
        }

        try {
            data.game().makeMove(move);

        } catch (InvalidMoveException ex) {
            throw new BadRequestException("invalid move", ex);
        }


        String currentState = updateStatus(data, color.opposite());
        gameDAO.updateGame(data);
        return new Results.MoveResult(data.game(), username, currentState);

    }

    private String updateStatus(GameData data, ChessGame.TeamColor opponent) {
        String opponentName = (opponent == ChessGame.TeamColor.BLACK) ? data.blackUsername() : data.whiteUsername();
        String currentState = null;

        if (data.game().isInCheckmate(opponent)) {
            currentState = " is in checkmate";
            data.game().setGameOver(true);
        } else if (data.game().isInStalemate(opponent)) {
            currentState = " is in stalemate";
            data.game().setGameOver(true);
        } else if (data.game().isInCheck(opponent)) {
            currentState = " is in check";
        }
        if (currentState == null) {
            return null;
        }
        return opponentName + currentState;
    }

}
