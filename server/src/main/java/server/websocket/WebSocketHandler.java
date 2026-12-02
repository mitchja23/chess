package server.websocket;


import chess.ChessMove;
import com.google.gson.Gson;
import io.javalin.websocket.WsCloseContext;
import io.javalin.websocket.WsConnectContext;
import io.javalin.websocket.WsMessageContext;
import service.BadRequestException;
import service.GameplayService;
import service.UnauthorizedException;
import websocket.commands.MakeMoveCommand;
import websocket.commands.UserGameCommand;
import websocket.messages.ErrorMessage;
import dataaccess.DataAccessException;
import websocket.messages.LoadGameMessage;
import websocket.messages.NotificationMessage;


public class WebSocketHandler {
    private final Gson serializer = new Gson();
    private final ConnectionManager connections = new ConnectionManager();
    private final GameplayService gameplayService;

    public WebSocketHandler(GameplayService gameplayService) {
        this.gameplayService = gameplayService;
    }


    public void wsConnect(WsConnectContext ctx) {
        ctx.enableAutomaticPings();
    }

    public void wsMessage(WsMessageContext ctx)  {

        UserGameCommand command = serializer.fromJson(ctx.message(), UserGameCommand.class);

        if(command == null || command.getCommandType() == null){
            sendError(ctx,"Error: Invalid command");
            return;
        }
        try{
            if (command.getCommandType() == UserGameCommand.CommandType.CONNECT) {
                connect(ctx, command);

            } else if (command.getCommandType() == UserGameCommand.CommandType.MAKE_MOVE) {
                MakeMoveCommand moveCommand = serializer.fromJson(ctx.message(), MakeMoveCommand.class);
                move(ctx, moveCommand);

            } else if (command.getCommandType() == UserGameCommand.CommandType.LEAVE) {
                leave(ctx, command);

            } else if (command.getCommandType() == UserGameCommand.CommandType.RESIGN) {
                resign(ctx, command);

            }

        } catch (DataAccessException | BadRequestException | UnauthorizedException ex) {
            sendError(ctx, "Error: " + ex.getMessage() );
        }



    }

    public void wsClose(WsCloseContext ctx) {
        connections.remove(ctx);

    }

    private void connect(WsMessageContext ctx, UserGameCommand command) throws DataAccessException, BadRequestException, UnauthorizedException{
        var results = gameplayService.connect(command.getAuthToken(), command.getGameID());
        ctx.send(serializer.toJson(new LoadGameMessage(results.game())));
        connections.add(ctx, command.getGameID());

        String role;

        if (results.color() == null) {
            role = "observer";
        } else {
            role = results.color().toString().toLowerCase();
        }

        connections.broadcastExclude(command.getGameID(), ctx, new NotificationMessage(results.username() + " joined as " + role));
    }

    private void move(WsMessageContext ctx, MakeMoveCommand command) throws DataAccessException, BadRequestException, UnauthorizedException{
        var results = gameplayService.move(command.getAuthToken(), command.getGameID(), command.getMove());

        connections.broadcast(command.getGameID(), new LoadGameMessage(results.game()));
        connections.broadcastExclude(command.getGameID(), ctx, new NotificationMessage(moveText(results.username(), command.getMove())));

        if (results.status() != null) {
            connections.broadcast(command.getGameID(), new NotificationMessage(results.status()));
        }
    }

    private void leave(WsMessageContext ctx, UserGameCommand command) throws DataAccessException, BadRequestException, UnauthorizedException{
        String username = gameplayService.leave(command.getAuthToken(), command.getGameID());
        NotificationMessage leaveMessage = new NotificationMessage(username + " left the game");
        connections.broadcastExclude(command.getGameID(), ctx, leaveMessage);
        connections.remove(ctx);

    }

    private void resign(WsMessageContext ctx, UserGameCommand command) throws DataAccessException, BadRequestException, UnauthorizedException{
        String username = gameplayService.resign(command.getAuthToken(), command.getGameID());
        NotificationMessage resignMessage = new NotificationMessage(username + " resigned");
        connections.broadcast(command.getGameID(), resignMessage);
    }



    private void sendError(WsMessageContext ctx, String error) {
        ErrorMessage message = new ErrorMessage(error);
        ctx.send(serializer.toJson(message));
    }


    private String moveText(String username, ChessMove move) {
        String start = move.getStartPosition().posFormat();
        String end = move.getEndPosition().posFormat();
        return username + " moved " + start + " to " + end;
    }

}
