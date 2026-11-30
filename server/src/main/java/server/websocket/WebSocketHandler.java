package server.websocket;

import chess.ChessGame;
import chess.ChessPosition;
import chess.InvalidMoveException;
import com.google.gson.Gson;
import dataaccess.AuthDAO;
import dataaccess.GameDAO;
import io.javalin.websocket.WsCloseContext;
import io.javalin.websocket.WsConnectContext;
import io.javalin.websocket.WsMessageContext;
import model.AuthData;
import model.GameData;
import websocket.commands.MakeMoveCommand;
import websocket.commands.UserGameCommand;
import websocket.messages.ErrorMessage;
import dataaccess.DataAccessException;
import websocket.messages.LoadGameMessage;
import websocket.messages.NotificationMessage;

public class WebSocketHandler {
    private final AuthDAO authDAO;
    private final GameDAO gameDAO;
    private final Gson serializer = new Gson();
    private final ConnectionManager connections = new ConnectionManager();

    public WebSocketHandler(AuthDAO authDAO, GameDAO gameDAO){
        this.authDAO = authDAO;
        this.gameDAO = gameDAO;
    }

    private record AuthAndGame(AuthData auth, GameData data){}

    public void wsConnect(WsConnectContext ctx){
        ctx.enableAutomaticPings();
    }

    public void wsMessage(WsMessageContext ctx) throws DataAccessException {

        UserGameCommand command = serializer.fromJson(ctx.message(), UserGameCommand.class);


        if (command.getCommandType() == UserGameCommand.CommandType.CONNECT){
            connect(ctx, command);

        }else if(command.getCommandType() == UserGameCommand.CommandType.MAKE_MOVE){
            MakeMoveCommand moveCommand = serializer.fromJson(ctx.message(), MakeMoveCommand.class);
            move(ctx, moveCommand);

        }else if(command.getCommandType() == UserGameCommand.CommandType.LEAVE){
            leave(ctx, command);

        }else if(command.getCommandType() == UserGameCommand.CommandType.RESIGN){
            resign(ctx, command);

        }else{
            return;
        }


    }

    public void wsClose(WsCloseContext ctx){
        connections.remove(ctx);

    }

    private void connect (WsMessageContext ctx, UserGameCommand command) throws DataAccessException {
        AuthAndGame valid = validate(ctx, command);
        if (valid == null){
            return;
        }
        AuthData auth = valid.auth();
        GameData data = valid.data();

        LoadGameMessage message = new LoadGameMessage(data.game());
        ctx.send(serializer.toJson(message));

        String username = auth.username();
        String role;

        ChessGame.TeamColor color = getColor(username, data);
        if(color == null){
            role = "observer";
        }else{
            role = color.toString().toLowerCase();
        }
        connections.add(ctx, data.gameID());
        NotificationMessage joinMessage = new NotificationMessage(username + " joined as " + role);
        connections.broadcastExclude(data.gameID(), ctx, joinMessage);
    }

    private void move(WsMessageContext ctx, MakeMoveCommand command) throws DataAccessException{
        AuthAndGame valid = validate(ctx, command);
        if (valid == null){
            return;
        }
        AuthData auth = valid.auth();
        GameData data = valid.data();

        if(data.game().isGameOver()){
            sendError(ctx, "Error: Game is over");
            return;
        }

        String username = auth.username();
        ChessGame.TeamColor color = getColor(username, data);
        if(color == null){
            sendError(ctx, "Error: Observers can't make moves");
            return;

        }


        if(data.game().getTeamTurn() != color){
            sendError(ctx, "Error: Not your turn");
            return;
        }

        try{
            data.game().makeMove(command.getMove());

        }catch (InvalidMoveException ex){
            sendError(ctx, "Error: invalid move");
            return;
        }

        LoadGameMessage moveMessage = new LoadGameMessage(data.game());
        String start = getPosition(command.getMove().getStartPosition());
        String end = getPosition(command.getMove().getEndPosition());
        String moveText = username + " moved " + start + " to " + end;
        NotificationMessage moveNotification = new NotificationMessage(moveText);

        ChessGame.TeamColor opponentColor = (color == ChessGame.TeamColor.WHITE) ? ChessGame.TeamColor.BLACK : ChessGame.TeamColor.WHITE;
        String opponentName = (opponentColor == ChessGame.TeamColor.BLACK) ? data.blackUsername() : data.whiteUsername();
        String currentState = null;

        if(data.game().isInCheckmate(opponentColor)){
            currentState = " is in checkmate";
            data.game().setGameOver(true);
        } else if( data.game().isInStalemate(opponentColor)){
            currentState = " is in stalemate";
            data.game().setGameOver(true);
        }else if(data.game().isInCheck(opponentColor)){
            currentState = " is in check";
        }


        gameDAO.updateGame(data);

        connections.broadcast(data.gameID(), moveMessage);
        connections.broadcastExclude(data.gameID(), ctx, moveNotification);
        if (currentState != null){
            NotificationMessage stateMessage = new NotificationMessage(opponentName + currentState);
            connections.broadcast(data.gameID(), stateMessage);
        }


    }


    private void leave(WsMessageContext ctx, UserGameCommand command) throws DataAccessException{
        AuthAndGame valid = validate(ctx, command);
        if (valid == null){
            return;
        }
        AuthData auth = valid.auth();
        GameData data = valid.data();

        String username = auth.username();
        ChessGame.TeamColor color = getColor(username, data);

        if(color == ChessGame.TeamColor.WHITE){
            GameData game = new GameData(data.gameID(), null, data.blackUsername(), data.gameName(), data.game());
            gameDAO.updateGame(game);
        }
        else if(color == ChessGame.TeamColor.BLACK){
            GameData game = new GameData(data.gameID(), data.whiteUsername(), null, data.gameName(), data.game());
            gameDAO.updateGame(game);
        }

        NotificationMessage leaveMessage = new NotificationMessage(username + " left the game");
        connections.broadcastExclude(data.gameID(), ctx, leaveMessage);
        connections.remove(ctx);

    }

    private void resign(WsMessageContext ctx, UserGameCommand command) throws DataAccessException{
        AuthAndGame valid = validate(ctx, command);
        if (valid == null){
            return;
        }
        AuthData auth = valid.auth();
        GameData data = valid.data();

        String username = auth.username();
        ChessGame.TeamColor color = getColor(username, data);
        if(color == null){
            sendError(ctx, "Error: Observers can't resign");
            return;
        }

        if(data.game().isGameOver()){
            sendError(ctx, "Error: Game is over");
            return;
        }

        data.game().setGameOver(true);
        gameDAO.updateGame(data);
        NotificationMessage resignMessage = new NotificationMessage(username + " resigned");
        connections.broadcast(data.gameID(), resignMessage);



    }

    private  AuthAndGame validate(WsMessageContext ctx, UserGameCommand command) throws  DataAccessException{
        AuthData auth = authDAO.getAuth(command.getAuthToken());
        if (auth == null){
            sendError(ctx, "Error: Not logged in");
            return null;
        }
        GameData data = gameDAO.getGame(command.getGameID());
        if (data == null){
            sendError(ctx, "Error: Game does not exist");
            return null;
        }
            return new AuthAndGame(auth,data);

    }

    private ChessGame.TeamColor getColor(String username, GameData data){

        if(username.equals(data.whiteUsername())){
            return  ChessGame.TeamColor.WHITE;
        }else if(username.equals(data.blackUsername())){
            return ChessGame.TeamColor.BLACK;
        }else{
            return null;
        }
    }

    private String getPosition(ChessPosition position){
        char column = (char) ('a' + position.getColumn() - 1);
        int row = (position.getRow());
        return "" + column + row;
    }

    private void sendError(WsMessageContext ctx, String error){
        ErrorMessage message = new ErrorMessage(error);
        ctx.send(serializer.toJson(message));
    }





}
