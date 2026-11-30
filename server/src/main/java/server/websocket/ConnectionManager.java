package server.websocket;

import java.util.concurrent.ConcurrentHashMap;
import java.util.Map;

import com.google.gson.Gson;
import io.javalin.websocket.WsContext;

import websocket.messages.ServerMessage;

public class ConnectionManager {


    private final Map<WsContext, Integer> connections = new ConcurrentHashMap<>();
    private final Gson serializer = new Gson();

    public void add(WsContext ctx, int gameID){
        connections.put(ctx, gameID);
    }

    public void remove(WsContext ctx){
        connections.remove(ctx);
    }

    public void broadcastExclude(int gameID, WsContext exclude, ServerMessage message){
        String broadcast = serializer.toJson(message);
        for(var person : connections.entrySet()){
            WsContext connection = person.getKey();
            int connectedGame = person.getValue();

            if(connectedGame != gameID){
                continue;
            }
            if(exclude != null && connection.equals(exclude)){
                continue;
            }
            if(!connection.session.isOpen()){
                remove(connection);
                continue;
            }
            connection.send(broadcast);

        }
    }

    public void broadcast(int gameID, ServerMessage message){
        broadcastExclude(gameID, null, message);
    }

}
