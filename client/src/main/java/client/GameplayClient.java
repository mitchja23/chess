package client;

import chess.ChessGame;
import chess.ChessMove;
import chess.ChessPiece;
import chess.ChessPosition;
import ui.BoardUI;
import websocket.messages.ErrorMessage;
import websocket.messages.LoadGameMessage;
import websocket.messages.NotificationMessage;
import websocket.messages.ServerMessage;

import java.util.ArrayList;
import java.util.List;

public class GameplayClient implements MessageObserver {
    private final ServerFacade server;
    private final String token;
    private final String playerColor;
    private final int currentGameID;
    private volatile ChessGame currentGame;


    public GameplayClient(ServerFacade server, String token, int gameID, String playerColor){
        this.server = server;
        this.token = token;
        this.currentGameID = gameID;
        this.playerColor =  playerColor;
    }

    public void connect() throws ResponseErrors{
        server.connect(token, currentGameID, this);
    }



    public void notify(ServerMessage message) {

        if(message.getServerMessageType() == ServerMessage.ServerMessageType.LOAD_GAME){
            currentGame = ((LoadGameMessage)message).getGame();
            redrawHelper();

        } else if(message.getServerMessageType() == ServerMessage.ServerMessageType.ERROR){
            System.out.println(((ErrorMessage)message).getErrorMessage());

        }else if(message.getServerMessageType() == ServerMessage.ServerMessageType.NOTIFICATION){
            System.out.println(((NotificationMessage)message).getNotification());

        }
    }


    public void redrawHelper(){
        if(currentGame != null){
            BoardUI.createBoard(currentGame.getBoard(), playerColor);
        }else{
            System.out.println("No game Loaded yet");
        }
    }

    public boolean leaveHelper(){
        try{
            server.leave(token, currentGameID);


            System.out.println("Left the game");
            return true;

        } catch (ResponseErrors e) {
            System.out.println("Could not leave game");
            return false;
        }
    }

    public void resignHelper(){
        try{
            server.resign(token, currentGameID);
        } catch (ResponseErrors e) {
            System.out.println("Could not resign");
        }
    }



    public void moveHelper(String[] args){
        ChessPiece.PieceType promotion = null;

        if(args.length < 3 || args.length > 4){
            System.out.println("Usage: move <FROM> <TO> [PROMOTION](optional)");
            return;

        }
        ChessPosition start = ChessPosition.readPos(args[1]);
        ChessPosition end = ChessPosition.readPos(args[2]);
        if(start == null || end == null){
            System.out.println("Improper tile name");
            return;
        }
        if(args.length == 4){
            try{
                promotion = ChessPiece.PieceType.valueOf(args[3].toUpperCase());
            } catch (IllegalArgumentException e) {
                System.out.println("Invalid promotion type");
                return;
            }

        }

        ChessMove move = new ChessMove(start, end, promotion);
        try {
            server.makeMove(token, currentGameID, move);
        } catch (ResponseErrors e) {
            System.out.println("Could not make move");
        }
    }


    public void highlightHelper(String[] args){
        if(args.length != 2){
            System.out.println("Usage: highlight <SQUARE>");
            return;
        }
        if(currentGame == null){
            System.out.println("No game loaded");
            return;
        }
        ChessPosition position = ChessPosition.readPos(args[1]);

        if(position == null){
            System.out.println("Improper tile name");
            return;
        }
        if(currentGame.getBoard().getPiece(position) == null){
            System.out.println("No piece on tile");
            return;
        }

        List<ChessPosition> highlights = new ArrayList<>();
        highlights.add(position);
        for(ChessMove move : currentGame.validMoves(position)){
            highlights.add(move.getEndPosition());
        }
        BoardUI.createBoard(currentGame.getBoard(), playerColor,highlights);

    }




}
