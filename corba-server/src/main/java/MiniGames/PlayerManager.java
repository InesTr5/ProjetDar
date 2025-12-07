package MiniGames;

/**
 * Interface CORBA PlayerManager
 * Placez ce fichier dans: src/main/java/MiniGames/PlayerManager.java
 */
public interface PlayerManager extends org.omg.CORBA.Object {

    boolean registerPlayer(String name);

    String getOnlinePlayers();

    String requestGame(String requester, String opponentName, String gameType);

    String getGameServerInfo(String gameType);
}