package client;

import model.AuthData;
import model.GameData;

import java.util.List;

public class ClientHelperFunctions{
    private final ServerFacade server;
    private String token;
    private List<GameData> games;
    private  GameplayClient gameplay;


    public ClientHelperFunctions (String url){
        server = new ServerFacade(url);
    }

    public GameplayClient getGameplay(){
        return gameplay;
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

                int gameID = games.get(selectedGame - 1).gameID();
                String color = args[2].toUpperCase();

                server.joinGame(token, color, gameID);
                gameplay = new GameplayClient(server, token, gameID, color);
                gameplay.connect();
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

                int gameID = games.get(selectedGame - 1).gameID();

                gameplay = new GameplayClient(server, token, gameID, "WHITE");
                gameplay.connect();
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



}
