package client;
import java.util.Scanner;


public class Repl {

    private final Scanner scanner = new Scanner(System.in);
    private final ClientHelperFunctions helpers;
    private State state = State.SIGNEDOUT;




    public Repl(String url){
        helpers = new ClientHelperFunctions(url);
    }
    private enum State{
        SIGNEDIN, SIGNEDOUT, QUIT, GAMEPLAY
    }


    private void handlePreLogin(String input){
        String[] words = input.trim().split("\\s+");
        if(words[0].equalsIgnoreCase("quit")){
            state = State.QUIT;
        }else if(words[0].equalsIgnoreCase("help")){
            System.out.println("register <USERNAME> <PASSWORD> <EMAIL>");
            System.out.println("login <USERNAME> <PASSWORD>");
            System.out.println("quit: quits application");
            System.out.println("help: command list");

        }else if(words[0].equalsIgnoreCase("register")){
            if(helpers.registerHelper(words)){
                state = State.SIGNEDIN;
            }

        }else if(words[0].equalsIgnoreCase("login")) {
            if(helpers.loginHelper(words)){
                state = State.SIGNEDIN;
            }
        }else{
            System.out.println("Unknown Command");
        }
    }


    private void handlePostLogin(String input){
        String[] words = input.trim().split("\\s+");
        if(words[0].equalsIgnoreCase("quit")){
            state = State.QUIT;
        }else if(words[0].equalsIgnoreCase("help")){
            System.out.println("create: <NAME>");
            System.out.println("list:");
            System.out.println("join: <NUMBER> white|black");
            System.out.println("observe: <NUMBER>");
            System.out.println("logout: ");
            System.out.println("help: command list");
            System.out.println("quit: quits application");

        }else if(words[0].equalsIgnoreCase("logout")){
            if(helpers.logoutHelper()){
                state = State.SIGNEDOUT;
            }
        }else if(words[0].equalsIgnoreCase("create")){
            helpers.createHelper(words);
        }else if(words[0].equalsIgnoreCase("list")) {
            helpers.listHelper(words);
        }else if(words[0].equalsIgnoreCase("join")){
            if(helpers.joinHelper(words)){
                state = State.GAMEPLAY;
            }
        }else if(words[0].equalsIgnoreCase("observe")){
            if(helpers.observeHelper(words)){
                state = State.GAMEPLAY;
            }
        }
        else{
            System.out.println("Unknown Command");
        }

    }

    private void gameplay(String input) {
        String[] words = input.trim().split("\\s+");
        GameplayClient game = helpers.getGameplay();
        if (words[0].equalsIgnoreCase("help")) {
            System.out.println("redraw: redraw the board");
            System.out.println("leave: leave the game");
            System.out.println("move: <START> <END> [PROMOTION](optional)");
            System.out.println("resign: forfeit the game");
            System.out.println("highlight: <SQUARE>");
            System.out.println("help: command list");

        }else if(words[0].equalsIgnoreCase("redraw")){
            game.redrawHelper();
        }else if(words[0].equalsIgnoreCase("leave")){
            if(game.leaveHelper()){
                state = State.SIGNEDIN;
            }
        }else if(words[0].equalsIgnoreCase("resign")){
            System.out.println("Are you sure you want to resign? input yes or no");
            String confirm = scanner.nextLine();
            if(confirm.equalsIgnoreCase("yes")){
                game.resignHelper();
            }else{
                System.out.println("Resign canceled");
            }
        }else if(words[0].equalsIgnoreCase("move")){
            game.moveHelper(words);
        }else if(words[0].equalsIgnoreCase("highlight")){
            game.highlightHelper(words);
        }


        else{
            System.out.println("Unknown Command");
        }
    }



    public void run() {
        System.out.println("Welcome to Chess. Type Help to get started.");
        while (!state.equals(State.QUIT)) {
            String input = scanner.nextLine();
            if(input.isBlank()){
                continue;
            }
            if (state == State.SIGNEDOUT) {
                handlePreLogin(input);
            }else if (state == State.GAMEPLAY) {
                    gameplay(input);
                }
            else {
                handlePostLogin(input);
            }
        }
    }
}
