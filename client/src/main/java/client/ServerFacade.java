package client;

import chess.ChessMove;
import com.google.gson.Gson;
import model.AuthData;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.io.IOException;
import java.net.http.HttpRequest.BodyPublisher;
import java.net.http.HttpRequest.BodyPublishers;
import java.util.Map;
import java.util.List;

import model.GameData;
import model.UserData;
import websocket.commands.MakeMoveCommand;
import websocket.commands.UserGameCommand;


public class ServerFacade {
    private static final HttpClient CLIENT = HttpClient.newHttpClient();

    private final Gson gson = new Gson();
    private final String serverUrl;
    private record GameList(List<GameData> games){};
    private WebsocketCommunicator ws;

    public ServerFacade(int port) {
        this("http://localhost:" + port);
    }

    public ServerFacade(String serverUrl) {
        this.serverUrl = serverUrl;
    }

    private HttpResponse<String> makeRequest(String method, String path, String body, String authToken) throws ResponseErrors {
        String url =  serverUrl + path;
        try {
            var buildRequest = HttpRequest.newBuilder(URI.create(url))
                    .method(method, requestBodyPublisher(body));
            HttpRequest request;
            if (authToken == null) {
                request = buildRequest.build();
            } else {
                request = buildRequest.header("authorization", authToken).build();
            }
            HttpResponse<String> response = CLIENT.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() >= 200 && response.statusCode() < 300){
                return response;
            }else {
                 throw new ResponseErrors("Error" + response.statusCode());
            }
        } catch (IOException | InterruptedException | IllegalArgumentException ex) {
            throw new ResponseErrors("Could not make request", ex);
        }
    }

    private static BodyPublisher requestBodyPublisher(String body) throws IOException {
        if (body != null) {
            return BodyPublishers.ofString(body);
        } else {
            return BodyPublishers.noBody();
        }
    }

    public void clear() throws ResponseErrors{
        makeRequest("DELETE", "/db", null, null);
    }

    public AuthData register(String username, String password, String email) throws ResponseErrors{
        var data = gson.toJson(new UserData(username, password, email));
        var response = makeRequest("POST", "/user", data, null);
        AuthData authResponse = gson.fromJson(response.body(), AuthData.class);
        return authResponse;
    }

    public AuthData login(String username, String password) throws ResponseErrors{
        var data = gson.toJson(new UserData(username, password, null));
        var response = makeRequest("POST", "/session", data, null);
        AuthData authResponse = gson.fromJson(response.body(), AuthData.class);
        return authResponse;
    }

    public void logout(String authToken) throws ResponseErrors{
        makeRequest("DELETE", "/session", null, authToken);
    }

    public int createGame(String authToken, String gameName) throws ResponseErrors{
        var body = Map.of("gameName", gameName);
        var data = gson.toJson(body);
        var response = makeRequest("POST", "/game", data, authToken);
        GameData gameResponse = gson.fromJson(response.body(), GameData.class);
        return gameResponse.gameID();
    }

    public List<GameData> listGames(String authToken) throws ResponseErrors{
        var response = makeRequest("GET", "/game", null, authToken);
        GameList gameResponse = gson.fromJson(response.body(), GameList.class);
        return gameResponse.games();
    }

    public void joinGame(String authToken, String playerColor, int gameID) throws ResponseErrors{
        var body = Map.of("playerColor", playerColor, "gameID", gameID);
        var data = gson.toJson(body);
        makeRequest("PUT", "/game", data, authToken);
    }

    public void connect(String authToken, int gameID, MessageObserver observer) throws ResponseErrors{
        try{
            ws = new WebsocketCommunicator(serverUrl, observer);
            ws.send(new UserGameCommand(UserGameCommand.CommandType.CONNECT, authToken, gameID));
        } catch (Exception e) {
            throw new ResponseErrors("Could not connect", e);
        }
    }

    public void makeMove(String authToken, int gameID, ChessMove move) throws ResponseErrors{
        try{
            ws.send(new MakeMoveCommand(authToken, gameID, move));
        } catch (Exception e) {
            throw new ResponseErrors("Could not make move", e);
        }
    }

    public void leave(String authToken, int gameID) throws  ResponseErrors{
        try{
            ws.send(new UserGameCommand(UserGameCommand.CommandType.LEAVE, authToken, gameID));
            ws.onClose();
            ws = null;
        } catch (Exception e) {
            throw new ResponseErrors("Could not leave", e);
        }
    }

    public void resign(String authToken, int gameID) throws  ResponseErrors{
        try{
            ws.send(new UserGameCommand(UserGameCommand.CommandType.RESIGN, authToken, gameID));
        } catch (Exception e) {
            throw new ResponseErrors("Could not resign", e);
        }
    }


}
