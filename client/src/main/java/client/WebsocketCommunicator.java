package client;

import com.google.gson.Gson;
import jakarta.websocket.*;
import websocket.commands.UserGameCommand;
import websocket.messages.ErrorMessage;
import websocket.messages.LoadGameMessage;
import websocket.messages.NotificationMessage;
import websocket.messages.ServerMessage;

import java.net.URI;

public class WebsocketCommunicator extends Endpoint {

    private final Session session;
    private final MessageObserver observer;
    private final Gson serializer = new Gson();


    public void onOpen(Session session, EndpointConfig endpointConfig) {

    }

    public void onClose() throws Exception{
        session.close();
    }

    public WebsocketCommunicator(String url, MessageObserver observer) throws Exception{
        this.observer = observer;
        URI uri = new URI(url.replaceFirst("^http", "ws") + "/ws");
        WebSocketContainer container = ContainerProvider.getWebSocketContainer();
        this.session = container.connectToServer(this, uri);

        this.session.addMessageHandler(new MessageHandler.Whole<String>() {
            public void onMessage(String message){
                ServerMessage code = serializer.fromJson(message, ServerMessage.class);
                if(code.getServerMessageType() == ServerMessage.ServerMessageType.LOAD_GAME){
                    observer.notify(serializer.fromJson(message, LoadGameMessage.class));
                } else if(code.getServerMessageType() == ServerMessage.ServerMessageType.ERROR){
                    observer.notify(serializer.fromJson(message, ErrorMessage.class));
                }else if(code.getServerMessageType() == ServerMessage.ServerMessageType.NOTIFICATION){
                    observer.notify(serializer.fromJson(message, NotificationMessage.class));
                }
            }
        });
    }

    public void send(UserGameCommand command) throws Exception {
        this.session.getBasicRemote().sendText(serializer.toJson(command));
    }


}
