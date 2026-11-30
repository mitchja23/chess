package client;
import chess.*;
import model.AuthData;
import model.GameData;
import ui.BoardUI;
import websocket.messages.ErrorMessage;
import websocket.messages.LoadGameMessage;
import websocket.messages.NotificationMessage;
import websocket.messages.ServerMessage;

import java.util.ArrayList;
import java.util.List;

public class ClientHelperFunctions implements MessageObserver{
    private final ServerFacade server;
    private String token;
    private List<GameData> games;
    private ChessGame currentGame;
    private String playerColor;
    private int currentGameID;

    public ClientHelperFunctions (String url){
        server = new ServerFacade(url);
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

    private String openGame(String username){
        return username == null ? "open" : username;
    }

    public boolean registerHelper(String[] args){
        if(args.length == 4){
            try{
                AuthData data = server.register(args[1],args[2],args[3]);
                token = data.authToken();
                System.out.println("Registered!");
                return true;
            }catch (ResponseErrors e){
                System.out.println("Could not register.");
            }
        }else{
            System.out.println("register <USERNAME> <PASSWORD> <EMAIL>");
        }
        return false;
    }

    public boolean loginHelper(String[] args){
        if (args.length == 3) {
            try{
                AuthData data = server.login(args[1], args[2]);
                token = data.authToken();
                System.out.println("Welcome " + data.username());
                return true;
            }catch (ResponseErrors e){
                System.out.println("Could not login.");
            }
        } else {
            System.out.println("login <USERNAME> <PASSWORD>");
        }
        return false;
    }

    public boolean logoutHelper(){
        try{
            server.logout(token);
            token = null;
            System.out.println("logged out!");
            return true;
        }catch (ResponseErrors e){
            System.out.println("Failed to logout");
        }
        return false;
    }

    public void createHelper(String[] args){
        if(args.length == 2){
            try{
                server.createGame(token,args[1]);
                System.out.println("Created game " + args[1]);
            }catch (ResponseErrors e){
                System.out.println("Could not create Game.");
            }
        }else{
            System.out.println("create: <NAME>");
        }
    }

    public void listHelper(String[] args){
        if (args.length == 1) {
            try{
                games = server.listGames(token);

                if(games.isEmpty()){
                    System.out.println("No current games");
                }
                for(int i = 0; i < games.size(); i++){

                    GameData game = games.get(i);
                    String white = openGame(game.whiteUsername());
                    String black = openGame(game.blackUsername());
                    System.out.println("Game " + (i+1) + ". " + game.gameName() + " White: " + white + " Black: " + black);
                }

            }catch (ResponseErrors e){
                System.out.println("Could not list games.");
            }
        } else {
            System.out.println("List:");
        }
    }

    public boolean joinHelper(String[] args){
        if(args.length == 3){
            try{
                int selectedGame = Integer.parseInt(args[1]);
                if(games == null || selectedGame <1 || selectedGame > games.size()){
                    System.out.println("Invalid game");
                    return false;
                }

                this.currentGameID = games.get(selectedGame - 1).gameID();
                server.joinGame(token, args[2].toUpperCase(), currentGameID);
                playerColor = args[2].toUpperCase();
                server.connect(token, currentGameID, this);
                return true;

            }catch (NumberFormatException e){
                System.out.println("Game must be a number.");
            } catch (ResponseErrors e) {
                System.out.println("Could not join game.");
            }
        } else {
            System.out.println("Usage: join <NUMBER> <WHITE|BLACK>");
        }
        return false;
    }

    public boolean observeHelper(String[] args){
        if(args.length == 2){
            try{
                int selectedGame = Integer.parseInt(args[1]);
                if(games == null || selectedGame <1 || selectedGame > games.size()){
                    System.out.println("Invalid game");
                    return false;
                }

                this.currentGameID = games.get(selectedGame -1).gameID();
                playerColor = "WHITE";
                server.connect(token, currentGameID, this);
                return true;

            }catch (NumberFormatException e){
                System.out.println("Game must be a number.");
            } catch (ResponseErrors e) {
                System.out.println("Could not observe game");
            }
        } else {
            System.out.println("Usage: observe <NUMBER>");
        }
        return false;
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
            currentGame = null;
            playerColor = null;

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

    private ChessPosition readPosition(String square){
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

    public void moveHelper(String[] args){
        ChessPiece.PieceType promotion = null;

        if(args.length < 3 || args.length > 4){
            System.out.println("Usage: move <FROM> <TO> [PROMOTION](optional)");
            return;

        }
        ChessPosition start = readPosition(args[1]);
        ChessPosition end = readPosition(args[2]);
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
        ChessPosition position = readPosition(args[1]);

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
